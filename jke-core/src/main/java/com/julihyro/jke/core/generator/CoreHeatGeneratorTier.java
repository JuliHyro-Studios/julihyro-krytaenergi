package com.julihyro.jke.core.generator;

import com.julihyro.jke.api.machine.IMachineTier;
import com.julihyro.jke.core.machine.CoreMachineTier;

/**
 * Tier definitions for JKE Heat Generators, reusing {@link CoreMachineTier} for energy buffer,
 * max output rate, and upgrade slot scaling.
 */
public enum CoreHeatGeneratorTier {
    BASIC(CoreMachineTier.BASIC, "heat_generator", "Heat Generator", 4_000, 100L, 1),
    ADVANCED(CoreMachineTier.ADVANCED, "advanced_heat_generator", "Advanced Heat Generator", 12_000, 400L, 3),
    ELITE(CoreMachineTier.ELITE, "elite_heat_generator", "Elite Heat Generator", 36_000, 1_600L, 10),
    ULTIMATE(CoreMachineTier.ULTIMATE, "ultimate_heat_generator", "Ultimate Heat Generator", 100_000, 6_400L, 32);

    private final IMachineTier machineTier;
    private final String blockId;
    private final String displayName;
    private final int baseTankCapacityMb;
    private final long baseGenerationFePerTick;
    private final int baseMbPerTick;

    CoreHeatGeneratorTier(
            IMachineTier machineTier,
            String blockId,
            String displayName,
            int baseTankCapacityMb,
            long baseGenerationFePerTick,
            int baseMbPerTick
    ) {
        this.machineTier = machineTier;
        this.blockId = blockId;
        this.displayName = displayName;
        this.baseTankCapacityMb = baseTankCapacityMb;
        this.baseGenerationFePerTick = baseGenerationFePerTick;
        this.baseMbPerTick = baseMbPerTick;
    }

    public IMachineTier getMachineTier() { return machineTier; }
    public String getBlockId() { return blockId; }
    public String getDisplayName() { return displayName; }
    public int getBaseTankCapacityMb() { return baseTankCapacityMb; }
    public long getBaseGenerationFePerTick() { return baseGenerationFePerTick; }
    public int getBaseMbPerTick() { return baseMbPerTick; }
    public long getBaseCapacityFe() { return machineTier.getBaseCapacityFe(); }
    public long getBaseMaxOutputFe() { return machineTier.getBaseMaxInputFe(); }
    public int getTierLevel() { return machineTier.getTierLevel(); }
}
