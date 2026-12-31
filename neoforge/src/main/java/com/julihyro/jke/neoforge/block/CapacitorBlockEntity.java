package com.julihyro.jke.neoforge.block;

import com.julihyro.jke.api.block.IWrenchRotatable;
import com.julihyro.jke.api.capacitor.ICapacitorTier;
import com.julihyro.jke.api.energy.IEnergyItemSlots;
import com.julihyro.jke.api.energy.IPortConfigurable;
import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.api.machine.IRedstoneControllable;
import com.julihyro.jke.api.machine.IStateToggleable;
import com.julihyro.jke.api.machine.RedstoneMode;
import java.util.LinkedHashMap;
import com.julihyro.jke.api.multiblock.BlockCoord;
import com.julihyro.jke.api.security.ISecurable;
import com.julihyro.jke.api.security.SecurityMode;
import com.julihyro.jke.api.upgrade.IUpgradeable;
import com.julihyro.jke.core.capacitor.CoreCapacitorTier;
import com.julihyro.jke.core.multiblock.CapacitorNodeState;
import com.julihyro.jke.core.multiblock.JkeMultiblockEngine;
import com.julihyro.jke.core.multiblock.ProgressBarConfig;
import com.julihyro.jke.neoforge.menu.CapacitorMenu;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import com.julihyro.jke.neoforge.util.FaceConversion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/**
 * NeoForge BlockEntity bridging world persistence and {@link IEnergyStorage} (FE)
 * to {@link CapacitorNodeState} and {@link JkeMultiblockEngine}.
 * Enforces a SINGLE global hard-cap per-tick IO budget across all faces (and across a formed multiblock).
 */
public final class CapacitorBlockEntity extends BlockEntity implements IWrenchRotatable, MenuProvider, IPortConfigurable, IStateToggleable, ISecurable, IEnergyItemSlots, IRedstoneControllable {
    private static final Logger LOGGER = LoggerFactory.getLogger(CapacitorBlockEntity.class);
    private static final int SYNC_INTERVAL_TICKS = 5;

    private final CapacitorNodeState nodeState;
    private final SimpleContainer energyItemSlots = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            CapacitorBlockEntity.this.setChanged();
        }
    };

    private long windowInputFe = 0L;
    private long windowOutputFe = 0L;
    private long lastInputFePerTick = 0L;
    private long lastOutputFePerTick = 0L;

    private boolean clientFormed = false;
    private boolean clientIsController = true;
    private int clientBoundsWidth = 1;
    private int clientBoundsDepth = 1;
    private int clientBoundsHeight = 1;
    private int clientMemberCount = 1;
    private long clientStoredFe = 0L;
    private long clientCapacityFe = 0L;
    private long clientInputRate = 0L;
    private long clientOutputRate = 0L;
    private long clientMaxInputFe = 0L;
    private long clientMaxOutputFe = 0L;
    private int clientTotalUpgrades = 0;
    private int clientMaxUpgradesPerCard = 0;
    private final Map<String, Integer> clientClusterUpgrades = new LinkedHashMap<>();
    private final Map<String, Integer> clientMaxUpgradesMap = new LinkedHashMap<>();
    private boolean clientEnabled = true;
    private UUID ownerUuid;
    private String ownerName = "";
    private SecurityMode securityMode = SecurityMode.PUBLIC;
    private final Set<UUID> trustedUuids = new HashSet<>();
    private final Map<UUID, String> trustedNames = new LinkedHashMap<>();
    private RedstoneMode redstoneMode = RedstoneMode.IGNORED;
    private final ProgressBarConfig clientProgressConfig = ProgressBarConfig.allEnabled();
    private final Map<JkeFace, PortMode> clientEffectiveModes = new EnumMap<>(JkeFace.class);

    public CapacitorBlockEntity(BlockPos pos, BlockState state) {
        super(JkeRegistries.CAPACITOR_BE.get(), pos, state);
        ICapacitorTier tier = state.getBlock() instanceof CapacitorBlock cb ? cb.getTier() : CoreCapacitorTier.IRON;
        JkeFace facing = state.hasProperty(CapacitorBlock.FACING)
                ? FaceConversion.toJkeFace(state.getValue(CapacitorBlock.FACING))
                : JkeFace.NORTH;
        this.nodeState = new CapacitorNodeState(FaceConversion.toCoord(pos), tier, facing);
        this.clientMaxInputFe = nodeState.getEffectiveMaxInputFe();
        this.clientMaxOutputFe = nodeState.getEffectiveMaxOutputFe();
        for (JkeFace face : JkeFace.values()) {
            clientEffectiveModes.put(face, PortMode.DISABLED);
        }
    }

    public CapacitorNodeState getNodeState() { return nodeState; }
    /** Local container persisted on this block entity (used when single or when this block is the controller). */
    public SimpleContainer getEnergyItemSlots() { return energyItemSlots; }

    /** Shared container for the active multiblock controller (so all blocks in a multiblock share the same 2 Charge/Discharge slots). */
    public SimpleContainer getSharedEnergyItemSlots() {
        return getBudgetHolder().energyItemSlots;
    }

    /**
     * Merges any upgrades sitting on non-controller member blocks into the cluster controller
     * so formed multiblocks act as a single unified upgrade bank with zero lost cards.
     */
    private void mergeMemberUpgradesInto(CapacitorBlockEntity holder, JkeMultiblockEngine.FormedMultiblock cluster) {
        if (level == null || level.isClientSide) return;
        boolean changed = false;
        for (BlockCoord m : cluster.members()) {
            if (level.getBlockEntity(FaceConversion.toBlockPos(m)) instanceof CapacitorBlockEntity memberBe && memberBe != holder) {
                Map<String, Integer> mUps = memberBe.nodeState.getMutableInstalledUpgrades();
                if (!mUps.isEmpty()) {
                    for (Map.Entry<String, Integer> e : new java.util.ArrayList<>(mUps.entrySet())) {
                        int count = e.getValue();
                        if (count > 0) {
                            int cur = holder.nodeState.getInstalledUpgrades().getOrDefault(e.getKey(), 0);
                            holder.nodeState.onUpgradeChanged(e.getKey(), cur + count);
                            changed = true;
                        }
                    }
                    mUps.clear();
                    memberBe.nodeState.recomputeStats();
                    memberBe.setChanged();
                }
            }
        }
        if (changed) {
            holder.setChanged();
            syncClusterToClients();
        }
    }

    /**
     * Returns the unified upgrade target for this Capacitor.
     * When formed as a multiblock, all blocks share the controller's upgrade inventory,
     * and max upgrades per card scales to the sum of every member block's tier cap.
     */
    public IUpgradeable getSharedUpgradeTarget() {
        if (level == null || level.isClientSide) return nodeState;
        JkeMultiblockEngine engine = CapacitorMultiblockManager.get(level);
        Optional<JkeMultiblockEngine.FormedMultiblock> clusterOpt = engine.getCluster(nodeState.getCoord());
        if (clusterOpt.isEmpty()) return nodeState;

        CapacitorBlockEntity holder = getBudgetHolder();
        JkeMultiblockEngine.FormedMultiblock cluster = clusterOpt.get();
        mergeMemberUpgradesInto(holder, cluster);

        return new IUpgradeable() {
            @Override
            public Set<String> getSupportedUpgradeIds() {
                return holder.nodeState.getSupportedUpgradeIds();
            }

            @Override
            public int getMaxUpgradeCount(String cardId) {
                int totalMax = 0;
                for (BlockCoord m : cluster.members()) {
                    if (level.getBlockEntity(FaceConversion.toBlockPos(m)) instanceof CapacitorBlockEntity memberBe) {
                        totalMax += memberBe.nodeState.getMaxUpgradeCount(cardId);
                    }
                }
                return Math.max(holder.nodeState.getMaxUpgradeCount(cardId), totalMax);
            }

            @Override
            public Map<String, Integer> getInstalledUpgrades() {
                return holder.nodeState.getInstalledUpgrades();
            }

            @Override
            public void onUpgradeChanged(String cardId, int newCount) {
                holder.nodeState.onUpgradeChanged(cardId, newCount);
                holder.setChanged();
                syncClusterToClients();
            }

            @Override
            public boolean canExportUpgrade(String cardId, int amount) {
                return holder.nodeState.canExportUpgrade(cardId, amount);
            }

            @Override
            public String getExportBlockedReason(String cardId, int amount) {
                return holder.nodeState.getExportBlockedReason(cardId, amount);
            }
        };
    }

    /** Sends updated block sync packets to every member of the formed multiblock (or just this block if single). */
    public void syncClusterToClients() {
        if (level == null || level.isClientSide) return;
        JkeMultiblockEngine engine = CapacitorMultiblockManager.get(level);
        Optional<JkeMultiblockEngine.FormedMultiblock> clusterOpt = engine.getCluster(nodeState.getCoord());
        if (clusterOpt.isPresent()) {
            for (BlockCoord m : clusterOpt.get().members()) {
                if (level.getBlockEntity(FaceConversion.toBlockPos(m)) instanceof CapacitorBlockEntity memberBe) {
                    memberBe.syncToClient();
                }
            }
        } else {
            syncToClient();
        }
    }

    @Override public boolean supportsDischargeSlot() { return true; }
    @Override public boolean supportsChargeSlot() { return true; }
    @Override public long getDischargeSlotMaxFePerTick() { return getClusterEffectiveMaxInputFe(); }
    @Override public long getChargeSlotMaxFePerTick() { return getClusterEffectiveMaxOutputFe(); }

    @Override
    public boolean isEnabled() {
        if (level != null && !level.isClientSide) {
            return getBudgetHolder().nodeState.isEnabled();
        }
        return clientEnabled;
    }

    @Override
    public void setEnabled(boolean enabled) {
        CapacitorBlockEntity holder = getBudgetHolder();
        holder.nodeState.setEnabled(enabled);
        nodeState.setEnabled(enabled);
        holder.setChanged();
        setChanged();
        if (level != null && !level.isClientSide) {
            JkeMultiblockEngine engine = CapacitorMultiblockManager.get(level);
            Optional<JkeMultiblockEngine.FormedMultiblock> cluster = engine.getCluster(nodeState.getCoord());
            if (cluster.isPresent()) {
                for (BlockCoord m : cluster.get().members()) {
                    if (level.getBlockEntity(FaceConversion.toBlockPos(m)) instanceof CapacitorBlockEntity memberBe) {
                        memberBe.nodeState.setEnabled(enabled);
                        memberBe.setChanged();
                        memberBe.syncToClient();
                    }
                }
            } else {
                syncToClient();
            }
        }
    }

    public boolean isClientEnabled() { return clientEnabled; }

    @Override public UUID getOwnerUuid() { return ownerUuid; }
    @Override public String getOwnerName() { return ownerName; }
    @Override
    public void setOwner(UUID uuid, String name) {
        this.ownerUuid = uuid;
        this.ownerName = name == null ? "" : name;
        setChanged();
        syncToClient();
    }

    @Override public SecurityMode getSecurityMode() { return securityMode; }
    @Override
    public void setSecurityMode(SecurityMode mode) {
        this.securityMode = mode == null ? SecurityMode.PUBLIC : mode;
        setChanged();
        syncToClient();
    }

    @Override public Set<UUID> getTrustedUuids() { return trustedUuids; }
    public Map<UUID, String> getTrustedNames() { return trustedNames; }

    public void addTrustedWithName(UUID uuid, String name) {
        if (uuid == null) return;
        trustedUuids.add(uuid);
        trustedNames.put(uuid, name == null ? uuid.toString().substring(0, 8) : name);
        setChanged();
        syncToClient();
    }

    public void removeTrustedWithName(UUID uuid) {
        if (uuid == null) return;
        trustedUuids.remove(uuid);
        trustedNames.remove(uuid);
        setChanged();
        syncToClient();
    }

    @Override
    public RedstoneMode getRedstoneMode() {
        if (level != null && !level.isClientSide) {
            return getBudgetHolder().redstoneMode;
        }
        return redstoneMode;
    }

    @Override
    public void setRedstoneMode(RedstoneMode mode) {
        RedstoneMode safe = mode == null ? RedstoneMode.IGNORED : mode;
        CapacitorBlockEntity holder = getBudgetHolder();
        holder.redstoneMode = safe;
        this.redstoneMode = safe;
        holder.setChanged();
        setChanged();
        if (level != null && !level.isClientSide) {
            JkeMultiblockEngine engine = CapacitorMultiblockManager.get(level);
            Optional<JkeMultiblockEngine.FormedMultiblock> cluster = engine.getCluster(nodeState.getCoord());
            if (cluster.isPresent()) {
                for (BlockCoord m : cluster.get().members()) {
                    if (level.getBlockEntity(FaceConversion.toBlockPos(m)) instanceof CapacitorBlockEntity memberBe) {
                        memberBe.redstoneMode = safe;
                        memberBe.setChanged();
                        memberBe.syncToClient();
                    }
                }
            } else {
                syncToClient();
            }
        }
    }

    @Override
    public boolean hasRedstoneSignal() {
        if (level == null) return false;
        if (!level.isClientSide) {
            JkeMultiblockEngine engine = CapacitorMultiblockManager.get(level);
            Optional<JkeMultiblockEngine.FormedMultiblock> cluster = engine.getCluster(nodeState.getCoord());
            if (cluster.isPresent()) {
                for (BlockCoord m : cluster.get().members()) {
                    if (level.hasNeighborSignal(FaceConversion.toBlockPos(m))) {
                        return true;
                    }
                }
                return false;
            }
        }
        return level.hasNeighborSignal(worldPosition);
    }

    public ItemStack createDropStack() {
        ItemStack stack = new ItemStack(getBlockState().getBlock().asItem());
        long stored = nodeState.getStoredFe();
        if (stored > 0L) {
            stack.set(JkeRegistries.STORED_FE.get(), stored);
        }
        Map<String, Integer> ups = nodeState.getInstalledUpgrades();
        if (!ups.isEmpty()) {
            stack.set(JkeRegistries.STORED_UPGRADES.get(), Map.copyOf(ups));
        }
        return stack;
    }
    public ICapacitorTier getTier() { return nodeState.getTier(); }

    @Override
    public boolean supportsPortType(PortType type) {
        return type == PortType.ENERGY;
    }

    @Override
    public PortMode getPortMode(PortType type, JkeFace face) {
        if (type != PortType.ENERGY) return PortMode.DISABLED;
        return nodeState.getConfiguredMode(face);
    }

    @Override
    public void setPortMode(PortType type, JkeFace face, PortMode mode) {
        if (type != PortType.ENERGY) return;
        nodeState.setConfiguredMode(face, mode);
        setChanged();
        invalidateAndUpdate();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            registerInEngine();
        }
    }

    public void registerInEngine() {
        if (level == null || level.isClientSide) return;
        JkeMultiblockEngine engine = CapacitorMultiblockManager.get(level);
        engine.addNode(nodeState);
        invalidateAndUpdate();
        syncNeighbors(engine);
    }

    public void unregisterFromEngine() {
        if (level == null || level.isClientSide) return;
        JkeMultiblockEngine engine = CapacitorMultiblockManager.get(level);
        engine.removeNode(nodeState.getCoord());
        for (JkeFace face : JkeFace.values()) {
            BlockPos np = worldPosition.offset(face.dx(), face.dy(), face.dz());
            if (level.getBlockEntity(np) instanceof CapacitorBlockEntity be) {
                be.invalidateAndUpdate();
            }
        }
    }

    private void syncNeighbors(JkeMultiblockEngine engine) {
        Optional<JkeMultiblockEngine.FormedMultiblock> cluster = engine.getCluster(nodeState.getCoord());
        if (cluster.isPresent()) {
            for (BlockCoord c : cluster.get().members()) {
                if (level != null && level.getBlockEntity(FaceConversion.toBlockPos(c)) instanceof CapacitorBlockEntity be) {
                    be.invalidateAndUpdate();
                }
            }
        }
    }

    private void invalidateAndUpdate() {
        if (level != null && !level.isClientSide) {
            level.invalidateCapabilities(worldPosition);
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            syncToClient();
        }
    }

    public PortMode cyclePortMode(JkeFace face) {
        PortMode next = nodeState.cycleConfiguredMode(face);
        setChanged();
        invalidateAndUpdate();
        return next;
    }

    public PortMode getEffectivePortMode(JkeFace face) {
        if (level != null && !level.isClientSide) {
            return CapacitorMultiblockManager.get(level).getEffectivePortMode(nodeState.getCoord(), face);
        }
        return clientEffectiveModes.getOrDefault(face, PortMode.DISABLED);
    }

    public void setProgressBarFace(JkeFace face, boolean enabled) {
        if (level != null && !level.isClientSide) {
            JkeMultiblockEngine engine = CapacitorMultiblockManager.get(level);
            engine.getActiveProgressBarConfig(nodeState.getCoord()).setEnabled(face, enabled);
            setChanged();
            syncToClient();
            syncNeighbors(engine);
        }
    }

    public long getLastInputFePerTick() { return lastInputFePerTick; }
    public long getLastOutputFePerTick() { return lastOutputFePerTick; }

    private void tickEnergyItemSlots() {
        if (level == null || level.isClientSide) return;
        CapacitorBlockEntity holder = getBudgetHolder();
        JkeMultiblockEngine engine = CapacitorMultiblockManager.get(level);

        // Discharge slot: drain FE from item -> Capacitor (atomic simulate-first; ZERO energy loss)
        ItemStack disStack = energyItemSlots.getItem(ENERGY_SLOT_DISCHARGE);
        if (!disStack.isEmpty()) {
            IEnergyStorage itemEnergy = disStack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (itemEnergy != null && itemEnergy.canExtract()) {
                long remaining = holder.nodeState.getRemainingInputBudget(getClusterEffectiveMaxInputFe());
                int req = (int) Math.min(Integer.MAX_VALUE, remaining);
                if (req > 0) {
                    int canExtract = itemEnergy.extractEnergy(req, true);
                    if (canExtract > 0) {
                        long canAccept = engine.insertEnergyInternal(nodeState.getCoord(), canExtract, true);
                        if (canAccept > 0) {
                            int actualExtracted = itemEnergy.extractEnergy((int) canAccept, false);
                            if (actualExtracted > 0) {
                                long actualAccepted = engine.insertEnergyInternal(nodeState.getCoord(), actualExtracted, false);
                                holder.nodeState.consumeInputBudget(actualAccepted);
                                windowInputFe += actualAccepted;
                                energyItemSlots.setChanged();
                                setChanged();
                            }
                        }
                    }
                }
            }
        }

        // Charge slot: push FE from Capacitor -> item (atomic simulate-first; ZERO energy loss)
        ItemStack chgStack = energyItemSlots.getItem(ENERGY_SLOT_CHARGE);
        if (!chgStack.isEmpty()) {
            boolean debugNow = (level.getGameTime() % 20 == 0);
            IEnergyStorage itemEnergy = chgStack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (itemEnergy == null) {
                if (debugNow) {
                }
            } else {
                long remaining = holder.nodeState.getRemainingOutputBudget(getClusterEffectiveMaxOutputFe());
                int req = (int) Math.min(Integer.MAX_VALUE, remaining);
                boolean canRcv = itemEnergy.canReceive();
                int canReceive = (canRcv && req > 0) ? itemEnergy.receiveEnergy(req, true) : 0;
                long canExtract = (canReceive > 0) ? engine.extractEnergyInternal(nodeState.getCoord(), canReceive, true) : 0L;
                int actualReceived = (canExtract > 0) ? itemEnergy.receiveEnergy((int) canExtract, false) : 0;
                if (actualReceived > 0) {
                    long actualExtracted = engine.extractEnergyInternal(nodeState.getCoord(), actualReceived, false);
                    holder.nodeState.consumeOutputBudget(actualExtracted);
                    windowOutputFe += actualExtracted;
                    energyItemSlots.setChanged();
                    setChanged();
                } else if (debugNow) {
                }
            }
        }
    }

    private CapacitorBlockEntity getBudgetHolder() {
        if (level == null || level.isClientSide) return this;
        Optional<JkeMultiblockEngine.FormedMultiblock> cluster = CapacitorMultiblockManager.get(level).getCluster(nodeState.getCoord());
        if (cluster.isPresent()) {
            BlockPos ctrlPos = FaceConversion.toBlockPos(cluster.get().controller());
            if (level.getBlockEntity(ctrlPos) instanceof CapacitorBlockEntity ctrlBe) {
                return ctrlBe;
            }
        }
        return this;
    }

    /**
     * Effective Max Input FE/t shared across the whole multiblock cluster.
     * Sums IO upgrade bonuses from every member block onto the controller's base rate
     * so inserting IO Upgrades into ANY block in the multiblock immediately speeds up
     * both external cables/cubes and the internal Discharge slot.
     */
    public long getClusterEffectiveMaxInputFe() {
        CapacitorBlockEntity holder = getBudgetHolder();
        if (level == null || level.isClientSide) return holder.nodeState.getEffectiveMaxInputFe();
        Optional<JkeMultiblockEngine.FormedMultiblock> cluster = CapacitorMultiblockManager.get(level).getCluster(nodeState.getCoord());
        if (cluster.isEmpty()) return nodeState.getEffectiveMaxInputFe();

        long base = holder.getTier().getBaseMaxInputFe();
        long bonus = 0L;
        for (BlockCoord m : cluster.get().members()) {
            if (level.getBlockEntity(FaceConversion.toBlockPos(m)) instanceof CapacitorBlockEntity memberBe) {
                bonus += Math.max(0L, memberBe.nodeState.getEffectiveMaxInputFe() - memberBe.getTier().getBaseMaxInputFe());
            }
        }
        return Math.max(base, base + bonus);
    }

    /**
     * Effective Max Output FE/t shared across the whole multiblock cluster.
     * Sums IO upgrade bonuses from every member block onto the controller's base rate
     * so inserting IO Upgrades into ANY block in the multiblock immediately speeds up
     * both external cables/cubes and the internal Charge slot.
     */
    public long getClusterEffectiveMaxOutputFe() {
        CapacitorBlockEntity holder = getBudgetHolder();
        if (level == null || level.isClientSide) return holder.nodeState.getEffectiveMaxOutputFe();
        Optional<JkeMultiblockEngine.FormedMultiblock> cluster = CapacitorMultiblockManager.get(level).getCluster(nodeState.getCoord());
        if (cluster.isEmpty()) return nodeState.getEffectiveMaxOutputFe();

        long base = holder.getTier().getBaseMaxOutputFe();
        long bonus = 0L;
        for (BlockCoord m : cluster.get().members()) {
            if (level.getBlockEntity(FaceConversion.toBlockPos(m)) instanceof CapacitorBlockEntity memberBe) {
                bonus += Math.max(0L, memberBe.nodeState.getEffectiveMaxOutputFe() - memberBe.getTier().getBaseMaxOutputFe());
            }
        }
        return Math.max(base, base + bonus);
    }

    public void serverTick() {
        if (level == null || level.isClientSide) return;
        // Reset hard-cap per-tick IO budgets every server tick
        nodeState.resetTickIoBudgets();

        if (isEnabled() && isRedstoneAllowed() && getBudgetHolder() == this) {
            tickEnergyItemSlots();
        }

        if (level.getGameTime() % SYNC_INTERVAL_TICKS == 0) {
            lastInputFePerTick = windowInputFe / SYNC_INTERVAL_TICKS;
            lastOutputFePerTick = windowOutputFe / SYNC_INTERVAL_TICKS;
            windowInputFe = 0L;
            windowOutputFe = 0L;
            syncToClient();
        }
    }

    @Nullable
    public IEnergyStorage getEnergyStorageForFace(@Nullable Direction side) {
        if (side == null) return null;
        JkeFace face = FaceConversion.toJkeFace(side);
        if (getEffectivePortMode(face) == PortMode.DISABLED) {
            return null;
        }
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                if (level == null || level.isClientSide || toReceive <= 0 || !isEnabled() || !isRedstoneAllowed()) return 0;
                CapacitorBlockEntity holder = getBudgetHolder();
                long remaining = holder.nodeState.getRemainingInputBudget(getClusterEffectiveMaxInputFe());
                int capped = (int) Math.min(toReceive, Math.min(Integer.MAX_VALUE, remaining));
                if (capped <= 0) return 0;

                long accepted = CapacitorMultiblockManager.get(level)
                        .insertEnergy(nodeState.getCoord(), face, capped, simulate);
                if (!simulate && accepted > 0) {
                    holder.nodeState.consumeInputBudget(accepted);
                    windowInputFe += accepted;
                    setChanged();
                }
                return (int) Math.min(Integer.MAX_VALUE, accepted);
            }

            @Override
            public int extractEnergy(int toExtract, boolean simulate) {
                if (level == null || level.isClientSide || toExtract <= 0 || !isEnabled() || !isRedstoneAllowed()) return 0;
                CapacitorBlockEntity holder = getBudgetHolder();
                long remaining = holder.nodeState.getRemainingOutputBudget(getClusterEffectiveMaxOutputFe());
                int capped = (int) Math.min(toExtract, Math.min(Integer.MAX_VALUE, remaining));
                if (capped <= 0) return 0;

                long extracted = CapacitorMultiblockManager.get(level)
                        .extractEnergy(nodeState.getCoord(), face, capped, simulate);
                if (!simulate && extracted > 0) {
                    holder.nodeState.consumeOutputBudget(extracted);
                    windowOutputFe += extracted;
                    setChanged();
                }
                return (int) Math.min(Integer.MAX_VALUE, extracted);
            }

            @Override
            public int getEnergyStored() {
                if (level == null || level.isClientSide) return (int) Math.min(Integer.MAX_VALUE, clientStoredFe);
                return (int) Math.min(Integer.MAX_VALUE, CapacitorMultiblockManager.get(level).getTotalStoredFe(nodeState.getCoord()));
            }

            @Override
            public int getMaxEnergyStored() {
                if (level == null || level.isClientSide) return (int) Math.min(Integer.MAX_VALUE, clientCapacityFe);
                return (int) Math.min(Integer.MAX_VALUE, CapacitorMultiblockManager.get(level).getTotalCapacityFe(nodeState.getCoord()));
            }

            @Override
            public boolean canExtract() { return getEffectivePortMode(face) == PortMode.OUTPUT; }

            @Override
            public boolean canReceive() { return getEffectivePortMode(face) == PortMode.INPUT; }
        };
    }

    public boolean isClientFormed() { return clientFormed; }
    public boolean isClientIsController() { return clientIsController; }
    public int getClientBoundsWidth() { return clientBoundsWidth; }
    public int getClientBoundsDepth() { return clientBoundsDepth; }
    public int getClientBoundsHeight() { return clientBoundsHeight; }
    public int getClientMemberCount() { return clientMemberCount; }
    public long getClientStoredFe() { return clientStoredFe; }
    public long getClientCapacityFe() { return clientCapacityFe; }
    public long getClientInputRate() { return clientInputRate; }
    public long getClientOutputRate() { return clientOutputRate; }
    public long getClientMaxInputRate() { return clientMaxInputFe; }
    public long getClientMaxOutputRate() { return clientMaxOutputFe; }
    public int getClientTotalUpgrades() { return clientTotalUpgrades; }
    public int getClientMaxUpgradesPerCard() { return clientMaxUpgradesPerCard > 0 ? clientMaxUpgradesPerCard : getTier().getMaxUpgradeCount(com.julihyro.jke.core.upgrade.CoreUpgradeCards.IO_ID); }
    public Map<String, Integer> getClientClusterUpgrades() { return java.util.Collections.unmodifiableMap(clientClusterUpgrades); }

    public int getClientMaxUpgradeCount(String cardId) {
        if (clientFormed && clientMaxUpgradesMap.containsKey(cardId)) {
            return clientMaxUpgradesMap.get(cardId);
        }
        return nodeState.getMaxUpgradeCount(cardId);
    }
    public ProgressBarConfig getClientProgressConfig() { return clientProgressConfig; }

    public void syncToClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("StoredFe", nodeState.getStoredFe());
        tag.putBoolean("Enabled", nodeState.isEnabled());
        if (ownerUuid != null) tag.putUUID("OwnerUuid", ownerUuid);
        tag.putString("OwnerName", ownerName == null ? "" : ownerName);
        tag.putInt("SecurityMode", securityMode.getId());
        ListTag trustedList = new ListTag();
        for (UUID u : trustedUuids) trustedList.add(StringTag.valueOf(u.toString()));
        tag.put("TrustedUuids", trustedList);
        CompoundTag tMap = new CompoundTag();
        for (var e : trustedNames.entrySet()) tMap.putString(e.getKey().toString(), e.getValue());
        tag.put("TrustedMap", tMap);
        tag.putInt("RedstoneMode", redstoneMode.getId());
        int[] modes = new int[JkeFace.values().length];
        for (JkeFace face : JkeFace.values()) {
            modes[face.ordinal()] = nodeState.getConfiguredMode(face).getId();
        }
        tag.putIntArray("FaceModes", modes);

        ProgressBarConfig single = nodeState.getSingleProgressConfig();
        tag.putBoolean("BarN", single.isEnabled(JkeFace.NORTH));
        tag.putBoolean("BarS", single.isEnabled(JkeFace.SOUTH));
        tag.putBoolean("BarE", single.isEnabled(JkeFace.EAST));
        tag.putBoolean("BarW", single.isEnabled(JkeFace.WEST));

        CompoundTag upgradesTag = new CompoundTag();
        for (Map.Entry<String, Integer> e : nodeState.getInstalledUpgrades().entrySet()) {
            upgradesTag.putInt(e.getKey(), e.getValue());
        }
        tag.put("Upgrades", upgradesTag);
        net.minecraft.core.NonNullList<ItemStack> eList = net.minecraft.core.NonNullList.withSize(2, ItemStack.EMPTY);
        eList.set(0, energyItemSlots.getItem(0));
        eList.set(1, energyItemSlots.getItem(1));
        CompoundTag energyItemsTag = new CompoundTag();
        ContainerHelper.saveAllItems(energyItemsTag, eList, registries);
        tag.put("EnergyItems", energyItemsTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Upgrades")) {
            CompoundTag upgradesTag = tag.getCompound("Upgrades");
            nodeState.getMutableInstalledUpgrades().clear();
            for (String key : upgradesTag.getAllKeys()) {
                nodeState.getMutableInstalledUpgrades().put(key, upgradesTag.getInt(key));
            }
            nodeState.recomputeStats();
        }
        nodeState.setStoredFe(tag.getLong("StoredFe"));
        // Only restore EnergyItems on server/disk load; live GUI slot sync is handled by AbstractContainerMenu!
        if (!tag.contains("SyncFormed") && tag.contains("EnergyItems")) {
            net.minecraft.core.NonNullList<ItemStack> eList = net.minecraft.core.NonNullList.withSize(2, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag.getCompound("EnergyItems"), eList, registries);
            energyItemSlots.setItem(0, eList.get(0));
            energyItemSlots.setItem(1, eList.get(1));
        }
        if (tag.contains("Enabled")) nodeState.setEnabled(tag.getBoolean("Enabled"));
        if (tag.hasUUID("OwnerUuid")) this.ownerUuid = tag.getUUID("OwnerUuid");
        if (tag.contains("OwnerName")) this.ownerName = tag.getString("OwnerName");
        if (tag.contains("SecurityMode")) this.securityMode = SecurityMode.byId(tag.getInt("SecurityMode"));
        if (tag.contains("TrustedUuids", Tag.TAG_LIST)) {
            trustedUuids.clear();
            ListTag tl = tag.getList("TrustedUuids", Tag.TAG_STRING);
            for (int i = 0; i < tl.size(); i++) {
                try { trustedUuids.add(UUID.fromString(tl.getString(i))); } catch (IllegalArgumentException ignored) {}
            }
        }
        if (tag.contains("TrustedMap", Tag.TAG_COMPOUND)) {
            trustedNames.clear();
            CompoundTag tMap = tag.getCompound("TrustedMap");
            for (String k : tMap.getAllKeys()) {
                try {
                    UUID u = UUID.fromString(k);
                    trustedUuids.add(u);
                    trustedNames.put(u, tMap.getString(k));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        if (tag.contains("RedstoneMode")) this.redstoneMode = RedstoneMode.byId(tag.getInt("RedstoneMode"));
        if (tag.contains("FaceModes")) {
            int[] modes = tag.getIntArray("FaceModes");
            for (JkeFace face : JkeFace.values()) {
                if (face.ordinal() < modes.length) {
                    nodeState.setConfiguredMode(face, PortMode.byId(modes[face.ordinal()]));
                }
            }
        }
        if (tag.contains("BarN")) {
            nodeState.getSingleProgressConfig().setEnabled(JkeFace.NORTH, tag.getBoolean("BarN"));
            nodeState.getSingleProgressConfig().setEnabled(JkeFace.SOUTH, tag.getBoolean("BarS"));
            nodeState.getSingleProgressConfig().setEnabled(JkeFace.EAST, tag.getBoolean("BarE"));
            nodeState.getSingleProgressConfig().setEnabled(JkeFace.WEST, tag.getBoolean("BarW"));
        }

        if (tag.contains("SyncFormed")) {
            this.clientFormed = tag.getBoolean("SyncFormed");
            this.clientIsController = tag.getBoolean("SyncController");
            this.clientBoundsWidth = tag.getInt("SyncW");
            this.clientBoundsDepth = tag.getInt("SyncD");
            this.clientBoundsHeight = tag.getInt("SyncH");
            this.clientMemberCount = tag.getInt("SyncMembers");
            this.clientStoredFe = tag.getLong("SyncStored");
            this.clientCapacityFe = tag.getLong("SyncCap");
            this.clientInputRate = tag.getLong("SyncIn");
            this.clientOutputRate = tag.getLong("SyncOut");
            if (tag.contains("SyncEnabled")) this.clientEnabled = tag.getBoolean("SyncEnabled");
            if (tag.contains("SyncTotalUpgrades")) this.clientTotalUpgrades = tag.getInt("SyncTotalUpgrades");
            if (tag.contains("SyncMaxUpPerCard")) this.clientMaxUpgradesPerCard = tag.getInt("SyncMaxUpPerCard");
            if (tag.contains("SyncClusterUpgrades")) {
                clientClusterUpgrades.clear();
                CompoundTag cuTag = tag.getCompound("SyncClusterUpgrades");
                for (String key : cuTag.getAllKeys()) {
                    clientClusterUpgrades.put(key, cuTag.getInt(key));
                }
            }
            if (tag.contains("SyncMaxUpMap")) {
                clientMaxUpgradesMap.clear();
                CompoundTag muTag = tag.getCompound("SyncMaxUpMap");
                for (String key : muTag.getAllKeys()) {
                    clientMaxUpgradesMap.put(key, muTag.getInt(key));
                }
            }
            if (tag.contains("SyncMaxIn")) {
                this.clientMaxInputFe = tag.getLong("SyncMaxIn");
                this.clientMaxOutputFe = tag.getLong("SyncMaxOut");
            }
            this.clientProgressConfig.setEnabled(JkeFace.NORTH, tag.getBoolean("SyncBarN"));
            this.clientProgressConfig.setEnabled(JkeFace.SOUTH, tag.getBoolean("SyncBarS"));
            this.clientProgressConfig.setEnabled(JkeFace.EAST, tag.getBoolean("SyncBarE"));
            this.clientProgressConfig.setEnabled(JkeFace.WEST, tag.getBoolean("SyncBarW"));
            if (tag.contains("SyncEffModes")) {
                int[] effModes = tag.getIntArray("SyncEffModes");
                for (JkeFace face : JkeFace.values()) {
                    if (face.ordinal() < effModes.length) {
                        clientEffectiveModes.put(face, PortMode.byId(effModes[face.ordinal()]));
                    }
                }
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        if (level != null && !level.isClientSide) {
            JkeMultiblockEngine engine = CapacitorMultiblockManager.get(level);
            Optional<JkeMultiblockEngine.FormedMultiblock> clusterOpt = engine.getCluster(nodeState.getCoord());
            boolean formed = clusterOpt.isPresent();
            long totalInRate = lastInputFePerTick;
            long totalOutRate = lastOutputFePerTick;
            CapacitorBlockEntity holder = getBudgetHolder();

            tag.putBoolean("SyncFormed", formed);
            if (formed) {
                JkeMultiblockEngine.FormedMultiblock c = clusterOpt.get();
                tag.putBoolean("SyncController", c.controller().equals(nodeState.getCoord()));
                tag.putInt("SyncW", c.bounds().width());
                tag.putInt("SyncD", c.bounds().depth());
                tag.putInt("SyncH", c.bounds().height());
                tag.putInt("SyncMembers", c.members().size());
                tag.putBoolean("SyncBarN", c.sharedProgressConfig().isEnabled(JkeFace.NORTH));
                tag.putBoolean("SyncBarS", c.sharedProgressConfig().isEnabled(JkeFace.SOUTH));
                tag.putBoolean("SyncBarE", c.sharedProgressConfig().isEnabled(JkeFace.EAST));
                tag.putBoolean("SyncBarW", c.sharedProgressConfig().isEnabled(JkeFace.WEST));

                totalInRate = 0L;
                totalOutRate = 0L;
                for (BlockCoord m : c.members()) {
                    if (level.getBlockEntity(FaceConversion.toBlockPos(m)) instanceof CapacitorBlockEntity memberBe) {
                        totalInRate += memberBe.getLastInputFePerTick();
                        totalOutRate += memberBe.getLastOutputFePerTick();
                    }
                }
            } else {
                tag.putBoolean("SyncController", true);
                tag.putInt("SyncW", 1);
                tag.putInt("SyncD", 1);
                tag.putInt("SyncH", 1);
                tag.putInt("SyncMembers", 1);
                ProgressBarConfig s = nodeState.getSingleProgressConfig();
                tag.putBoolean("SyncBarN", s.isEnabled(JkeFace.NORTH));
                tag.putBoolean("SyncBarS", s.isEnabled(JkeFace.SOUTH));
                tag.putBoolean("SyncBarE", s.isEnabled(JkeFace.EAST));
                tag.putBoolean("SyncBarW", s.isEnabled(JkeFace.WEST));
            }
            int[] effModes = new int[JkeFace.values().length];
            for (JkeFace face : JkeFace.values()) {
                effModes[face.ordinal()] = engine.getEffectivePortMode(nodeState.getCoord(), face).getId();
            }
            tag.putIntArray("SyncEffModes", effModes);
            tag.putLong("SyncStored", engine.getTotalStoredFe(nodeState.getCoord()));
            tag.putLong("SyncCap", engine.getTotalCapacityFe(nodeState.getCoord()));
            tag.putLong("SyncIn", totalInRate);
            tag.putLong("SyncOut", totalOutRate);
            tag.putLong("SyncMaxIn", getClusterEffectiveMaxInputFe());
            tag.putLong("SyncMaxOut", getClusterEffectiveMaxOutputFe());
            if (formed && holder == this) {
                mergeMemberUpgradesInto(holder, clusterOpt.get());
            }
            int totalUps = 0;
            CompoundTag clusterUpTag = new CompoundTag();
            Map<String, Integer> activeUps = formed ? holder.nodeState.getInstalledUpgrades() : nodeState.getInstalledUpgrades();
            for (Map.Entry<String, Integer> e : activeUps.entrySet()) {
                clusterUpTag.putInt(e.getKey(), e.getValue());
                totalUps += e.getValue();
            }
            tag.put("SyncClusterUpgrades", clusterUpTag);
            tag.putInt("SyncTotalUpgrades", totalUps);
            CompoundTag maxUpMapTag = new CompoundTag();
            for (String cardId : nodeState.getSupportedUpgradeIds()) {
                int maxForCard = 0;
                if (formed) {
                    for (BlockCoord m : clusterOpt.get().members()) {
                        if (level.getBlockEntity(FaceConversion.toBlockPos(m)) instanceof CapacitorBlockEntity memberBe) {
                            maxForCard += memberBe.nodeState.getMaxUpgradeCount(cardId);
                        }
                    }
                } else {
                    maxForCard = nodeState.getMaxUpgradeCount(cardId);
                }
                maxUpMapTag.putInt(cardId, maxForCard);
            }
            tag.put("SyncMaxUpMap", maxUpMapTag);
            tag.putInt("SyncMaxUpPerCard", maxUpMapTag.getInt(com.julihyro.jke.core.upgrade.CoreUpgradeCards.IO_ID));
            tag.putBoolean("SyncEnabled", holder.nodeState.isEnabled());
        }
        return tag;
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
    public Component getDisplayName() { return Component.literal(getTier().getDisplayName()); }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new CapacitorMenu(containerId, playerInventory, this);
    }

    @Override
    public boolean canWrenchRotate() {
        return !nodeState.isFormed();
    }

    @Override
    public String getRotateDeniedReason() {
        return "Cannot rotate a capacitor inside a formed multiblock.";
    }
}
