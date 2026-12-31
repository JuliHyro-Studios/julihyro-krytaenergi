package com.julihyro.jke.api.upgrade;

import java.util.Map;

/**
 * Public definition for an upgrade card.
 * Addons may register new cards or override existing card behavior for their own scope.
 */
public interface IUpgradeCard {
    String getId();
    String getDisplayName();
    String getDescription();
    int getAccentColorArgb();

    /**
     * Arbitrary numeric parameters exposed by this card (e.g., "capacityMultiplier", "ioMultiplier").
     */
    Map<String, Double> getVariables();

    /**
     * Default maximum number of this card allowed per single block/machine.
     * Tiers and multiblocks may scale or sum this value.
     */
    default int getDefaultMaxCount() {
        return 32;
    }

    default double getVariable(String key, double defaultValue) {
        return getVariables().getOrDefault(key, defaultValue);
    }

    /**
     * Computes an adjusted scalar value given the base value and count of installed cards of this type.
     */
    default double applyEffect(String statKey, double baseValue, int installedCount) {
        return baseValue;
    }

    /** Additive buffer capacity ratio per card for generators (e.g. 0.25 = +25% per card). */
    default double getGeneratorBufferBonusPerCard() { return 0.0; }

    /** Additive max output rate ratio per card for generators (e.g. 0.25 = +25% per card). */
    default double getGeneratorOutputBonusPerCard() { return 0.0; }

    /** Additive generation speed ratio per card for generators (e.g. 0.25 = +25% per card). */
    default double getGeneratorSpeedBonusPerCard() { return 0.0; }

    /** Additive efficiency ratio per card for generators (e.g. 0.15 = +15% per card). */
    default double getGeneratorEfficiencyBonusPerCard() { return 0.0; }

    /** Additive internal tank/storage ratio per card for generators (e.g. 0.50 = +50% per card). */
    default double getGeneratorTankBonusPerCard() { return 0.0; }
}
