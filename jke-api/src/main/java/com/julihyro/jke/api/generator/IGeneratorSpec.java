package com.julihyro.jke.api.generator;

import java.util.Set;

/**
 * Loader-agnostic specification describing the base energy properties and upgrade
 * rules of a generator type.
 *
 * <p>This contract intentionally contains no generator-specific concepts (such as fluid
 * tanks, burn timers, or fuel lists). Concrete generators define those in their own classes.
 */
public interface IGeneratorSpec {
    String getId();
    String getDisplayName();
    long getBaseCapacityFe();
    long getBaseMaxOutputFe();
    Set<String> getSupportedUpgradeIds();
    int getMaxUpgradesPerCard();
}
