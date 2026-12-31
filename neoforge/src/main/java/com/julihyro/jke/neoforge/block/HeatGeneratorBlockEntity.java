package com.julihyro.jke.neoforge.block;

import com.julihyro.jke.api.energy.IEnergyItemSlots;
import com.julihyro.jke.api.energy.IPortConfigurable;
import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.api.generator.AbstractGeneratorProcessor;
import com.julihyro.jke.api.generator.GeneratorSpecBuilder;
import com.julihyro.jke.api.generator.IGeneratorSpec;
import com.julihyro.jke.api.machine.IRedstoneControllable;
import com.julihyro.jke.api.machine.IStateToggleable;
import com.julihyro.jke.api.machine.RedstoneMode;
import com.julihyro.jke.api.security.ISecurable;
import com.julihyro.jke.api.security.SecurityMode;
import com.julihyro.jke.core.generator.CoreHeatGeneratorTier;
import com.julihyro.jke.core.upgrade.CoreUpgradeCards;
import com.julihyro.jke.core.upgrade.JkeUpgradeRegistry;
import com.julihyro.jke.neoforge.generator.heat.HeatFuelEntry;
import com.julihyro.jke.neoforge.generator.heat.HeatGeneratorFuelRegistry;
import com.julihyro.jke.neoforge.menu.HeatGeneratorMenu;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import com.julihyro.jke.neoforge.util.FaceConversion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * BlockEntity for tiered Heat Generators.
 * Converts items matching {@code jke:heat_generator} JSON fuel lists into internal hot fluid (mB),
 * then consumes mB/t to produce FE/t.
 *
 * <p>Port restrictions:
 * <ul>
 *   <li>{@link PortType#ENERGY}: {@code {DISABLED, OUTPUT}}</li>
 *   <li>{@link PortType#ITEM}: {@code {DISABLED, INPUT}}</li>
 * </ul>
 */
public final class HeatGeneratorBlockEntity extends BlockEntity
        implements MenuProvider, IPortConfigurable, IStateToggleable, ISecurable, IEnergyItemSlots, IRedstoneControllable {

    public static final int SLOT_FUEL = 0;

    private static final Set<PortMode> ENERGY_ALLOWED = EnumSet.of(PortMode.DISABLED, PortMode.OUTPUT);
    private static final Set<PortMode> ITEM_ALLOWED = EnumSet.of(PortMode.DISABLED, PortMode.INPUT);

    public static IGeneratorSpec buildSpecForTier(CoreHeatGeneratorTier tier) {
        CoreHeatGeneratorTier t = tier == null ? CoreHeatGeneratorTier.BASIC : tier;
        return GeneratorSpecBuilder.create(t.getBlockId())
                .displayName(t.getDisplayName())
                .baseCapacityFe(t.getBaseCapacityFe())
                .baseMaxOutputFe(t.getBaseMaxOutputFe())
                .supportedUpgrades(
                        CoreUpgradeCards.ENERGY_ID,
                        CoreUpgradeCards.IO_ID,
                        CoreUpgradeCards.SPEED_ID,
                        CoreUpgradeCards.EFFICIENCY_ID,
                        CoreUpgradeCards.TANK_ID
                )
                .maxUpgradesPerCard(t.getMachineTier().getMaxUpgradeCount(CoreUpgradeCards.SPEED_ID))
                .build();
    }

    private final CoreHeatGeneratorTier tier;
    private final IGeneratorSpec spec;
    private final AbstractGeneratorProcessor processor;

    private final SimpleContainer inventory = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            HeatGeneratorBlockEntity.this.setChanged();
        }
    };
    private final SimpleContainer energyItemSlots = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            HeatGeneratorBlockEntity.this.setChanged();
        }
    };

    private final Map<JkeFace, PortMode> energyModes = new EnumMap<>(JkeFace.class);
    private final Map<JkeFace, PortMode> itemModes = new EnumMap<>(JkeFace.class);

    private int storedMb = 0;
    private long clientStoredFe;
    private long clientCapacityFe;
    private long clientMaxOutputFe;
    private int clientStoredMb;
    private int clientMaxMb;
    private long clientCurrentFePerTick;
    private int clientCurrentMbPerTick;
    private boolean clientEnabled = true;
    private int clientStatusCode = 0;

    private UUID ownerUuid;
    private String ownerName = "";
    private SecurityMode securityMode = SecurityMode.PUBLIC;
    private final Set<UUID> trustedUuids = new HashSet<>();
    private final Map<UUID, String> trustedNames = new LinkedHashMap<>();
    private RedstoneMode redstoneMode = RedstoneMode.IGNORED;

    public HeatGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(JkeRegistries.HEAT_GENERATOR_BE.get(), pos, state);
        this.tier = state.getBlock() instanceof HeatGeneratorBlock hb ? hb.getTier() : CoreHeatGeneratorTier.BASIC;
        this.spec = buildSpecForTier(this.tier);
        this.processor = new AbstractGeneratorProcessor(this.spec, JkeUpgradeRegistry.getInstance());

        this.clientCapacityFe = spec.getBaseCapacityFe();
        this.clientMaxOutputFe = spec.getBaseMaxOutputFe();
        this.clientMaxMb = getEffectiveMaxMb();

        for (JkeFace face : JkeFace.values()) {
            energyModes.put(face, PortMode.DISABLED);
            itemModes.put(face, PortMode.DISABLED);
        }
    }

    public CoreHeatGeneratorTier getTier() { return tier; }
    public IGeneratorSpec getGeneratorSpec() { return spec; }
    public AbstractGeneratorProcessor getProcessor() { return processor; }
    public SimpleContainer getInventory() { return inventory; }
    public SimpleContainer getEnergyItemSlots() { return energyItemSlots; }

    public int getStoredMb() { return storedMb; }
    public void setStoredMb(int mb) { this.storedMb = Math.max(0, Math.min(getEffectiveMaxMb(), mb)); }
    public int getEffectiveMaxMb() {
        return Math.max(1000, (int) Math.round(tier.getBaseTankCapacityMb() * processor.getTankMultiplier()));
    }

    public long getClientStoredFe() { return clientStoredFe; }
    public long getClientCapacityFe() { return clientCapacityFe; }
    public long getClientMaxOutputFe() { return clientMaxOutputFe; }
    public int getClientStoredMb() { return clientStoredMb; }
    public int getClientMaxMb() { return clientMaxMb; }
    public long getClientCurrentFePerTick() { return clientCurrentFePerTick; }
    public int getClientCurrentMbPerTick() { return clientCurrentMbPerTick; }
    public boolean isClientEnabled() { return clientEnabled; }
    public int getClientStatusCode() { return clientStatusCode; }

    @Override public boolean supportsDischargeSlot() { return false; }
    @Override public boolean supportsChargeSlot() { return true; }
    @Override public long getChargeSlotMaxFePerTick() { return processor.getEffectiveMaxOutputFe(); }
    @Override public long getDischargeSlotMaxFePerTick() { return 0L; }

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

    public void removeTrustedWithName(UUID uuid) { removeTrusted(uuid); }

    @Override public boolean isEnabled() { return processor.isEnabled(); }

    @Override
    public void setEnabled(boolean enabled) {
        processor.setEnabled(enabled);
        setChanged();
        syncToClient();
    }

    public JkeFace getFacing() {
        Direction dir = getBlockState().hasProperty(HeatGeneratorBlock.FACING)
                ? getBlockState().getValue(HeatGeneratorBlock.FACING)
                : Direction.NORTH;
        return FaceConversion.toJkeFace(dir);
    }

    @Override
    public boolean supportsPortType(PortType type) {
        return type == PortType.ENERGY || type == PortType.ITEM;
    }

    @Override
    public Set<PortMode> getAllowedPortModes(PortType type) {
        if (type == PortType.ENERGY) return ENERGY_ALLOWED;
        if (type == PortType.ITEM) return ITEM_ALLOWED;
        return EnumSet.of(PortMode.DISABLED);
    }

    @Override public boolean supportsAutoEject(PortType type) { return false; }

    @Override
    public PortMode getPortMode(PortType type, JkeFace face) {
        if (type == PortType.ENERGY) return energyModes.getOrDefault(face, PortMode.DISABLED);
        if (type == PortType.ITEM) return itemModes.getOrDefault(face, PortMode.DISABLED);
        return PortMode.DISABLED;
    }

    @Override
    public void setPortMode(PortType type, JkeFace face, PortMode mode) {
        PortMode safe = mode == null ? PortMode.DISABLED : mode;
        if (!isPortModeAllowed(type, safe)) return;
        if (type == PortType.ENERGY) energyModes.put(face, safe);
        else if (type == PortType.ITEM) itemModes.put(face, safe);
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
        if (storedMb > 0) {
            stack.set(JkeRegistries.STORED_FLUID_MB.get(), storedMb);
        }
        var ups = processor.getInstalledUpgrades();
        if (!ups.isEmpty()) {
            stack.set(JkeRegistries.STORED_UPGRADES.get(), new LinkedHashMap<>(ups));
        }
        return stack;
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        processor.resetTickOutputBudget();

        int maxMb = getEffectiveMaxMb();
        if (storedMb > maxMb) storedMb = maxMb;

        // 1. Convert fuel item into hot fluid (mB) whenever tank has enough room
        tryConsumeFuelToFluid(maxMb);

        // 2. Generate FE/t by consuming hot fluid (mB/t) — never free
        long genFe = 0L;
        int drainMb = 0;
        if (!processor.isEnabled() || !isRedstoneAllowed()) {
            processor.setStatus(AbstractGeneratorProcessor.Status.PAUSED);
        } else if (processor.isBufferFull()) {
            processor.setStatus(AbstractGeneratorProcessor.Status.BUFFER_FULL);
        } else {
            int desiredDrain = Math.max(1, (int) Math.round(tier.getBaseMbPerTick() * processor.getSpeedMultiplier()));
            if (storedMb >= desiredDrain) {
                long feOut = Math.max(1L, Math.round(
                        tier.getBaseGenerationFePerTick()
                                * processor.getSpeedMultiplier()
                                * processor.getEfficiencyMultiplier()
                ));
                long accepted = processor.produceEnergy(feOut);
                if (accepted > 0L) {
                    storedMb -= desiredDrain;
                    genFe = accepted;
                    drainMb = desiredDrain;
                    processor.setStatus(AbstractGeneratorProcessor.Status.GENERATING);
                    setChanged();
                } else {
                    processor.setStatus(AbstractGeneratorProcessor.Status.BUFFER_FULL);
                }
            } else {
                processor.setStatus(AbstractGeneratorProcessor.Status.IDLE);
            }
        }

        clientCurrentFePerTick = genFe;
        clientCurrentMbPerTick = drainMb;

        // 3. Charge portable item in charge slot
        chargeSlotItem();

        // 4. Auto-push FE to adjacent blocks on ENERGY=OUTPUT faces
        pushEnergyToNeighbors();

        if (level.getGameTime() % 5 == 0) {
            syncToClient();
        }
    }

    private void tryConsumeFuelToFluid(int maxMb) {
        ItemStack fuelStack = inventory.getItem(SLOT_FUEL);
        if (fuelStack.isEmpty()) return;
        HeatFuelEntry match = HeatGeneratorFuelRegistry.findMatch(fuelStack);
        if (match == null) return;
        if (maxMb - storedMb < match.fluidMb()) return;

        ItemStack remainder = HeatGeneratorFuelRegistry.createRemainderStack(match);
        if (!remainder.isEmpty()) {
            if (fuelStack.getCount() == 1) {
                inventory.setItem(SLOT_FUEL, remainder);
            } else {
                return; // Don't destroy container items when stacked without room
            }
        } else {
            fuelStack.shrink(1);
        }
        storedMb = Math.min(maxMb, storedMb + match.fluidMb());
        setChanged();
    }

    private void chargeSlotItem() {
        ItemStack chargeStack = energyItemSlots.getItem(0);
        if (chargeStack.isEmpty()) return;
        IEnergyStorage itemEnergy = chargeStack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (itemEnergy == null || !itemEnergy.canReceive()) return;
        long available = Math.min(processor.getRemainingOutputBudgetFe(), processor.getStoredFe());
        if (available <= 0L) return;
        int toSend = (int) Math.min(Integer.MAX_VALUE, available);
        int sent = itemEnergy.receiveEnergy(toSend, false);
        if (sent > 0) {
            processor.extractEnergy(sent, false);
            setChanged();
        }
    }

    private void pushEnergyToNeighbors() {
        if (level == null || processor.getStoredFe() <= 0L) return;
        for (JkeFace face : JkeFace.values()) {
            if (getPortMode(PortType.ENERGY, face) != PortMode.OUTPUT) continue;
            long budget = Math.min(processor.getRemainingOutputBudgetFe(), processor.getStoredFe());
            if (budget <= 0L) break;

            Direction dir = FaceConversion.toDirection(face);
            BlockPos neighborPos = worldPosition.relative(dir);
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, neighborPos, dir.getOpposite());
            if (target == null || !target.canReceive()) continue;

            int maxSend = (int) Math.min(Integer.MAX_VALUE, budget);
            int accepted = target.receiveEnergy(maxSend, false);
            if (accepted > 0) {
                processor.extractEnergy(accepted, false);
                setChanged();
            }
        }
    }

    @Nullable
    public IEnergyStorage getEnergyStorageForFace(@Nullable Direction side) {
        if (side == null) return null;
        PortMode mode = getPortMode(PortType.ENERGY, FaceConversion.toJkeFace(side));
        if (mode != PortMode.OUTPUT) return null;
        return new IEnergyStorage() {
            @Override public int receiveEnergy(int toReceive, boolean simulate) { return 0; }
            @Override
            public int extractEnergy(int toExtract, boolean simulate) {
                long got = processor.extractEnergy(toExtract, simulate);
                if (!simulate && got > 0L) setChanged();
                return (int) Math.min(Integer.MAX_VALUE, got);
            }
            @Override public int getEnergyStored() { return (int) Math.min(Integer.MAX_VALUE, processor.getStoredFe()); }
            @Override public int getMaxEnergyStored() { return (int) Math.min(Integer.MAX_VALUE, processor.getEffectiveCapacityFe()); }
            @Override public boolean canExtract() { return true; }
            @Override public boolean canReceive() { return false; }
        };
    }

    @Nullable
    public IItemHandler getItemHandlerForFace(@Nullable Direction side) {
        if (side == null) return null;
        if (getPortMode(PortType.ITEM, FaceConversion.toJkeFace(side)) != PortMode.INPUT) return null;
        return new IItemHandler() {
            @Override public int getSlots() { return 1; }
            @Override public ItemStack getStackInSlot(int slot) { return inventory.getItem(SLOT_FUEL); }
            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (stack.isEmpty() || HeatGeneratorFuelRegistry.findMatch(stack) == null) return stack;
                ItemStack cur = inventory.getItem(SLOT_FUEL);
                if (cur.isEmpty()) {
                    int take = Math.min(stack.getCount(), stack.getMaxStackSize());
                    if (!simulate) {
                        inventory.setItem(SLOT_FUEL, stack.copyWithCount(take));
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
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
            @Override public int getSlotLimit(int slot) { return 64; }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return HeatGeneratorFuelRegistry.findMatch(stack) != null; }
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("StoredFe", processor.getStoredFe());
        tag.putInt("StoredMb", storedMb);
        tag.putBoolean("Enabled", processor.isEnabled());

        int[] eModes = new int[6];
        int[] iModes = new int[6];
        for (JkeFace face : JkeFace.values()) {
            eModes[face.ordinal()] = getPortMode(PortType.ENERGY, face).getId();
            iModes[face.ordinal()] = getPortMode(PortType.ITEM, face).getId();
        }
        tag.putIntArray("EnergyModes", eModes);
        tag.putIntArray("ItemModes", iModes);

        CompoundTag ups = new CompoundTag();
        for (var e : processor.getInstalledUpgrades().entrySet()) ups.putInt(e.getKey(), e.getValue());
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
            for (String k : ups.getAllKeys()) processor.getMutableInstalledUpgrades().put(k, ups.getInt(k));
            processor.recomputeStats();
        }
        if (tag.contains("StoredFe")) processor.setStoredFe(tag.getLong("StoredFe"));
        if (tag.contains("StoredMb")) storedMb = Math.max(0, Math.min(getEffectiveMaxMb(), tag.getInt("StoredMb")));
        if (tag.contains("Enabled")) processor.setEnabled(tag.getBoolean("Enabled"));

        int[] eModes = tag.getIntArray("EnergyModes");
        int[] iModes = tag.getIntArray("ItemModes");
        for (JkeFace face : JkeFace.values()) {
            int o = face.ordinal();
            if (o < eModes.length) {
                PortMode m = PortMode.byId(eModes[o]);
                energyModes.put(face, isPortModeAllowed(PortType.ENERGY, m) ? m : PortMode.DISABLED);
            }
            if (o < iModes.length) {
                PortMode m = PortMode.byId(iModes[o]);
                itemModes.put(face, isPortModeAllowed(PortType.ITEM, m) ? m : PortMode.DISABLED);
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
        tag.putLong("SyncMaxOut", processor.getEffectiveMaxOutputFe());
        tag.putInt("SyncStoredMb", storedMb);
        tag.putInt("SyncMaxMb", getEffectiveMaxMb());
        tag.putLong("SyncFeTick", clientCurrentFePerTick);
        tag.putInt("SyncMbTick", clientCurrentMbPerTick);
        tag.putBoolean("SyncEnabled", processor.isEnabled());
        tag.putInt("SyncStatus", processor.getStatus().getCode());

        int[] eModes = new int[6];
        int[] iModes = new int[6];
        for (JkeFace face : JkeFace.values()) {
            eModes[face.ordinal()] = getPortMode(PortType.ENERGY, face).getId();
            iModes[face.ordinal()] = getPortMode(PortType.ITEM, face).getId();
        }
        tag.putIntArray("SyncEM", eModes);
        tag.putIntArray("SyncIM", iModes);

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
        if (tag.contains("SyncMaxOut")) clientMaxOutputFe = tag.getLong("SyncMaxOut");
        if (tag.contains("SyncStoredMb")) clientStoredMb = tag.getInt("SyncStoredMb");
        if (tag.contains("SyncMaxMb")) clientMaxMb = tag.getInt("SyncMaxMb");
        if (tag.contains("SyncFeTick")) clientCurrentFePerTick = tag.getLong("SyncFeTick");
        if (tag.contains("SyncMbTick")) clientCurrentMbPerTick = tag.getInt("SyncMbTick");
        if (tag.contains("SyncEnabled")) clientEnabled = tag.getBoolean("SyncEnabled");
        if (tag.contains("SyncStatus")) clientStatusCode = tag.getInt("SyncStatus");

        int[] eModes = tag.getIntArray("SyncEM");
        int[] iModes = tag.getIntArray("SyncIM");
        for (JkeFace face : JkeFace.values()) {
            int o = face.ordinal();
            if (o < eModes.length) energyModes.put(face, PortMode.byId(eModes[o]));
            if (o < iModes.length) itemModes.put(face, PortMode.byId(iModes[o]));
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
        return Component.literal(spec.getDisplayName());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new HeatGeneratorMenu(containerId, playerInventory, this);
    }
}
