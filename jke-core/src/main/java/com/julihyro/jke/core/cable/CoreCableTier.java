package com.julihyro.jke.core.cable;

import com.julihyro.jke.api.cable.ICableTier;

/**
 * Standard 4-tier progression for JKE cables.
 * Values are unit-agnostic (e.g. FE/t for energy cables).
 */
public enum CoreCableTier implements ICableTier {
    BASIC("basic", 1, "Basic", 4_000L, 8_000L, 0xFF4FA8FF),
    ADVANCED("advanced", 2, "Advanced", 32_000L, 64_000L, 0xFFFF9A3C),
    ELITE("elite", 3, "Elite", 256_000L, 512_000L, 0xFF3BE8A8),
    ULTIMATE("ultimate", 4, "Ultimate", 2_048_000L, 4_194_304L, 0xFFC76BFF);

    private final String id;
    private final int tierIndex;
    private final String displayName;
    private final long transferRatePerTick;
    private final long bufferCapacity;
    private final int accentColorArgb;

    CoreCableTier(String id, int tierIndex, String displayName,
                  long transferRatePerTick, long bufferCapacity, int accentColorArgb) {
        this.id = id;
        this.tierIndex = tierIndex;
        this.displayName = displayName;
        this.transferRatePerTick = transferRatePerTick;
        this.bufferCapacity = bufferCapacity;
        this.accentColorArgb = accentColorArgb;
    }

    @Override public String getId() { return id; }
    @Override public int getTierIndex() { return tierIndex; }
    @Override public String getDisplayName() { return displayName; }
    @Override public long getTransferRatePerTick() { return transferRatePerTick; }
    @Override public long getBufferCapacity() { return bufferCapacity; }
    @Override public int getAccentColorArgb() { return accentColorArgb; }
}
