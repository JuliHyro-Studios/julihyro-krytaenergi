package com.julihyro.jke.api.upgrade;

import java.util.Map;
import java.util.Set;

/**
 * Implemented by any Capacitor, Machine, or Addon BlockEntity that attaches the shared JKE Upgrade Overlay.
 */
public interface IUpgradeable {
    Set<String> getSupportedUpgradeIds();

    int getMaxUpgradeCount(String cardId);

    Map<String, Integer> getInstalledUpgrades();

    /**
     * Called by the Upgrade System whenever a card is inserted or exported server-side.
     * Implementors should re-read their installed upgrades and recompute derived stats.
     */
    void onUpgradeChanged(String cardId, int newCount);

    /**
     * Optional safety check before exporting a card (for example, preventing removal of a Capacity Upgrade
     * if stored energy exceeds the reduced maximum capacity).
     */
    default boolean canExportUpgrade(String cardId, int amount) {
        return getInstalledUpgrades().getOrDefault(cardId, 0) >= amount;
    }

    default String getExportBlockedReason(String cardId, int amount) {
        return "";
    }
}
