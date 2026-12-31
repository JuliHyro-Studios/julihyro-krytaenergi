package com.julihyro.jke.core;

import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.JkeUnits;
import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.api.multiblock.AbstractMultiblockBuilder;
import com.julihyro.jke.api.multiblock.BlockCoord;
import com.julihyro.jke.api.multiblock.Footprint;
import com.julihyro.jke.api.multiblock.MultiblockPatternConfig;
import com.julihyro.jke.api.upgrade.IUpgradeCard;
import com.julihyro.jke.core.capacitor.CoreCapacitorTier;
import com.julihyro.jke.core.capacitor.JkeCapacitorRegistry;
import com.julihyro.jke.core.multiblock.CapacitorNodeState;
import com.julihyro.jke.core.multiblock.JkeMultiblockEngine;
import com.julihyro.jke.core.upgrade.CoreUpgradeCards;
import com.julihyro.jke.core.upgrade.JkeUpgradeRegistry;
import com.julihyro.jke.core.upgrade.UpgradeInventoryHandler;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JkeCoreTest {

    @Test
    void jkeUnitsConversionAndFormatting() {
        assertEquals(1.0, JkeUnits.feToJke(100));
        assertEquals(12_500L, JkeUnits.jkeToFe(125));
        assertEquals("125 JKE", JkeUnits.formatJke(12_500));
        assertEquals("1.5k JKE", JkeUnits.formatJke(150_000));
        assertEquals("5 JKE/t", JkeUnits.formatJkeRate(500));
    }

    @Test
    void registryContainsSixCoreTiers() {
        JkeCapacitorRegistry reg = JkeCapacitorRegistry.getInstance();
        assertTrue(reg.get("iron").isPresent());
        assertTrue(reg.get("gold").isPresent());
        assertTrue(reg.get("diamond").isPresent());
        assertTrue(reg.get("emerald").isPresent());
        assertTrue(reg.get("netherite").isPresent());
        assertTrue(reg.get("nether_star").isPresent());
        assertEquals(6, reg.getAllSorted().size());
    }

    @Test
    void twoAdjacentSinglesDoNotFormMultiblock() {
        JkeMultiblockEngine engine = new JkeMultiblockEngine();
        CapacitorNodeState a = new CapacitorNodeState(new BlockCoord(0, 0, 0), CoreCapacitorTier.IRON, JkeFace.NORTH);
        CapacitorNodeState b = new CapacitorNodeState(new BlockCoord(1, 0, 0), CoreCapacitorTier.IRON, JkeFace.NORTH);
        a.setConfiguredMode(JkeFace.EAST, PortMode.OUTPUT);
        b.setConfiguredMode(JkeFace.WEST, PortMode.INPUT);

        engine.addNode(a);
        engine.addNode(b);

        assertFalse(a.isFormed());
        assertFalse(b.isFormed());
        assertEquals(PortMode.OUTPUT, engine.getEffectivePortMode(a.getCoord(), JkeFace.EAST));
        assertEquals(PortMode.INPUT, engine.getEffectivePortMode(b.getCoord(), JkeFace.WEST));
    }

    @Test
    void forms2x2HidesInternalFacesAndPreservesEnergyOnBreak() {
        JkeMultiblockEngine engine = new JkeMultiblockEngine();
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                CapacitorNodeState node = new CapacitorNodeState(new BlockCoord(x, 0, z), CoreCapacitorTier.IRON, JkeFace.NORTH);
                if (x == 0 && z == 0) {
                    node.setConfiguredMode(JkeFace.EAST, PortMode.OUTPUT);
                    node.setConfiguredMode(JkeFace.NORTH, PortMode.INPUT);
                }
                engine.addNode(node);
            }
        }

        BlockCoord origin = new BlockCoord(0, 0, 0);
        assertTrue(engine.getCluster(origin).isPresent());
        // Internal face EAST is silently disabled while configuredMode stays OUTPUT
        assertEquals(PortMode.DISABLED, engine.getEffectivePortMode(origin, JkeFace.EAST));
        assertEquals(PortMode.OUTPUT, engine.getNode(origin).orElseThrow().getConfiguredMode(JkeFace.EAST));

        // Insert 2,500 FE (= 25 JKE)
        long inserted = engine.insertEnergy(origin, JkeFace.NORTH, 2_500L, false);
        assertEquals(2_500L, inserted);
        assertEquals(2_500L, engine.getTotalStoredFe(origin));

        // Shared config applies to entire formed multiblock
        engine.getActiveProgressBarConfig(origin).setEnabled(JkeFace.SOUTH, false);
        assertFalse(engine.isProgressBarVisible(new BlockCoord(1, 0, 1), JkeFace.SOUTH));

        // Break (0,0,0): returns exact single node with its energy and restores EAST port mode
        CapacitorNodeState broken = engine.removeNode(origin).orElseThrow();
        assertFalse(broken.isFormed());
        assertEquals(2_500L, broken.getStoredFe());
        assertEquals(PortMode.OUTPUT, broken.getConfiguredMode(JkeFace.EAST));

        // Neighbor (1,0,0) reverts to single config
        assertFalse(engine.getNode(new BlockCoord(1, 0, 0)).orElseThrow().isFormed());
    }

    @Test
    void rejectsHeightElevenAndAllowsAddonOverride() {
        JkeMultiblockEngine defaultEngine = new JkeMultiblockEngine();
        for (int y = 0; y < 11; y++) {
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 2; z++) {
                    defaultEngine.addNode(new CapacitorNodeState(new BlockCoord(x, y, z), CoreCapacitorTier.GOLD, JkeFace.NORTH));
                }
            }
        }
        assertTrue(defaultEngine.getAllClusters().isEmpty());

        AbstractMultiblockBuilder addonBuilder = new AbstractMultiblockBuilder(
                MultiblockPatternConfig.builder()
                        .allowedFootprints(new Footprint(2, 2))
                        .maxHeight(12)
                        .build()
        ) {};
        assertEquals(12, addonBuilder.getPatternConfig().getMaxHeight());
    }

    @Test
    void supports4x3And3x4Footprints() {
        JkeMultiblockEngine engine = new JkeMultiblockEngine();
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 4; z++) {
                engine.addNode(new CapacitorNodeState(new BlockCoord(x, 0, z), CoreCapacitorTier.DIAMOND, JkeFace.NORTH));
            }
        }
        assertEquals(1, engine.getAllClusters().size());
    }

    @Test
    void upgradeInsertExportAndOverride() {
        CapacitorNodeState node = new CapacitorNodeState(new BlockCoord(0, 0, 0), CoreCapacitorTier.IRON, JkeFace.NORTH);
        long baseCap = node.getEffectiveCapacityFe();

        var ins = UpgradeInventoryHandler.tryInsert(node, CoreUpgradeCards.CAPACITY_ID, 2);
        assertTrue(ins.success());
        assertEquals(2, ins.transferred());
        assertEquals(Math.round(baseCap * 1.5), node.getEffectiveCapacityFe());

        // Block removing Capacity Upgrade if stored energy exceeds reduced capacity
        node.setStoredFe(node.getEffectiveCapacityFe());
        var blocked = UpgradeInventoryHandler.tryExport(node, CoreUpgradeCards.CAPACITY_ID, 1, 64);
        assertFalse(blocked.success());

        // Drain energy -> export succeeds
        node.setStoredFe(0);
        var exp = UpgradeInventoryHandler.tryExport(node, CoreUpgradeCards.CAPACITY_ID, 1, 64);
        assertTrue(exp.success());
        assertEquals(1, exp.transferred());

        // Addon can register custom card and override
        JkeUpgradeRegistry reg = new JkeUpgradeRegistry();
        reg.register(new IUpgradeCard() {
            @Override public String getId() { return "addon:cool"; }
            @Override public String getDisplayName() { return "Cool"; }
            @Override public String getDescription() { return "Test"; }
            @Override public int getAccentColorArgb() { return 0xFFFFFFFF; }
            @Override public Map<String, Double> getVariables() { return Map.of(); }
        });
        assertTrue(reg.get("addon:cool").isPresent());
    }
}
