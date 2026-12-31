package com.julihyro.jke.api.machine;

import java.util.Set;

/**
 * Public specification contract for a JKE Machine (completely separate from Capacitor storage tiers).
 */
public interface IMachineSpec {
    String getId();
    String getDisplayName();
    long getBaseCapacityFe();
    long getBaseMaxInputFe();
    int getInputSlotCount();
    int getOutputSlotCount();
    Set<String> getSupportedUpgradeIds();
    int getMaxUpgradeCount(String cardId);
}
