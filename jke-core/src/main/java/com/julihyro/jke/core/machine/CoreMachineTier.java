package com.julihyro.jke.core.machine;

import com.julihyro.jke.api.energy.JkeUnits;
import com.julihyro.jke.api.machine.IMachineTier;

/**
 * Core machine progression tiers shared by the Circuit Machine and future JKE machines:
 * Basic, Advanced, Elite, and Ultimate.
 */
public enum CoreMachineTier implements IMachineTier {
    BASIC(
            "basic",
            "Basic",
            1,
            JkeUnits.jkeToFe(1_000),     // 1k JKE = 100,000 FE
            JkeUnits.jkeToFe(50),        // 50 JKE/t = 5,000 FE/t
            1.0,
            16,
            0xFFB8BCC2,
            1
    ),
    ADVANCED(
            "advanced",
            "Advanced",
            2,
            JkeUnits.jkeToFe(5_000),     // 5k JKE = 500,000 FE
            JkeUnits.jkeToFe(250),       // 250 JKE/t = 25,000 FE/t
            1.5,
            24,
            0xFFE2C27A,
            2
    ),
    ELITE(
            "elite",
            "Elite",
            3,
            JkeUnits.jkeToFe(25_000),    // 25k JKE = 2,500,000 FE
            JkeUnits.jkeToFe(1_250),     // 1.25k JKE/t = 125,000 FE/t
            2.5,
            32,
            0xFF2CE684,
            3
    ),
    ULTIMATE(
            "ultimate",
            "Ultimate",
            4,
            JkeUnits.jkeToFe(100_000),   // 100k JKE = 10,000,000 FE
            JkeUnits.jkeToFe(5_000),     // 5k JKE/t = 500,000 FE/t
            4.0,
            48,
            0xFFFFE985,
            4
    );

    private final String id;
    private final String displayName;
    private final int tierLevel;
    private final long baseCapacityFe;
    private final long baseMaxInputFe;
    private final double speedMultiplier;
    private final int maxUpgradesPerCard;
    private final int accentColorArgb;
    private final int order;

    CoreMachineTier(String id, String displayName, int tierLevel,
                    long baseCapacityFe, long baseMaxInputFe, double speedMultiplier,
                    int maxUpgradesPerCard, int accentColorArgb, int order) {
        this.id = id;
        this.displayName = displayName;
        this.tierLevel = tierLevel;
        this.baseCapacityFe = baseCapacityFe;
        this.baseMaxInputFe = baseMaxInputFe;
        this.speedMultiplier = speedMultiplier;
        this.maxUpgradesPerCard = maxUpgradesPerCard;
        this.accentColorArgb = accentColorArgb;
        this.order = order;
    }

    @Override public String getId() { return id; }
    @Override public String getDisplayName() { return displayName; }
    @Override public int getTierLevel() { return tierLevel; }
    @Override public long getBaseCapacityFe() { return baseCapacityFe; }
    @Override public long getBaseMaxInputFe() { return baseMaxInputFe; }
    @Override public double getSpeedMultiplier() { return speedMultiplier; }
    @Override public int getMaxUpgradeCount(String cardId) { return maxUpgradesPerCard; }
    @Override public int getAccentColorArgb() { return accentColorArgb; }
    @Override public int getOrder() { return order; }
}
