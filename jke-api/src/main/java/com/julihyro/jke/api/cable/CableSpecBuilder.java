package com.julihyro.jke.api.cable;

import com.julihyro.jke.api.energy.PortType;

import java.util.Objects;

/**
 * Fluent builder for {@link ICableSpec}, mirroring {@code MachineSpecBuilder} and {@code GeneratorSpecBuilder}.
 */
public final class CableSpecBuilder {
    private final String id;
    private String displayName;
    private PortType portType = PortType.ENERGY;
    private ICableTier tier;

    private CableSpecBuilder(String id) {
        this.id = Objects.requireNonNull(id, "id");
        this.displayName = id;
    }

    public static CableSpecBuilder create(String id) {
        return new CableSpecBuilder(id);
    }

    public CableSpecBuilder displayName(String displayName) {
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        return this;
    }

    public CableSpecBuilder portType(PortType portType) {
        this.portType = Objects.requireNonNull(portType, "portType");
        return this;
    }

    public CableSpecBuilder tier(ICableTier tier) {
        this.tier = Objects.requireNonNull(tier, "tier");
        return this;
    }

    public ICableSpec build() {
        Objects.requireNonNull(tier, "tier must be set");
        final String specId = id;
        final String specName = displayName;
        final PortType specPort = portType;
        final ICableTier specTier = tier;
        return new ICableSpec() {
            @Override public String getId() { return specId; }
            @Override public String getDisplayName() { return specName; }
            @Override public PortType getPortType() { return specPort; }
            @Override public ICableTier getTier() { return specTier; }
        };
    }
}
