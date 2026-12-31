package com.julihyro.jke.api.generator;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Fluent builder for creating immutable {@link IGeneratorSpec} instances.
 */
public final class GeneratorSpecBuilder {
    private final String id;
    private String displayName;
    private long baseCapacityFe = 100_000L;
    private long baseMaxOutputFe = 5_000L;
    private final Set<String> supportedUpgrades = new LinkedHashSet<>();
    private int maxUpgradesPerCard = 16;

    private GeneratorSpecBuilder(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Generator spec id cannot be blank");
        }
        this.id = id;
        this.displayName = id;
    }

    public static GeneratorSpecBuilder create(String id) {
        return new GeneratorSpecBuilder(id);
    }

    public GeneratorSpecBuilder displayName(String displayName) {
        if (displayName != null && !displayName.isBlank()) {
            this.displayName = displayName;
        }
        return this;
    }

    public GeneratorSpecBuilder baseCapacityFe(long capacityFe) {
        this.baseCapacityFe = Math.max(1L, capacityFe);
        return this;
    }

    public GeneratorSpecBuilder baseMaxOutputFe(long maxOutputFe) {
        this.baseMaxOutputFe = Math.max(1L, maxOutputFe);
        return this;
    }

    public GeneratorSpecBuilder supportedUpgrades(String... upgradeIds) {
        if (upgradeIds != null) {
            for (String u : upgradeIds) {
                if (u != null && !u.isBlank()) {
                    this.supportedUpgrades.add(u);
                }
            }
        }
        return this;
    }

    public GeneratorSpecBuilder maxUpgradesPerCard(int max) {
        this.maxUpgradesPerCard = Math.max(1, max);
        return this;
    }

    public IGeneratorSpec build() {
        final String fId = id;
        final String fName = displayName;
        final long fCap = baseCapacityFe;
        final long fOut = baseMaxOutputFe;
        final Set<String> fUps = Collections.unmodifiableSet(new LinkedHashSet<>(supportedUpgrades));
        final int fMax = maxUpgradesPerCard;
        return new IGeneratorSpec() {
            @Override public String getId() { return fId; }
            @Override public String getDisplayName() { return fName; }
            @Override public long getBaseCapacityFe() { return fCap; }
            @Override public long getBaseMaxOutputFe() { return fOut; }
            @Override public Set<String> getSupportedUpgradeIds() { return fUps; }
            @Override public int getMaxUpgradesPerCard() { return fMax; }
        };
    }
}
