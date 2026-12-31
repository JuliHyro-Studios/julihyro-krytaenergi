package com.julihyro.jke.neoforge.block;

import com.julihyro.jke.api.cable.AbstractCableProcessor;
import com.julihyro.jke.api.cable.CableSideMode;
import com.julihyro.jke.api.cable.CableSpecBuilder;
import com.julihyro.jke.api.cable.ICableSpec;
import com.julihyro.jke.api.cable.ICableTier;
import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.core.cable.CoreCableTier;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import com.julihyro.jke.neoforge.util.FaceConversion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/**
 * BlockEntity backing any tier of JKE Universal Energy Cable.
 * Delegates all side-mode persistence and quantized fill calculations to {@link AbstractCableProcessor}.
 */
public final class EnergyCableBlockEntity extends BlockEntity {
    private static final String TAG_MODES = "SavedModes";
    private static final String TAG_STORED = "StoredFe";
    private static final String TAG_FILL = "FillLevel";

    private final ICableTier tier;
    private final AbstractCableProcessor processor;
    private final IEnergyStorage[] faceHandlers = new IEnergyStorage[6];

    @Nullable
    private EnergyCableNetwork network;
    private int syncedFillLevel;
    private boolean networkDirty = true;

    public EnergyCableBlockEntity(BlockPos pos, BlockState state) {
        super(JkeRegistries.ENERGY_CABLE_BE.get(), pos, state);
        this.tier = (state.getBlock() instanceof EnergyCableBlock cb) ? cb.getTier() : CoreCableTier.BASIC;
        ICableSpec spec = CableSpecBuilder.create("jke:" + tier.getId() + "_energy_cable")
                .displayName(tier.getDisplayName() + " Energy Cable")
                .portType(PortType.ENERGY)
                .tier(tier)
                .build();
        this.processor = new AbstractCableProcessor(spec);
        for (int i = 0; i < 6; i++) {
            final JkeFace face = FaceConversion.toJkeFace(Direction.from3DDataValue(i));
            faceHandlers[i] = new FaceEnergyHandler(face);
        }
    }

    public ICableTier getTier() {
        return tier;
    }

    public AbstractCableProcessor getProcessor() {
        return processor;
    }

    public int getSyncedFillLevel() {
        return syncedFillLevel;
    }

    public float getSyncedFillRatio() {
        return syncedFillLevel / 15.0f;
    }

    void setSyncedFillLevel(int level) {
        int clamped = Math.max(0, Math.min(15, level));
        if (this.syncedFillLevel != clamped) {
            this.syncedFillLevel = clamped;
            if (this.level != null && !this.level.isClientSide) {
                this.level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    void attachNetwork(EnergyCableNetwork net) {
        this.network = net;
        this.networkDirty = false;
    }

    void detachNetwork(EnergyCableNetwork net) {
        if (this.network == net) {
            this.network = null;
            this.networkDirty = true;
        }
    }

    public void markNetworkDirty() {
        if (this.network != null) {
            this.network.invalidate();
        }
        this.networkDirty = true;
    }

    @Nullable
    public IEnergyStorage getEnergyStorageForFace(@Nullable Direction side) {
        if (side == null) {
            return faceHandlers[0];
        }
        CableSideMode mode = processor.getSavedMode(FaceConversion.toJkeFace(side));
        return mode == CableSideMode.DISABLED ? null : faceHandlers[side.get3DDataValue()];
    }

    public void refreshConnectionsAndState() {
        if (level == null || level.isClientSide) {
            return;
        }
        boolean[] visible = new boolean[6];
        boolean changed = false;
        for (Direction dir : Direction.values()) {
            JkeFace jkeDir = FaceConversion.toJkeFace(dir);
            boolean accepts = canConnectToNeighbor(dir);
            if (processor.setNeighborAccepts(jkeDir, accepts)) {
                changed = true;
            }
            visible[dir.ordinal()] = processor.isArmVisible(jkeDir);
        }
        BlockState current = getBlockState();
        if (current.getBlock() instanceof EnergyCableBlock) {
            BlockState updated = EnergyCableBlock.applyArms(current, visible);
            if (updated != current) {
                level.setBlock(worldPosition, updated, Block.UPDATE_ALL);
            } else if (changed) {
                level.sendBlockUpdated(worldPosition, current, current, Block.UPDATE_CLIENTS);
            }
        }
        markNetworkDirty();
    }

    public boolean canConnectToNeighbor(Direction dir) {
        if (level == null) {
            return false;
        }
        BlockPos neighborPos = worldPosition.relative(dir);
        if (level.getBlockEntity(neighborPos) instanceof EnergyCableBlockEntity otherCable) {
            JkeFace opp = FaceConversion.toJkeFace(dir.getOpposite());
            return otherCable.getProcessor().getSavedMode(opp).allowsConnection();
        }
        IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, neighborPos, dir.getOpposite());
        return storage != null;
    }

    public boolean[] getVisibleArmsArray() {
        boolean[] arr = new boolean[6];
        BlockState st = getBlockState();
        if (st.getBlock() instanceof EnergyCableBlock) {
            for (Direction d : Direction.values()) {
                arr[d.ordinal()] = EnergyCableBlock.hasArm(st, d);
            }
        } else {
            for (Direction d : Direction.values()) {
                arr[d.ordinal()] = processor.isArmVisible(FaceConversion.toJkeFace(d));
            }
        }
        return arr;
    }

    public CableSideMode cycleSideMode(Direction dir) {
        CableSideMode next = processor.cycleSideMode(FaceConversion.toJkeFace(dir));
        setChanged();
        refreshConnectionsAndState();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
        return next;
    }

    public void serverTick() {
        if (level == null || level.isClientSide) {
            return;
        }
        if (networkDirty || network == null) {
            EnergyCableNetwork.discover(level, worldPosition);
        }
        if (network != null && network.isLeader(this)) {
            network.serverTick(level);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putIntArray(TAG_MODES, processor.serializeModes());
        tag.putLong(TAG_STORED, processor.getStored());
        tag.putInt(TAG_FILL, syncedFillLevel);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_MODES)) {
            processor.deserializeModes(tag.getIntArray(TAG_MODES));
        }
        processor.setStored(tag.getLong(TAG_STORED));
        syncedFillLevel = tag.getInt(TAG_FILL);
        networkDirty = true;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        loadAdditional(tag, lookupProvider);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider lookupProvider) {
        CompoundTag tag = pkt.getTag();
        if (tag != null) {
            loadAdditional(tag, lookupProvider);
        }
    }

    @Override
    public void setRemoved() {
        markNetworkDirty();
        super.setRemoved();
    }

    private final class FaceEnergyHandler implements IEnergyStorage {
        private final JkeFace face;

        FaceEnergyHandler(JkeFace face) {
            this.face = face;
        }

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            CableSideMode mode = processor.getSavedMode(face);
            if (toReceive <= 0 || mode == CableSideMode.DISABLED || mode == CableSideMode.OUTPUT) {
                return 0;
            }
            long cap = processor.getBufferCapacity();
            long stored = processor.getStored();
            long space = Math.max(0L, cap - stored);
            int accepted = (int) Math.min(toReceive, Math.min(space, processor.getTransferRatePerTick()));
            if (!simulate && accepted > 0) {
                processor.setStored(stored + accepted);
                setChanged();
                if (level != null && !level.isClientSide) {
                    setSyncedFillLevel(network != null ? network.getQuantizedFill() : processor.getQuantizedFill());
                }
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            CableSideMode mode = processor.getSavedMode(face);
            if (toExtract <= 0 || mode == CableSideMode.DISABLED || mode == CableSideMode.INPUT) {
                return 0;
            }
            long stored = processor.getStored();
            int given = (int) Math.min(toExtract, Math.min(stored, processor.getTransferRatePerTick()));
            if (!simulate && given > 0) {
                processor.setStored(stored - given);
                setChanged();
                if (level != null && !level.isClientSide) {
                    setSyncedFillLevel(network != null ? network.getQuantizedFill() : processor.getQuantizedFill());
                }
            }
            return given;
        }

        @Override
        public int getEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, processor.getStored());
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, processor.getBufferCapacity());
        }

        @Override
        public boolean canExtract() {
            CableSideMode mode = processor.getSavedMode(face);
            return mode == CableSideMode.NORMAL || mode == CableSideMode.OUTPUT;
        }

        @Override
        public boolean canReceive() {
            CableSideMode mode = processor.getSavedMode(face);
            return mode == CableSideMode.NORMAL || mode == CableSideMode.INPUT;
        }
    }
}
