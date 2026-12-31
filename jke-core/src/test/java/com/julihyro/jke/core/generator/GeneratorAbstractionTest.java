package com.julihyro.jke.core.generator;

import com.julihyro.jke.api.generator.AbstractGeneratorProcessor;
import com.julihyro.jke.api.generator.GeneratorDataRegistry;
import com.julihyro.jke.api.generator.GeneratorSpecBuilder;
import com.julihyro.jke.api.generator.IGeneratorSpec;
import com.julihyro.jke.api.upgrade.IUpgradeCard;
import com.julihyro.jke.core.upgrade.JkeUpgradeRegistry;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class GeneratorAbstractionTest {

    @Test
    void customAddonCardAppliesModifiersWithoutIdStringMatching() {
        JkeUpgradeRegistry reg = new JkeUpgradeRegistry();
        // Deliberately name the card without "energy", "speed", "efficiency", "io", or "tank"
        IUpgradeCard customCoil = new IUpgradeCard() {
            @Override public String getId() { return "addon:arcane_coil"; }
            @Override public String getDisplayName() { return "Arcane Coil"; }
            @Override public String getDescription() { return "Custom addon modifier card."; }
            @Override public int getAccentColorArgb() { return 0xFFFFFFFF; }
            @Override public Map<String, Double> getVariables() { return Map.of(); }
            @Override public int getDefaultMaxCount() { return 8; }
            @Override public double getGeneratorBufferBonusPerCard() { return 0.50; }
            @Override public double getGeneratorOutputBonusPerCard() { return 0.25; }
            @Override public double getGeneratorSpeedBonusPerCard() { return 0.20; }
            @Override public double getGeneratorEfficiencyBonusPerCard() { return 0.10; }
            @Override public double getGeneratorTankBonusPerCard() { return 1.00; }
        };
        reg.register(customCoil);

        IGeneratorSpec spec = GeneratorSpecBuilder.create("addon:test_gen")
                .displayName("Test Generator")
                .baseCapacityFe(10_000L)
                .baseMaxOutputFe(1_000L)
                .supportedUpgrades("addon:arcane_coil")
                .maxUpgradesPerCard(16)
                .build();

        AbstractGeneratorProcessor proc = new AbstractGeneratorProcessor(spec, reg);
        assertTrue(proc.installUpgrade("addon:arcane_coil", 2));

        assertEquals(20_000L, proc.getEffectiveCapacityFe());
        assertEquals(1_500L, proc.getEffectiveMaxOutputFe());
        assertEquals(1.40, proc.getSpeedMultiplier(), 1e-6);
        assertEquals(1.20, proc.getEfficiencyMultiplier(), 1e-6);
        assertEquals(3.00, proc.getTankMultiplier(), 1e-6);
    }

    @Test
    void generatorDataRegistryDispatchesById() {
        AtomicReference<String> received = new AtomicReference<>("");
        GeneratorDataRegistry.register(
                "addon:dummy_gen",
                (sourceId, rawJson) -> received.set(sourceId + ":" + rawJson),
                () -> received.set(""),
                null
        );
        assertTrue(GeneratorDataRegistry.dispatch("addon:dummy_gen", "test", "{\"ok\":true}"));
        assertEquals("test:{\"ok\":true}", received.get());
        assertFalse(GeneratorDataRegistry.dispatch("addon:missing_gen", "test", "{}"));
    }
}
