package com.julihyro.jke.api.cable;

/**
 * Tier descriptor for any cable or conduit family (unit-agnostic).
 *
 * <p>Transfer rate and buffer capacity are expressed in the unit defined by the
 * implementing cable channel (e.g. FE/t for energy, mB/t for fluid, items/t for item).</p>
 */
public interface ICableTier {
    String getId();

    int getTierIndex();

    String getDisplayName();

    long getTransferRatePerTick();

    long getBufferCapacity();

    int getAccentColorArgb();
}
