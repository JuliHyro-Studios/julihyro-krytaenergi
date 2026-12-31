package com.julihyro.jke.api.machine;

/**
 * Loader-agnostic definition of a machine tier (mirrors {@code ICapacitorTier}).
 * Core ships Basic / Advanced / Elite / Ultimate; addons may register custom tiers
 * or override existing tier IDs via {@code JkeMachineTierRegistry}.
 */
public interface IMachineTier {
    /** Unique lowercase ID (e.g. {@code "basic"}, {@code "advanced"}, {@code "elite"}, {@code "ultimate"}). */
    String getId();

    /** Human-readable tier name shown in UI/tooltips. */
    String getDisplayName();

    /**
     * Numeric progression level used by recipe {@code min_tier} checks (1 = Basic, 2 = Advanced, 3 = Elite, 4 = Ultimate).
     */
    int getTierLevel();

    /** Base internal energy buffer in FE before {@code energy_upgrade} cards. */
    long getBaseCapacityFe();

    /** Base maximum energy input per tick in FE/t before {@code io_upgrade} cards. */
    long getBaseMaxInputFe();

    /** Base processing speed multiplier (1.0 = normal, 2.0 = twice as fast). */
    double getSpeedMultiplier();

    /** Maximum installed count for the given upgrade card ID. */
    int getMaxUpgradeCount(String cardId);

    /** Accent color in ARGB format used for UI badges and renderers. */
    int getAccentColorArgb();

    /** Display sort order (ascending). */
    int getOrder();
}
