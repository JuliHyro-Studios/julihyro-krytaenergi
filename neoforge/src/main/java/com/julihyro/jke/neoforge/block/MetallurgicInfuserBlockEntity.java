package com.julihyro.jke.neoforge.block;

import com.julihyro.jke.api.energy.IEnergyItemSlots;
import com.julihyro.jke.api.energy.IPortConfigurable;
import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.api.machine.AbstractMachineProcessor;
import com.julihyro.jke.api.machine.IAutoSortable;
import com.julihyro.jke.api.machine.IMachineSpec;
import com.julihyro.jke.api.machine.IMachineTier;
import com.julihyro.jke.api.machine.IRedstoneControllable;
import com.julihyro.jke.api.machine.IStateToggleable;
import com.julihyro.jke.api.machine.MachineRecipeMatcher;
import com.julihyro.jke.api.machine.MachineSpecBuilder;
import com.julihyro.jke.api.machine.RedstoneMode;
import com.julihyro.jke.api.security.ISecurable;
import com.julihyro.jke.api.security.SecurityMode;
import com.julihyro.jke.core.machine.CoreMachineTier;
import com.julihyro.jke.core.upgrade.CoreUpgradeCards;
import com.julihyro.jke.core.upgrade.JkeUpgradeRegistry;
import com.julihyro.jke.neoforge.menu.MetallurgicInfuserMenu;
import com.julihyro.jke.neoforge.recipe.MetallurgicInfuserRecipe;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import com.julihyro.jke.neoforge.util.FaceConversion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * BlockEntity for the tiered Metallurgic Infuser.
 *
 * <p>Inventory layout:
 * <ul>
 *   <li>Slot {@code 0}: {@code EXTRA 1} (shared across all lanes, yellow child port {@link PortType#EXTRA_1}, IN-only)</li>
 *   <li>Slot {@code 1}: {@code EXTRA 2} (shared across all lanes, yellow child port {@link PortType#EXTRA_2}, IN-only)</li>
 *   <li>Slots {@code 2 + lane*2}: {@code MAIN INPUT[lane]} (parent port {@link PortType#ITEM}, INPUT)</li>
 *   <li>Slots {@code 2 + lane*2 + 1}: {@code MAIN OUTPUT[lane]} (parent port {@link PortType#ITEM}, OUTPUT)</li>
 * </ul>
 */
public final class MetallurgicInfuserBlockEntity extends BlockEntity
        implements MenuProvider, IPortConfigurable, IStateToggleable, ISecurable, IEnergyItemSlots, IRedstoneControllable, IAutoSortable {

    public static final int SLOT_EXTRA_1 = 0;
    public static final int SLOT_EXTRA_2 = 1;

    private static final Set<PortMode> EXTRA_ALLOWED_MODES = EnumSet.of(PortMode.DISABLED, PortMode.INPUT);

    public static int mainInputSlot(int lane) { return 2 + lane * 2; }
    public static int mainOutputSlot(int lane) { return 2 + lane * 2 + 1; }

    public static IMachineSpec buildSpecForTier(IMachineTier tier) {
        IMachineTier t = tier == null ? CoreMachineTier.BASIC : tier;
        int lanes = Math.max(1, Math.min(4, t.getTierLevel()));
        return MachineSpecBuilder.create("metallurgic_infuser_" + t.getId())
                .displayName(t.getTierLevel() == 1 ? "Metallurgic Infuser" : t.getDisplayName() + " Metallurgic Infuser")
                .baseCapacityFe(t.getBaseCapacityFe())
                .baseMaxInputFe(t.getBaseMaxInputFe())
                .slots(2 + lanes, lanes)
                .supportedUpgrades(
                        CoreUpgradeCards.ENERGY_ID,
                        CoreUpgradeCards.IO_ID,
                        CoreUpgradeCards.SPEED_ID,
                        CoreUpgradeCards.EFFICIENCY_ID,
                        CoreUpgradeCards.AUTO_EJECT_ID,
                        CoreUpgradeCards.BONUS_OUTPUT_ID
                )
                .maxUpgradesPerCard(t.getMaxUpgradeCount(CoreUpgradeCards.SPEED_ID))
                .build();
    }

    private final IMachineTier tier;
    private final int laneCount;
    private final IMachineSpec machineSpec;
    private final AbstractMachineProcessor processor;

    private final SimpleContainer energyItemSlots = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            MetallurgicInfuserBlockEntity.this.setChanged();
        }
    };
    private final SimpleContainer inventory;

    private final int[] laneProgress;
    private final int[] laneMaxProgress;

    private final Map<JkeFace, PortMode> energyModes = new EnumMap<>(JkeFace.class);
    private final Map<JkeFace, PortMode> itemModes = new EnumMap<>(JkeFace.class);
    private final Map<JkeFace, PortMode> extra1Modes = new EnumMap<>(JkeFace.class);
    private final Map<JkeFace, PortMode> extra2Modes = new EnumMap<>(JkeFace.class);

    private long clientStoredFe;
    private long clientCapacityFe;
    private int[] clientLaneProgress;
    private int[] clientLaneMaxProgress;
    private double clientSpeedMult;
    private double clientEfficiencyMult = 1.0;
    private double clientBonusChance = 0.0;
    private long clientEnergyPerTickFe = 0L;
    private long clientMaxInputFe;
    private boolean clientEnabled = true;
    private int clientStatusCode = 0;
    private boolean autoEjectEnabled = true;
    private boolean clientAutoEjectEnabled = true;
    private boolean autoSortEnabled = false;
    private boolean clientAutoSortEnabled = false;

    private UUID ownerUuid;
    private String ownerName = "";
    private SecurityMode securityMode = SecurityMode.PUBLIC;
    private final Set<UUID> trustedUuids = new HashSet<>();
    private final Map<UUID, String> trustedNames = new LinkedHashMap<>();
    private RedstoneMode redstoneMode = RedstoneMode.IGNORED;

    public MetallurgicInfuserBlockEntity(BlockPos pos, BlockState state) {
        super(JkeRegistries.METALLURGIC_INFUSER_BE.get(), pos, state);
        this.tier = state.getBlock() instanceof MetallurgicInfuserBlock mb ? mb.getTier() : CoreMachineTier.BASIC;
        this.laneCount = Math.max(1, Math.min(4, this.tier.getTierLevel()));
        this.machineSpec = buildSpecForTier(this.tier);
        this.processor = new AbstractMachineProcessor(this.machineSpec, JkeUpgradeRegistry.getInstance());
        this.processor.setBaseSpeedMultiplier(this.tier.getSpeedMultiplier());

        this.inventory = new SimpleContainer(2 + this.laneCount * 2) {
            @Override
            public void setChanged() {
                super.setChanged();
                MetallurgicInfuserBlockEntity.this.setChanged();
            }
        };
        this.laneProgress = new int[this.laneCount];
        this.laneMaxProgress = new int[this.laneCount];
        this.clientLaneProgress = new int[this.laneCount];
        this.clientLaneMaxProgress = new int[this.laneCount];

        this.clientCapacityFe = this.machineSpec.getBaseCapacityFe();
        this.clientMaxInputFe = this.machineSpec.getBaseMaxInputFe();
        this.clientSpeedMult = this.tier.getSpeedMultiplier();

        for (JkeFace face : JkeFace.values()) {
            energyModes.put(face, PortMode.DISABLED);
            itemModes.put(face, PortMode.DISABLED);
            extra1Modes.put(face, PortMode.DISABLED);
            extra2Modes.put(face, PortMode.DISABLED);
        }
    }

    public IMachineTier getTier() { return tier; }
    public int getLaneCount() { return laneCount; }
    public IMachineSpec getMachineSpec() { return machineSpec; }
    public AbstractMachineProcessor getProcessor() { return processor; }
    public SimpleContainer getInventory() { return inventory; }
    public SimpleContainer getEnergyItemSlots() { return energyItemSlots; }

    @Override public boolean supportsDischargeSlot() { return true; }
    @Override public boolean supportsChargeSlot() { return false; }
    @Override public long getDischargeSlotMaxFePerTick() { return processor.getEffectiveMaxInputFe(); }

    public long getClientStoredFe() { return clientStoredFe; }
    public long getClientCapacityFe() { return clientCapacityFe; }
    public double getClientSpeedMult() { return clientSpeedMult; }
    public double getClientEfficiencyMult() { return clientEfficiencyMult; }
    public double getClientBonusChance() { return clientBonusChance; }
    public long getClientEnergyPerTickFe() { return clientEnergyPerTickFe; }
    public long getClientMaxInputFe() { return clientMaxInputFe; }
    public boolean isClientEnabled() { return clientEnabled; }
    public int getClientStatusCode() { return clientStatusCode; }
    public boolean isClientAutoEjectEnabled() { return clientAutoEjectEnabled; }
    public boolean isClientAutoSortEnabled() { return clientAutoSortEnabled; }

    public double[] getClientLaneProgressRatios() {
        double[] out = new double[laneCount];
        for (int i = 0; i < laneCount; i++) {
            int max = i < clientLaneMaxProgress.length ? clientLaneMaxProgress[i] : 0;
            int cur = i < clientLaneProgress.length ? clientLaneProgress[i] : 0;
            out[i] = max <= 0 ? 0.0 : Math.min(1.0, (double) cur / max);
        }
        return out;
    }

    public int getClientMaxProgress() {
        int m = 0;
        for (int v : clientLaneMaxProgress) if (v > m) m = v;
        return m;
    }

    @Override public UUID getOwnerUuid() { return ownerUuid; }
    @Override public String getOwnerName() { return ownerName; }
    @Override public SecurityMode getSecurityMode() { return securityMode; }
    @Override public Set<UUID> getTrustedUuids() { return trustedUuids; }
    public Map<UUID, String> getTrustedNames() { return trustedNames; }
    @Override public RedstoneMode getRedstoneMode() { return redstoneMode; }

    @Override
    public void setRedstoneMode(RedstoneMode mode) {
        this.redstoneMode = mode == null ? RedstoneMode.IGNORED : mode;
        setChanged();
        syncToClient();
    }

    @Override
    public boolean hasRedstoneSignal() {
        return level != null && level.hasNeighborSignal(worldPosition);
    }

    @Override
    public void setOwner(UUID uuid, String name) {
        this.ownerUuid = uuid;
        this.ownerName = name == null ? "" : name;
        setChanged();
        syncToClient();
    }

    @Override
    public void setSecurityMode(SecurityMode mode) {
        this.securityMode = mode == null ? SecurityMode.PUBLIC : mode;
        setChanged();
        syncToClient();
    }

    @Override
    public void addTrusted(UUID uuid) {
        if (uuid != null) {
            trustedUuids.add(uuid);
            setChanged();
            syncToClient();
        }
    }

    public void addTrustedWithName(UUID uuid, String name) {
        if (uuid == null) return;
        trustedUuids.add(uuid);
        trustedNames.put(uuid, (name == null || name.isBlank()) ? uuid.toString().substring(0, 8) : name);
        setChanged();
        syncToClient();
    }

    @Override
    public void removeTrusted(UUID uuid) {
        if (uuid != null) {
            trustedUuids.remove(uuid);
            trustedNames.remove(uuid);
            setChanged();
            syncToClient();
        }
    }

    public void removeTrustedWithName(UUID uuid) {
        removeTrusted(uuid);
    }

    @Override public boolean isEnabled() { return processor.isEnabled(); }

    @Override
    public void setEnabled(boolean enabled) {
        processor.setEnabled(enabled);
        setChanged();
        syncToClient();
    }

    public JkeFace getFacing() {
        Direction dir = getBlockState().hasProperty(MetallurgicInfuserBlock.FACING)
                ? getBlockState().getValue(MetallurgicInfuserBlock.FACING)
                : Direction.NORTH;
        return FaceConversion.toJkeFace(dir);
    }

    @Override
    public boolean supportsPortType(PortType type) {
        return type == PortType.ENERGY || type == PortType.ITEM || type == PortType.EXTRA_1 || type == PortType.EXTRA_2;
    }

    @Override
    public Set<PortMode> getAllowedPortModes(PortType type) {
        // JKE Metallurgic Infuser restricts its EXTRA_1 & EXTRA_2 child sub-ports to IN-only.
        if (type == PortType.EXTRA_1 || type == PortType.EXTRA_2) {
            return EXTRA_ALLOWED_MODES;
        }
        return IPortConfigurable.super.getAllowedPortModes(type);
    }

    @Override public boolean supportsAutoSort() { return laneCount >= 2; }
    @Override public boolean isAutoSortEnabled() { return autoSortEnabled; }

    @Override
    public void setAutoSortEnabled(boolean enabled) {
        this.autoSortEnabled = enabled;
        if (enabled && level != null && !level.isClientSide) {
            balanceMainInputs();
        }
        setChanged();
        syncToClient();
    }

    @Override
    public boolean isAutoEjectEnabled() { return autoEjectEnabled; }

    @Override
    public void setAutoEjectEnabled(boolean enabled) {
        this.autoEjectEnabled = enabled;
        setChanged();
        syncToClient();
    }

    @Override
    public PortMode getPortMode(PortType type, JkeFace face) {
        if (type == PortType.ENERGY) return energyModes.getOrDefault(face, PortMode.DISABLED);
        if (type == PortType.ITEM) return itemModes.getOrDefault(face, PortMode.DISABLED);
        if (type == PortType.EXTRA_1) return extra1Modes.getOrDefault(face, PortMode.DISABLED);
        if (type == PortType.EXTRA_2) return extra2Modes.getOrDefault(face, PortMode.DISABLED);
        return PortMode.DISABLED;
    }

    @Override
    public void setPortMode(PortType type, JkeFace face, PortMode mode) {
        PortMode safe = mode == null ? PortMode.DISABLED : mode;
        if (!isPortModeAllowed(type, safe)) return;
        if (type == PortType.ENERGY) energyModes.put(face, safe);
        else if (type == PortType.ITEM) itemModes.put(face, safe);
        else if (type == PortType.EXTRA_1) extra1Modes.put(face, safe);
        else if (type == PortType.EXTRA_2) extra2Modes.put(face, safe);
        else return;
        setChanged();
        if (level != null) {
            level.invalidateCapabilities(worldPosition);
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            syncToClient();
        }
    }

    public ItemStack createDropStack() {
        ItemStack stack = new ItemStack(getBlockState().getBlock());
        if (processor.getStoredFe() > 0L) {
            stack.set(JkeRegistries.STORED_FE.get(), processor.getStoredFe());
        }
        var ups = processor.getInstalledUpgrades();
        if (!ups.isEmpty()) {
            stack.set(JkeRegistries.STORED_UPGRADES.get(), new LinkedHashMap<>(ups));
        }
        return stack;
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        processor.resetTickInputBudget();

        // Discharge slot
        ItemStack disStack = energyItemSlots.getItem(ENERGY_SLOT_DISCHARGE);
        if (!disStack.isEmpty()) {
            IEnergyStorage itemEnergy = disStack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (itemEnergy != null && itemEnergy.canExtract()) {
                long room = Math.min(processor.getRemainingInputBudgetFe(),
                        processor.getEffectiveCapacityFe() - processor.getStoredFe());
                if (room > 0) {
                    int maxReq = (int) Math.min(Integer.MAX_VALUE, room);
                    int pulled = itemEnergy.extractEnergy(maxReq, false);
                    if (pulled > 0) {
                        processor.receiveEnergy(pulled, false);
                        setChanged();
                    }
                }
            }
        }

        boolean anyWorking = false;
        boolean anyNoPower = false;
        boolean anyOutputFull = false;
        long totalEnergyUsedThisTick = 0L;

        if (processor.isEnabled() && isRedstoneAllowed()) {
            for (int lane = 0; lane < laneCount; lane++) {
                MetallurgicInfuserRecipe matched = findMatchingRecipeForLane(lane);
                if (matched == null) {
                    laneProgress[lane] = 0;
                    laneMaxProgress[lane] = 0;
                    continue;
                }
                ItemStack result = matched.createResultStack();
                ItemStack out = inventory.getItem(mainOutputSlot(lane));
                boolean canFit = !result.isEmpty() && (out.isEmpty()
                        || (ItemStack.isSameItemSameComponents(out, result)
                        && out.getCount() + result.getCount() <= out.getMaxStackSize()));
                if (!canFit) {
                    anyOutputFull = true;
                    continue;
                }

                int targetTicks = Math.max(1, (int) Math.round(matched.getProcessTicks() / Math.max(0.1, processor.getSpeedMultiplier())));
                if (laneMaxProgress[lane] > 0 && laneMaxProgress[lane] != targetTicks) {
                    double ratio = Math.min(1.0, (double) laneProgress[lane] / laneMaxProgress[lane]);
                    laneProgress[lane] = Math.min(targetTicks - 1, (int) Math.round(ratio * targetTicks));
                }
                laneMaxProgress[lane] = targetTicks;

                double scaledFe = matched.getEnergyFe() * Math.max(0.25, processor.getEfficiencyMultiplier());
                long fePerTick = Math.max(1L, Math.round(scaledFe / targetTicks));
                if (processor.getStoredFe() < fePerTick) {
                    anyNoPower = true;
                    continue;
                }

                processor.setStoredFe(processor.getStoredFe() - fePerTick);
                totalEnergyUsedThisTick += fePerTick;
                anyWorking = true;
                laneProgress[lane]++;

                if (laneProgress[lane] >= targetTicks) {
                    laneProgress[lane] = 0;
                    consumeLaneInputs(lane, matched);
                    int emitCount = result.getCount();
                    double bonusChance = processor.getBonusOutputChance();
                    if (bonusChance > 0.0 && level.random.nextDouble() < bonusChance) {
                        emitCount += 1;
                    }
                    ItemStack curOut = inventory.getItem(mainOutputSlot(lane));
                    if (curOut.isEmpty()) {
                        int take = Math.min(result.getMaxStackSize(), emitCount);
                        inventory.setItem(mainOutputSlot(lane), result.copyWithCount(take));
                    } else {
                        int space = curOut.getMaxStackSize() - curOut.getCount();
                        if (space > 0) curOut.grow(Math.min(space, emitCount));
                    }
                    setChanged();
                }
            }
        }

        // Track status code cleanly for the GUI
        if (!processor.isEnabled()) clientStatusCode = AbstractMachineProcessor.Status.PAUSED.getCode();
        else if (anyWorking) clientStatusCode = AbstractMachineProcessor.Status.WORKING.getCode();
        else if (anyNoPower) clientStatusCode = AbstractMachineProcessor.Status.NO_POWER.getCode();
        else if (anyOutputFull) clientStatusCode = AbstractMachineProcessor.Status.OUTPUT_FULL.getCode();
        else clientStatusCode = AbstractMachineProcessor.Status.IDLE.getCode();
        clientEnergyPerTickFe = totalEnergyUsedThisTick;

        if (autoSortEnabled && laneCount >= 2 && level.getGameTime() % 5 == 0) {
            balanceMainInputs();
        }

        if (processor.isEnabled() && autoEjectEnabled && (allowsAutoEjectWithoutUpgrade() || processor.hasAutoEject())
                && level.getGameTime() % 10 == 0) {
            tryAutoEject();
        }

        if (level.getGameTime() % 5 == 0) {
            syncToClient();
        }
    }

    @Nullable
    private MetallurgicInfuserRecipe findMatchingRecipeForLane(int lane) {
        if (level == null) return null;
        final int inSlot = mainInputSlot(lane);
        RecipeInput input = new RecipeInput() {
            @Override
            public ItemStack getItem(int index) {
                return switch (index) {
                    case 0 -> inventory.getItem(inSlot);
                    case 1 -> inventory.getItem(SLOT_EXTRA_1);
                    case 2 -> inventory.getItem(SLOT_EXTRA_2);
                    default -> ItemStack.EMPTY;
                };
            }
            @Override public int size() { return 3; }
        };
        MetallurgicInfuserRecipe found = level.getRecipeManager()
                .getRecipeFor(JkeRegistries.METALLURGIC_INFUSER_RECIPE_TYPE.get(), input, level)
                .map(RecipeHolder::value)
                .orElse(null);
        if (found != null && found.getMinTier() > tier.getTierLevel()) {
            return null;
        }
        return found;
    }

    private void consumeLaneInputs(int lane, MetallurgicInfuserRecipe recipe) {
        int[] physSlots = { mainInputSlot(lane), SLOT_EXTRA_1, SLOT_EXTRA_2 };
        String[] ids = new String[3];
        int[] counts = new int[3];
        for (int i = 0; i < 3; i++) {
            ItemStack st = inventory.getItem(physSlots[i]);
            ids[i] = st.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
            counts[i] = st.isEmpty() ? 0 : st.getCount();
        }
        int[] consume = MachineRecipeMatcher.computeConsumption(recipe, ids, counts, MetallurgicInfuserRecipe.SLOT_NAMES);
        for (int i = 0; i < 3; i++) {
            if (consume[i] > 0) {
                inventory.getItem(physSlots[i]).shrink(consume[i]);
            }
        }
    }

    /**
     * Balances identical main-input stacks evenly across lanes holding that same item or empty lanes.
     * Never touches {@code EXTRA_1} / {@code EXTRA_2} and preserves at least 1 item in active lanes
     * whenever the total stack count allows it.
     */
    private void balanceMainInputs() {
        if (laneCount < 2) return;
        boolean[] visited = new boolean[laneCount];
        boolean changed = false;

        for (int i = 0; i < laneCount; i++) {
            if (visited[i]) continue;
            ItemStack seed = inventory.getItem(mainInputSlot(i));
            if (seed.isEmpty()) continue;

            List<Integer> matchingLanes = new ArrayList<>();
            int totalCount = 0;
            for (int j = 0; j < laneCount; j++) {
                ItemStack s = inventory.getItem(mainInputSlot(j));
                if (!s.isEmpty() && ItemStack.isSameItemSameComponents(seed, s)) {
                    matchingLanes.add(j);
                    visited[j] = true;
                    totalCount += s.getCount();
                }
            }

            List<Integer> pool = new ArrayList<>(matchingLanes);
            for (int j = 0; j < laneCount; j++) {
                if (inventory.getItem(mainInputSlot(j)).isEmpty()) {
                    pool.add(j);
                }
            }
            if (pool.size() <= 1 || totalCount <= 1) continue;

            int activeTargets = Math.min(pool.size(), totalCount);
            int base = totalCount / activeTargets;
            int rem = totalCount % activeTargets;
            int maxStack = seed.getMaxStackSize();

            for (int idx = 0; idx < pool.size(); idx++) {
                int lane = pool.get(idx);
                int desired = idx < activeTargets ? Math.min(maxStack, base + (idx < rem ? 1 : 0)) : 0;
                int slotIdx = mainInputSlot(lane);
                ItemStack current = inventory.getItem(slotIdx);
                if (desired == 0) {
                    if (!current.isEmpty()) {
                        inventory.setItem(slotIdx, ItemStack.EMPTY);
                        changed = true;
                    }
                } else if (current.isEmpty() || current.getCount() != desired) {
                    inventory.setItem(slotIdx, seed.copyWithCount(desired));
                    changed = true;
                }
            }
        }
        if (changed) {
            setChanged();
        }
    }

    private void tryAutoEject() {
        if (level == null || level.isClientSide) return;
        for (int lane = 0; lane < laneCount; lane++) {
            int outIdx = mainOutputSlot(lane);
            ItemStack out = inventory.getItem(outIdx);
            if (out.isEmpty()) continue;

            for (JkeFace face : JkeFace.values()) {
                if (getPortMode(PortType.ITEM, face) != PortMode.OUTPUT) continue;
                Direction dir = FaceConversion.toDirection(face);
                BlockPos targetPos = worldPosition.relative(dir);
                IItemHandler target = level.getCapability(Capabilities.ItemHandler.BLOCK, targetPos, dir.getOpposite());
                if (target == null) continue;

                ItemStack remaining = out.copy();
                for (int slot = 0; slot < target.getSlots() && !remaining.isEmpty(); slot++) {
                    remaining = target.insertItem(slot, remaining, false);
                }
                if (remaining.getCount() != out.getCount()) {
                    inventory.setItem(outIdx, remaining);
                    setChanged();
                    out = remaining;
                    if (out.isEmpty()) break;
                }
            }
        }
    }

    @Nullable
    public IEnergyStorage getEnergyStorageForFace(@Nullable Direction side) {
        if (side == null) return null;
        PortMode mode = getPortMode(PortType.ENERGY, FaceConversion.toJkeFace(side));
        if (mode != PortMode.INPUT) return null;
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                long got = processor.receiveEnergy(toReceive, simulate);
                if (!simulate && got > 0) setChanged();
                return (int) Math.min(Integer.MAX_VALUE, got);
            }
            @Override public int extractEnergy(int toExtract, boolean simulate) { return 0; }
            @Override public int getEnergyStored() { return (int) Math.min(Integer.MAX_VALUE, processor.getStoredFe()); }
            @Override public int getMaxEnergyStored() { return (int) Math.min(Integer.MAX_VALUE, processor.getEffectiveCapacityFe()); }
            @Override public boolean canExtract() { return false; }
            @Override public boolean canReceive() { return true; }
        };
    }

    @Nullable
    public IItemHandler getItemHandlerForFace(@Nullable Direction side) {
        if (side == null) return null;
        JkeFace face = FaceConversion.toJkeFace(side);
        PortMode itemMode = getPortMode(PortType.ITEM, face);
        boolean allowExtra1 = getPortMode(PortType.EXTRA_1, face) == PortMode.INPUT;
        boolean allowExtra2 = getPortMode(PortType.EXTRA_2, face) == PortMode.INPUT;
        if (itemMode == PortMode.DISABLED && !allowExtra1 && !allowExtra2) return null;

        List<Integer> exposed = new ArrayList<>();
        if (allowExtra1) exposed.add(SLOT_EXTRA_1);
        if (allowExtra2) exposed.add(SLOT_EXTRA_2);
        if (itemMode == PortMode.INPUT) {
            for (int lane = 0; lane < laneCount; lane++) exposed.add(mainInputSlot(lane));
        } else if (itemMode == PortMode.OUTPUT) {
            for (int lane = 0; lane < laneCount; lane++) exposed.add(mainOutputSlot(lane));
        }
        if (exposed.isEmpty()) return null;

        return new IItemHandler() {
            @Override public int getSlots() { return exposed.size(); }
            @Override public ItemStack getStackInSlot(int slot) { return inventory.getItem(exposed.get(slot)); }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (stack.isEmpty()) return ItemStack.EMPTY;
                int phys = exposed.get(slot);
                boolean isOutput = phys >= 2 && ((phys - 2) % 2 == 1);
                if (isOutput) return stack;
                return insertIntoSlot(phys, stack, simulate);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (amount <= 0) return ItemStack.EMPTY;
                int phys = exposed.get(slot);
                boolean isOutput = phys >= 2 && ((phys - 2) % 2 == 1);
                if (!isOutput) return ItemStack.EMPTY;
                ItemStack cur = inventory.getItem(phys);
                if (cur.isEmpty()) return ItemStack.EMPTY;
                int take = Math.min(amount, cur.getCount());
                ItemStack extracted = cur.copyWithCount(take);
                if (!simulate) {
                    cur.shrink(take);
                    setChanged();
                }
                return extracted;
            }

            @Override public int getSlotLimit(int slot) { return 64; }
            @Override public boolean isItemValid(int slot, ItemStack stack) {
                int phys = exposed.get(slot);
                return !(phys >= 2 && ((phys - 2) % 2 == 1));
            }
        };
    }

    private ItemStack insertIntoSlot(int slot, ItemStack stack, boolean simulate) {
        ItemStack cur = inventory.getItem(slot);
        if (cur.isEmpty()) {
            int take = Math.min(stack.getCount(), stack.getMaxStackSize());
            if (!simulate) {
                inventory.setItem(slot, stack.copyWithCount(take));
                setChanged();
            }
            return stack.getCount() <= take ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - take);
        }
        if (!ItemStack.isSameItemSameComponents(cur, stack)) return stack;
        int space = cur.getMaxStackSize() - cur.getCount();
        if (space <= 0) return stack;
        int take = Math.min(space, stack.getCount());
        if (!simulate) {
            cur.grow(take);
            setChanged();
        }
        return stack.getCount() <= take ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - take);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("StoredFe", processor.getStoredFe());
        tag.putBoolean("Enabled", processor.isEnabled());
        tag.putBoolean("AutoEject", autoEjectEnabled);
        tag.putBoolean("AutoSort", autoSortEnabled);
        tag.putIntArray("LaneProgress", laneProgress);
        tag.putIntArray("LaneMaxProgress", laneMaxProgress);

        int[] eModes = new int[6];
        int[] iModes = new int[6];
        int[] x1Modes = new int[6];
        int[] x2Modes = new int[6];
        for (JkeFace face : JkeFace.values()) {
            eModes[face.ordinal()] = getPortMode(PortType.ENERGY, face).getId();
            iModes[face.ordinal()] = getPortMode(PortType.ITEM, face).getId();
            x1Modes[face.ordinal()] = getPortMode(PortType.EXTRA_1, face).getId();
            x2Modes[face.ordinal()] = getPortMode(PortType.EXTRA_2, face).getId();
        }
        tag.putIntArray("EnergyModes", eModes);
        tag.putIntArray("ItemModes", iModes);
        tag.putIntArray("Extra1Modes", x1Modes);
        tag.putIntArray("Extra2Modes", x2Modes);

        CompoundTag ups = new CompoundTag();
        for (var e : processor.getInstalledUpgrades().entrySet()) {
            ups.putInt(e.getKey(), e.getValue());
        }
        tag.put("Upgrades", ups);

        if (ownerUuid != null) tag.putUUID("OwnerUuid", ownerUuid);
        tag.putString("OwnerName", ownerName == null ? "" : ownerName);
        tag.putInt("SecurityMode", securityMode.getId());
        tag.putInt("RedstoneMode", redstoneMode.getId());

        ListTag tList = new ListTag();
        for (UUID u : trustedUuids) tList.add(StringTag.valueOf(u.toString()));
        tag.put("TrustedUuids", tList);
        CompoundTag tNames = new CompoundTag();
        for (var e : trustedNames.entrySet()) tNames.putString(e.getKey().toString(), e.getValue());
        tag.put("TrustedNames", tNames);

        ContainerHelper.saveAllItems(tag, inventory.getItems(), registries);
        CompoundTag energyInvTag = new CompoundTag();
        ContainerHelper.saveAllItems(energyInvTag, energyItemSlots.getItems(), registries);
        tag.put("EnergyItemSlots", energyInvTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Upgrades")) {
            CompoundTag ups = tag.getCompound("Upgrades");
            processor.getMutableInstalledUpgrades().clear();
            for (String k : ups.getAllKeys()) {
                processor.getMutableInstalledUpgrades().put(k, ups.getInt(k));
            }
            processor.recomputeStats();
        }
        if (tag.contains("StoredFe")) processor.setStoredFe(tag.getLong("StoredFe"));
        if (tag.contains("Enabled")) processor.setEnabled(tag.getBoolean("Enabled"));
        if (tag.contains("AutoEject")) autoEjectEnabled = tag.getBoolean("AutoEject");
        if (tag.contains("AutoSort")) autoSortEnabled = tag.getBoolean("AutoSort");

        int[] lp = tag.getIntArray("LaneProgress");
        int[] lm = tag.getIntArray("LaneMaxProgress");
        for (int i = 0; i < laneCount; i++) {
            if (i < lp.length) laneProgress[i] = lp[i];
            if (i < lm.length) laneMaxProgress[i] = lm[i];
        }

        int[] eModes = tag.getIntArray("EnergyModes");
        int[] iModes = tag.getIntArray("ItemModes");
        int[] x1Modes = tag.getIntArray("Extra1Modes");
        int[] x2Modes = tag.getIntArray("Extra2Modes");
        for (JkeFace face : JkeFace.values()) {
            int o = face.ordinal();
            if (o < eModes.length) energyModes.put(face, PortMode.byId(eModes[o]));
            if (o < iModes.length) itemModes.put(face, PortMode.byId(iModes[o]));
            if (o < x1Modes.length) {
                PortMode m = PortMode.byId(x1Modes[o]);
                extra1Modes.put(face, isPortModeAllowed(PortType.EXTRA_1, m) ? m : PortMode.DISABLED);
            }
            if (o < x2Modes.length) {
                PortMode m = PortMode.byId(x2Modes[o]);
                extra2Modes.put(face, isPortModeAllowed(PortType.EXTRA_2, m) ? m : PortMode.DISABLED);
            }
        }

        if (tag.hasUUID("OwnerUuid")) ownerUuid = tag.getUUID("OwnerUuid");
        ownerName = tag.getString("OwnerName");
        securityMode = SecurityMode.byId(tag.getInt("SecurityMode"));
        redstoneMode = RedstoneMode.byId(tag.getInt("RedstoneMode"));

        trustedUuids.clear();
        for (Tag t : tag.getList("TrustedUuids", Tag.TAG_STRING)) {
            try { trustedUuids.add(UUID.fromString(t.getAsString())); } catch (IllegalArgumentException ignored) {}
        }
        trustedNames.clear();
        CompoundTag tNames = tag.getCompound("TrustedNames");
        for (String k : tNames.getAllKeys()) {
            try { trustedNames.put(UUID.fromString(k), tNames.getString(k)); } catch (IllegalArgumentException ignored) {}
        }

        ContainerHelper.loadAllItems(tag, inventory.getItems(), registries);
        if (tag.contains("EnergyItemSlots")) {
            ContainerHelper.loadAllItems(tag.getCompound("EnergyItemSlots"), energyItemSlots.getItems(), registries);
        }
    }

    public void syncToClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putLong("SyncStoredFe", processor.getStoredFe());
        tag.putLong("SyncCapFe", processor.getEffectiveCapacityFe());
        tag.putIntArray("SyncLaneProg", laneProgress);
        tag.putIntArray("SyncLaneMax", laneMaxProgress);
        tag.putDouble("SyncSpd", processor.getSpeedMultiplier());
        tag.putDouble("SyncEff", processor.getEfficiencyMultiplier());
        tag.putDouble("SyncBonus", processor.getBonusOutputChance());
        tag.putLong("SyncUse", clientEnergyPerTickFe);
        tag.putLong("SyncMaxIn", processor.getEffectiveMaxInputFe());
        tag.putBoolean("SyncEnabled", processor.isEnabled());
        tag.putInt("SyncStatus", clientStatusCode);
        tag.putBoolean("SyncAutoEject", autoEjectEnabled);
        tag.putBoolean("SyncAutoSort", autoSortEnabled);

        int[] eModes = new int[6];
        int[] iModes = new int[6];
        int[] x1Modes = new int[6];
        int[] x2Modes = new int[6];
        for (JkeFace face : JkeFace.values()) {
            eModes[face.ordinal()] = getPortMode(PortType.ENERGY, face).getId();
            iModes[face.ordinal()] = getPortMode(PortType.ITEM, face).getId();
            x1Modes[face.ordinal()] = getPortMode(PortType.EXTRA_1, face).getId();
            x2Modes[face.ordinal()] = getPortMode(PortType.EXTRA_2, face).getId();
        }
        tag.putIntArray("SyncEM", eModes);
        tag.putIntArray("SyncIM", iModes);
        tag.putIntArray("SyncX1", x1Modes);
        tag.putIntArray("SyncX2", x2Modes);

        CompoundTag ups = new CompoundTag();
        for (var e : processor.getInstalledUpgrades().entrySet()) ups.putInt(e.getKey(), e.getValue());
        tag.put("SyncUps", ups);

        if (ownerUuid != null) tag.putUUID("SyncOwner", ownerUuid);
        tag.putString("SyncOwnerName", ownerName == null ? "" : ownerName);
        tag.putInt("SyncSec", securityMode.getId());
        tag.putInt("SyncRed", redstoneMode.getId());
        CompoundTag tNames = new CompoundTag();
        for (var e : trustedNames.entrySet()) tNames.putString(e.getKey().toString(), e.getValue());
        tag.put("SyncTN", tNames);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag.contains("SyncStoredFe")) clientStoredFe = tag.getLong("SyncStoredFe");
        if (tag.contains("SyncCapFe")) clientCapacityFe = tag.getLong("SyncCapFe");
        if (tag.contains("SyncLaneProg")) clientLaneProgress = tag.getIntArray("SyncLaneProg");
        if (tag.contains("SyncLaneMax")) clientLaneMaxProgress = tag.getIntArray("SyncLaneMax");
        if (tag.contains("SyncSpd")) clientSpeedMult = tag.getDouble("SyncSpd");
        if (tag.contains("SyncEff")) clientEfficiencyMult = tag.getDouble("SyncEff");
        if (tag.contains("SyncBonus")) clientBonusChance = tag.getDouble("SyncBonus");
        if (tag.contains("SyncUse")) clientEnergyPerTickFe = tag.getLong("SyncUse");
        if (tag.contains("SyncMaxIn")) clientMaxInputFe = tag.getLong("SyncMaxIn");
        if (tag.contains("SyncEnabled")) clientEnabled = tag.getBoolean("SyncEnabled");
        if (tag.contains("SyncStatus")) clientStatusCode = tag.getInt("SyncStatus");
        if (tag.contains("SyncAutoEject")) clientAutoEjectEnabled = tag.getBoolean("SyncAutoEject");
        if (tag.contains("SyncAutoSort")) clientAutoSortEnabled = tag.getBoolean("SyncAutoSort");

        int[] eModes = tag.getIntArray("SyncEM");
        int[] iModes = tag.getIntArray("SyncIM");
        int[] x1Modes = tag.getIntArray("SyncX1");
        int[] x2Modes = tag.getIntArray("SyncX2");
        for (JkeFace face : JkeFace.values()) {
            int o = face.ordinal();
            if (o < eModes.length) energyModes.put(face, PortMode.byId(eModes[o]));
            if (o < iModes.length) itemModes.put(face, PortMode.byId(iModes[o]));
            if (o < x1Modes.length) extra1Modes.put(face, PortMode.byId(x1Modes[o]));
            if (o < x2Modes.length) extra2Modes.put(face, PortMode.byId(x2Modes[o]));
        }

        if (tag.contains("SyncUps")) {
            CompoundTag ups = tag.getCompound("SyncUps");
            processor.getMutableInstalledUpgrades().clear();
            for (String k : ups.getAllKeys()) processor.getMutableInstalledUpgrades().put(k, ups.getInt(k));
            processor.recomputeStats();
        }

        if (tag.hasUUID("SyncOwner")) ownerUuid = tag.getUUID("SyncOwner");
        ownerName = tag.getString("SyncOwnerName");
        securityMode = SecurityMode.byId(tag.getInt("SyncSec"));
        redstoneMode = RedstoneMode.byId(tag.getInt("SyncRed"));
        trustedNames.clear();
        CompoundTag tNames = tag.getCompound("SyncTN");
        for (String k : tNames.getAllKeys()) {
            try { trustedNames.put(UUID.fromString(k), tNames.getString(k)); } catch (IllegalArgumentException ignored) {}
        }
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        CompoundTag tag = pkt.getTag();
        if (tag != null) {
            handleUpdateTag(tag, registries);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.literal(machineSpec.getDisplayName());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new MetallurgicInfuserMenu(containerId, playerInventory, this);
    }
}
