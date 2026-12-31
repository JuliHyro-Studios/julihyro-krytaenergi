package com.julihyro.jke.api.cable;

import com.julihyro.jke.api.energy.PortType;

/**
 * Declarative specification for a cable node (unit-agnostic).
 *
 * <p>Matches the {@code IMachineSpec} / {@code IGeneratorSpec} convention across {@code jke-api}.
 * Cables intentionally carry no upgrade slots—the cable tier itself defines throughput and buffer.</p>
 */
public interface ICableSpec {
    String getId();

    String getDisplayName();

    PortType getPortType();

    ICableTier getTier();

    default long getTransferRatePerTick() {
        return getTier().getTransferRatePerTick();
    }

    default long getBufferCapacity() {
        return getTier().getBufferCapacity();
    }

    default int getTierIndex() {
        return getTier().getTierIndex();
    }
}
