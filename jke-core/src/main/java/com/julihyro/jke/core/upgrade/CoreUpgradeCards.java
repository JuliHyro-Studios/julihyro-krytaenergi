package com.julihyro.jke.core.upgrade;

import com.julihyro.jke.api.upgrade.IUpgradeCard;

import java.util.Map;

/**
 * Core JKE upgrade cards:
 * - Capacitor: Capacity Upgrade, IO Upgrade
 * - Machine: Energy Upgrade, IO Upgrade, Speed Upgrade, Efficiency Upgrade, Auto-Eject Upgrade, Bonus Output Upgrade
 */
public final class CoreUpgradeCards {
    public static final String CAPACITY_ID = "capacity_upgrade";
    public static final String IO_ID = "io_upgrade";
    public static final String ENERGY_ID = "energy_upgrade";
    public static final String SPEED_ID = "speed_upgrade";
    public static final String EFFICIENCY_ID = "efficiency_upgrade";
    public static final String AUTO_EJECT_ID = "auto_eject_upgrade";
    public static final String BONUS_OUTPUT_ID = "bonus_output_upgrade";
    public static final String TANK_ID = "tank_upgrade";

    public static final IUpgradeCard CAPACITY_UPGRADE = new CapacityUpgradeCard();
    public static final IUpgradeCard IO_UPGRADE = new IoUpgradeCard();
    public static final IUpgradeCard ENERGY_UPGRADE = new EnergyUpgradeCard();
    public static final IUpgradeCard SPEED_UPGRADE = new SpeedUpgradeCard();
    public static final IUpgradeCard EFFICIENCY_UPGRADE = new EfficiencyUpgradeCard();
    public static final IUpgradeCard AUTO_EJECT_UPGRADE = new AutoEjectUpgradeCard();
    public static final IUpgradeCard BONUS_OUTPUT_UPGRADE = new BonusOutputUpgradeCard();
    public static final IUpgradeCard TANK_UPGRADE = new TankUpgradeCard();

    private CoreUpgradeCards() {}

    public static final class CapacityUpgradeCard implements IUpgradeCard {
        private static final Map<String, Double> VARS = Map.of("capacityBonusRatio", 0.25);

        @Override public String getId() { return CAPACITY_ID; }
        @Override public int getDefaultMaxCount() { return 32; }
        @Override public String getDisplayName() { return "Capacity Upgrade"; }
        @Override public String getDescription() { return "+25% base capacitor storage per card."; }
        @Override public int getAccentColorArgb() { return 0xFFE2C27A; }
        @Override public Map<String, Double> getVariables() { return VARS; }

        @Override
        public double applyEffect(String statKey, double baseValue, int installedCount) {
            if ("capacity".equals(statKey) && installedCount > 0) {
                return baseValue * (1.0 + VARS.get("capacityBonusRatio") * installedCount);
            }
            return baseValue;
        }
        @Override public double getGeneratorBufferBonusPerCard() { return 0.25; }
        @Override public double getGeneratorOutputBonusPerCard() { return 0.15; }
    }

    public static final class IoUpgradeCard implements IUpgradeCard {
        private static final Map<String, Double> VARS = Map.of("ioBonusRatio", 0.50);

        @Override public String getId() { return IO_ID; }
        @Override public int getDefaultMaxCount() { return 64; }
        @Override public String getDisplayName() { return "IO Upgrade"; }
        @Override public String getDescription() { return "+50% base max input/output rate per card."; }
        @Override public int getAccentColorArgb() { return 0xFF3B82F6; }
        @Override public Map<String, Double> getVariables() { return VARS; }

        @Override
        public double applyEffect(String statKey, double baseValue, int installedCount) {
            if ("io".equals(statKey) && installedCount > 0) {
                return baseValue * (1.0 + VARS.get("ioBonusRatio") * installedCount);
            }
            return baseValue;
        }
        @Override public double getGeneratorOutputBonusPerCard() { return 0.25; }
    }

    public static final class EnergyUpgradeCard implements IUpgradeCard {
        private static final Map<String, Double> VARS = Map.of("energyBonusRatio", 0.25);

        @Override public String getId() { return ENERGY_ID; }
        @Override public int getDefaultMaxCount() { return 16; }
        @Override public String getDisplayName() { return "Energy Upgrade"; }
        @Override public String getDescription() { return "+25% machine energy capacity per card."; }
        @Override public int getAccentColorArgb() { return 0xFF22C55E; }
        @Override public Map<String, Double> getVariables() { return VARS; }

        @Override
        public double applyEffect(String statKey, double baseValue, int installedCount) {
            if ("machine_energy".equals(statKey) && installedCount > 0) {
                return baseValue * (1.0 + VARS.get("energyBonusRatio") * installedCount);
            }
            return baseValue;
        }
        @Override public double getGeneratorBufferBonusPerCard() { return 0.25; }
        @Override public double getGeneratorOutputBonusPerCard() { return 0.15; }
    }

    public static final class SpeedUpgradeCard implements IUpgradeCard {
        private static final Map<String, Double> VARS = Map.of("speedBonusRatio", 0.25);

        @Override public String getId() { return SPEED_ID; }
        @Override public int getDefaultMaxCount() { return 16; }
        @Override public String getDisplayName() { return "Speed Upgrade"; }
        @Override public String getDescription() { return "+25% machine processing speed per card."; }
        @Override public int getAccentColorArgb() { return 0xFFF59E0B; }
        @Override public Map<String, Double> getVariables() { return VARS; }

        @Override
        public double applyEffect(String statKey, double baseValue, int installedCount) {
            if ("speed".equals(statKey) && installedCount > 0) {
                return baseValue * (1.0 + VARS.get("speedBonusRatio") * installedCount);
            }
            return baseValue;
        }
        @Override public double getGeneratorSpeedBonusPerCard() { return 0.25; }
    }

    public static final class EfficiencyUpgradeCard implements IUpgradeCard {
        private static final Map<String, Double> VARS = Map.of(
                "reductionPerCard", 0.15,
                "minMultiplier", 0.25
        );

        @Override public String getId() { return EFFICIENCY_ID; }
        @Override public int getDefaultMaxCount() { return 5; }
        @Override public String getDisplayName() { return "Efficiency Upgrade"; }
        @Override public String getDescription() { return "-15% energy cost per card (min 25%)."; }
        @Override public int getAccentColorArgb() { return 0xFF10B981; }
        @Override public Map<String, Double> getVariables() { return VARS; }

        @Override
        public double applyEffect(String statKey, double baseValue, int installedCount) {
            if ("efficiency".equals(statKey) && installedCount > 0) {
                double factor = Math.max(VARS.get("minMultiplier"), 1.0 - VARS.get("reductionPerCard") * installedCount);
                return baseValue * factor;
            }
            return baseValue;
        }
        @Override public double getGeneratorEfficiencyBonusPerCard() { return 0.15; }
    }

    public static final class AutoEjectUpgradeCard implements IUpgradeCard {
        private static final Map<String, Double> VARS = Map.of("enabled", 1.0);

        @Override public String getId() { return AUTO_EJECT_ID; }
        @Override public int getDefaultMaxCount() { return 1; }
        @Override public String getDisplayName() { return "Auto-Eject Upgrade"; }
        @Override public String getDescription() { return "Auto-pushes output to ITEM OUTPUT faces."; }
        @Override public int getAccentColorArgb() { return 0xFFA855F7; }
        @Override public Map<String, Double> getVariables() { return VARS; }

        @Override
        public double applyEffect(String statKey, double baseValue, int installedCount) {
            if ("auto_eject".equals(statKey) && installedCount > 0) {
                return 1.0;
            }
            return baseValue;
        }
    }

    public static final class BonusOutputUpgradeCard implements IUpgradeCard {
        private static final Map<String, Double> VARS = Map.of(
                "chancePerCard", 0.10,
                "maxChance", 0.60
        );

        @Override public String getId() { return BONUS_OUTPUT_ID; }
        @Override public int getDefaultMaxCount() { return 6; }
        @Override public String getDisplayName() { return "Bonus Output Upgrade"; }
        @Override public String getDescription() { return "+10% chance for +1 output (max 60%)."; }
        @Override public int getAccentColorArgb() { return 0xFF38BDF8; }
        @Override public Map<String, Double> getVariables() { return VARS; }

        @Override
        public double applyEffect(String statKey, double baseValue, int installedCount) {
            if ("bonus_output".equals(statKey) && installedCount > 0) {
                return Math.min(VARS.get("maxChance"), baseValue + VARS.get("chancePerCard") * installedCount);
            }
            return baseValue;
        }
    }

    public static final class TankUpgradeCard implements IUpgradeCard {
        private static final Map<String, Double> VARS = Map.of("tankBonusRatio", 0.50);

        @Override public String getId() { return TANK_ID; }
        @Override public int getDefaultMaxCount() { return 16; }
        @Override public String getDisplayName() { return "Tank Upgrade"; }
        @Override public String getDescription() { return "+50% internal generator tank capacity per card."; }
        @Override public int getAccentColorArgb() { return 0xFFF97316; }
        @Override public Map<String, Double> getVariables() { return VARS; }

        @Override
        public double applyEffect(String statKey, double baseValue, int installedCount) {
            if ("tank".equals(statKey) && installedCount > 0) {
                return baseValue * (1.0 + VARS.get("tankBonusRatio") * installedCount);
            }
            return baseValue;
        }
        @Override public double getGeneratorTankBonusPerCard() { return 0.50; }
    }
}
