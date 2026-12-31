package com.julihyro.jke.core.capacitor;

import com.julihyro.jke.api.capacitor.ICapacitorTier;
import com.julihyro.jke.api.energy.JkeUnits;

/**
 * The six core Capacitor tiers for Julihyro KrytaEnergi:
 * Iron, Gold, Diamond, Emerald, Netherite, and Nether Star.
 * All stats are strictly hardcoded server-side (never stored in item NBT/components).
 */
public enum CoreCapacitorTier implements ICapacitorTier {
    IRON(
            "iron",
            "Iron Capacitor",
            JkeUnits.jkeToFe(10_000),       // 10k JKE = 1,000,000 FE
            JkeUnits.jkeToFe(100),          // 100 JKE/t = 10,000 FE/t
            8,
            0xFFB8BCC2,
            1
    ),
    GOLD(
            "gold",
            "Gold Capacitor",
            JkeUnits.jkeToFe(50_000),       // 50k JKE = 5,000,000 FE
            JkeUnits.jkeToFe(500),          // 500 JKE/t = 50,000 FE/t
            16,
            0xFFE2C27A,
            2
    ),
    DIAMOND(
            "diamond",
            "Diamond Capacitor",
            JkeUnits.jkeToFe(250_000),      // 250k JKE = 25,000,000 FE
            JkeUnits.jkeToFe(2_500),        // 2.5k JKE/t = 250,000 FE/t
            32,
            0xFF60D5F0,
            3
    ),
    EMERALD(
            "emerald",
            "Emerald Capacitor",
            JkeUnits.jkeToFe(1_000_000),    // 1M JKE = 100,000,000 FE
            JkeUnits.jkeToFe(10_000),       // 10k JKE/t = 1,000,000 FE/t
            40,
            0xFF2CE684,
            4
    ),
    NETHERITE(
            "netherite",
            "Netherite Capacitor",
            JkeUnits.jkeToFe(10_000_000),   // 10M JKE = 1,000,000,000 FE
            JkeUnits.jkeToFe(100_000),      // 100k JKE/t = 10,000,000 FE/t
            48,
            0xFF9C7B88,
            5
    ),
    NETHER_STAR(
            "nether_star",
            "Nether Star Capacitor",
            JkeUnits.jkeToFe(100_000_000),  // 100M JKE = 10,000,000,000 FE
            JkeUnits.jkeToFe(1_000_000),    // 1M JKE/t = 100,000,000 FE/t
            64,
            0xFFFFE985,
            6
    );

    private final String id;
    private final String displayName;
    private final long baseCapacityFe;
    private final long baseMaxTransferFe;
    private final int maxUpgradesPerCard;
    private final int accentColorArgb;
    private final int order;

    CoreCapacitorTier(String id, String displayName, long baseCapacityFe, long baseMaxTransferFe,
                      int maxUpgradesPerCard, int accentColorArgb, int order) {
        this.id = id;
        this.displayName = displayName;
        this.baseCapacityFe = baseCapacityFe;
        this.baseMaxTransferFe = baseMaxTransferFe;
        this.maxUpgradesPerCard = maxUpgradesPerCard;
        this.accentColorArgb = accentColorArgb;
        this.order = order;
    }

    @Override public String getId() { return id; }
    @Override public String getDisplayName() { return displayName; }
    @Override public long getBaseCapacityFe() { return baseCapacityFe; }
    @Override public long getBaseMaxTransferFe() { return baseMaxTransferFe; }
    @Override public int getMaxUpgradeCount(String cardId) { return maxUpgradesPerCard; }
    @Override public int getAccentColorArgb() { return accentColorArgb; }
    @Override public int getOrder() { return order; }
}
