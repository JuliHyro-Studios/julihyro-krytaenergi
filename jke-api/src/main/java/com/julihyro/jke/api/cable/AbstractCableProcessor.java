package com.julihyro.jke.api.cable;

import com.julihyro.jke.api.energy.JkeFace;

import java.util.Objects;

/**
 * Pure, unit-agnostic runtime processor for a single cable segment.
 *
 * <p>Guarantees two core invariants:</p>
 * <ol>
 *   <li>{@code savedModes[face]} persists for the lifetime of the cable segment regardless of
 *       whether the neighbor is air or rejects the channel's data type.</li>
 *   <li>Visual arm visibility and actual transfer depend on both {@code neighborAccepts[face]}
 *       and {@code savedModes[face] != DISABLED}.</li>
 * </ol>
 */
public class AbstractCableProcessor {
    private static final int FACE_COUNT = 6;

    private final ICableSpec spec;
    private final CableSideMode[] savedModes = new CableSideMode[FACE_COUNT];
    private final boolean[] neighborAccepts = new boolean[FACE_COUNT];
    private long stored;

    public AbstractCableProcessor(ICableSpec spec) {
        this.spec = Objects.requireNonNull(spec, "spec");
        for (int i = 0; i < FACE_COUNT; i++) {
            savedModes[i] = CableSideMode.NORMAL;
            neighborAccepts[i] = false;
        }
    }

    public ICableSpec getSpec() {
        return spec;
    }

    public long getBufferCapacity() {
        return spec.getBufferCapacity();
    }

    public long getTransferRatePerTick() {
        return spec.getTransferRatePerTick();
    }

    public long getStored() {
        return stored;
    }

    public void setStored(long amount) {
        long cap = getBufferCapacity();
        if (amount < 0L) {
            this.stored = 0L;
        } else {
            this.stored = Math.min(amount, cap);
        }
    }

    /**
     * Normalized buffer ratio in {@code [0.0, 1.0]} for rendering translucent inner flow cores.
     */
    public double getFillRatio() {
        long cap = getBufferCapacity();
        if (cap <= 0L) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, (double) stored / (double) cap));
    }

    /**
     * Quantized fill bucket in {@code [0, 15]} for low-bandwidth client sync.
     */
    public int getQuantizedFill() {
        return quantizeFill(getFillRatio());
    }

    public static int quantizeFill(double fillRatio) {
        if (fillRatio <= 0.0001) {
            return 0;
        }
        int level = (int) Math.ceil(fillRatio * 15.0);
        return Math.max(1, Math.min(15, level));
    }

    public CableSideMode getSavedMode(JkeFace face) {
        return savedModes[face.ordinal()];
    }

    public void setSavedMode(JkeFace face, CableSideMode mode) {
        savedModes[face.ordinal()] = mode == null ? CableSideMode.NORMAL : mode;
    }

    public CableSideMode cycleSideMode(JkeFace face) {
        CableSideMode next = savedModes[face.ordinal()].next();
        savedModes[face.ordinal()] = next;
        return next;
    }

    public boolean doesNeighborAccept(JkeFace face) {
        return neighborAccepts[face.ordinal()];
    }

    /**
     * Updates whether the adjacent block currently accepts this cable's channel.
     * Never modifies or clears {@link #savedModes}.
     *
     * @return {@code true} if the effective visibility changed
     */
    public boolean setNeighborAccepts(JkeFace face, boolean accepts) {
        int idx = face.ordinal();
        boolean prevVisible = isArmVisible(face);
        neighborAccepts[idx] = accepts;
        return prevVisible != isArmVisible(face);
    }

    /**
     * Effective connection/arm visibility on {@code face}.
     */
    public boolean isArmVisible(JkeFace face) {
        int idx = face.ordinal();
        return neighborAccepts[idx] && savedModes[idx].allowsConnection();
    }

    /**
     * Effective transfer rate across a boundary between two connected cable processors.
     * Models cross-tier bottlenecking by taking the lower rate of the two endpoints.
     */
    public static long effectiveEdgeRate(AbstractCableProcessor a, AbstractCableProcessor b) {
        return Math.min(a.getTransferRatePerTick(), b.getTransferRatePerTick());
    }

    public int[] serializeModes() {
        int[] out = new int[FACE_COUNT];
        for (int i = 0; i < FACE_COUNT; i++) {
            out[i] = savedModes[i].getId();
        }
        return out;
    }

    public void deserializeModes(int[] ids) {
        if (ids == null) {
            return;
        }
        int limit = Math.min(FACE_COUNT, ids.length);
        for (int i = 0; i < limit; i++) {
            savedModes[i] = CableSideMode.byId(ids[i]);
        }
    }
}
