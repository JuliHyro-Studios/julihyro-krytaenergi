package com.julihyro.jke.api.machine;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Fluent builder for defining {@link IMachineSpec} instances quickly in core or addon mods.
 */
public final class MachineSpecBuilder {
    private final String id;
    private String displayName;
    private long baseCapacityFe = 50_000L;
    private long baseMaxInputFe = 2_000L;
    private int inputSlotCount = 1;
    private int outputSlotCount = 1;
    private final Set<String> supportedUpgradeIds = new LinkedHashSet<>();
    private int defaultMaxUpgrades = 8;

    private MachineSpecBuilder(String id) {
        this.id = id;
        this.displayName = id;
    }

    public static MachineSpecBuilder create(String id) {
        return new MachineSpecBuilder(id);
    }

    public MachineSpecBuilder displayName(String displayName) {
        this.displayName = displayName;
        return this;
    }

    public MachineSpecBuilder baseCapacityFe(long baseCapacityFe) {
        this.baseCapacityFe = Math.max(1L, baseCapacityFe);
        return this;
    }

    public MachineSpecBuilder baseMaxInputFe(long baseMaxInputFe) {
        this.baseMaxInputFe = Math.max(1L, baseMaxInputFe);
        return this;
    }

    public MachineSpecBuilder slots(int inputSlots, int outputSlots) {
        this.inputSlotCount = Math.max(0, inputSlots);
        this.outputSlotCount = Math.max(0, outputSlots);
        return this;
    }

    public MachineSpecBuilder supportedUpgrades(String... cardIds) {
        Collections.addAll(this.supportedUpgradeIds, cardIds);
        return this;
    }

    public MachineSpecBuilder maxUpgradesPerCard(int maxUpgrades) {
        this.defaultMaxUpgrades = Math.max(0, maxUpgrades);
        return this;
    }

    public IMachineSpec build() {
        final String specId = id;
        final String specName = displayName;
        final long cap = baseCapacityFe;
        final long maxIn = baseMaxInputFe;
        final int inSlots = inputSlotCount;
        final int outSlots = outputSlotCount;
        final Set<String> upgrades = Collections.unmodifiableSet(new LinkedHashSet<>(supportedUpgradeIds));
        final int maxUp = defaultMaxUpgrades;

        return new IMachineSpec() {
            @Override public String getId() { return specId; }
            @Override public String getDisplayName() { return specName; }
            @Override public long getBaseCapacityFe() { return cap; }
            @Override public long getBaseMaxInputFe() { return maxIn; }
            @Override public int getInputSlotCount() { return inSlots; }
            @Override public int getOutputSlotCount() { return outSlots; }
            @Override public Set<String> getSupportedUpgradeIds() { return upgrades; }
            @Override public int getMaxUpgradeCount(String cardId) { return maxUp; }
        };
    }
}
