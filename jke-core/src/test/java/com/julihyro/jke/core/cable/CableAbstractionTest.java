package com.julihyro.jke.core.cable;

import com.julihyro.jke.api.cable.AbstractCableProcessor;
import com.julihyro.jke.api.cable.CableSideMode;
import com.julihyro.jke.api.cable.CableSpecBuilder;
import com.julihyro.jke.api.cable.ICableSpec;
import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CableAbstractionTest {

    private static ICableSpec energySpec(CoreCableTier tier) {
        return CableSpecBuilder.create("jke:" + tier.getId() + "_energy_cable")
                .displayName(tier.getDisplayName() + " Energy Cable")
                .portType(PortType.ENERGY)
                .tier(tier)
                .build();
    }

    @Test
    void savedModePersistsWhenNeighborRemovedOrRejectsData() {
        AbstractCableProcessor proc = new AbstractCableProcessor(energySpec(CoreCableTier.BASIC));

        proc.setNeighborAccepts(JkeFace.NORTH, true);
        assertTrue(proc.isArmVisible(JkeFace.NORTH));

        assertEquals(CableSideMode.INPUT, proc.cycleSideMode(JkeFace.NORTH));
        assertTrue(proc.isArmVisible(JkeFace.NORTH));

        // Neighbor broken (air) or replaced with a block that rejects the channel
        proc.setNeighborAccepts(JkeFace.NORTH, false);
        assertFalse(proc.isArmVisible(JkeFace.NORTH));
        // Config MUST remain permanently saved
        assertEquals(CableSideMode.INPUT, proc.getSavedMode(JkeFace.NORTH));

        // Valid neighbor returns: arm becomes visible with the exact old INPUT mode
        proc.setNeighborAccepts(JkeFace.NORTH, true);
        assertTrue(proc.isArmVisible(JkeFace.NORTH));
        assertEquals(CableSideMode.INPUT, proc.getSavedMode(JkeFace.NORTH));
    }

    @Test
    void cycleOrderAndDisabledHidesArm() {
        AbstractCableProcessor proc = new AbstractCableProcessor(energySpec(CoreCableTier.ADVANCED));
        proc.setNeighborAccepts(JkeFace.EAST, true);

        assertEquals(CableSideMode.NORMAL, proc.getSavedMode(JkeFace.EAST));
        assertEquals(CableSideMode.INPUT, proc.cycleSideMode(JkeFace.EAST));
        assertEquals(CableSideMode.OUTPUT, proc.cycleSideMode(JkeFace.EAST));
        assertEquals(CableSideMode.DISABLED, proc.cycleSideMode(JkeFace.EAST));
        assertFalse(proc.isArmVisible(JkeFace.EAST));

        assertEquals(CableSideMode.NORMAL, proc.cycleSideMode(JkeFace.EAST));
        assertTrue(proc.isArmVisible(JkeFace.EAST));
    }

    @Test
    void crossTierEdgeBottlenecksToLowerTier() {
        AbstractCableProcessor basic = new AbstractCableProcessor(energySpec(CoreCableTier.BASIC));
        AbstractCableProcessor ultimate = new AbstractCableProcessor(energySpec(CoreCableTier.ULTIMATE));

        assertEquals(4_000L, AbstractCableProcessor.effectiveEdgeRate(basic, ultimate));
        assertEquals(4_000L, AbstractCableProcessor.effectiveEdgeRate(ultimate, basic));
        assertEquals(2_048_000L, AbstractCableProcessor.effectiveEdgeRate(ultimate, ultimate));
    }

    @Test
    void serializationAndQuantizedFillWorkCorrectly() {
        AbstractCableProcessor proc = new AbstractCableProcessor(energySpec(CoreCableTier.ELITE));
        proc.setSavedMode(JkeFace.UP, CableSideMode.OUTPUT);
        proc.setSavedMode(JkeFace.DOWN, CableSideMode.DISABLED);

        AbstractCableProcessor restored = new AbstractCableProcessor(energySpec(CoreCableTier.ELITE));
        restored.deserializeModes(proc.serializeModes());
        assertEquals(CableSideMode.OUTPUT, restored.getSavedMode(JkeFace.UP));
        assertEquals(CableSideMode.DISABLED, restored.getSavedMode(JkeFace.DOWN));
        assertEquals(CableSideMode.NORMAL, restored.getSavedMode(JkeFace.SOUTH));

        assertEquals(0, restored.getQuantizedFill());
        restored.setStored(restored.getBufferCapacity() / 2);
        assertEquals(0.5, restored.getFillRatio(), 1e-6);
        assertEquals(8, restored.getQuantizedFill());
        restored.setStored(restored.getBufferCapacity());
        assertEquals(15, restored.getQuantizedFill());
    }
}
