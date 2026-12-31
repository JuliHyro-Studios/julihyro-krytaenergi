package com.julihyro.jke.api.capacitor;

/**
 * Public read-only contract for a Capacitor tier.
 * Stats are defined strictly in code/registry (never stored in item NBT/components).
 * Addons may override {@link #getBaseMaxInputFe()} and {@link #getBaseMaxOutputFe()} for asymmetric IO caps.
 */
public interface ICapacitorTier {
    String getId();
    String getDisplayName();
    long getBaseCapacityFe();
    long getBaseMaxTransferFe();

    default long getBaseMaxInputFe() {
        return getBaseMaxTransferFe();
    }

    default long getBaseMaxOutputFe() {
        return getBaseMaxTransferFe();
    }

    int getMaxUpgradeCount(String cardId);
    int getAccentColorArgb();
    int getOrder();
}
