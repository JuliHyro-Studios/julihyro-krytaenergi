package com.julihyro.jke.core.multiblock;

import com.julihyro.jke.api.capacitor.ICapacitorTier;
import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.api.machine.IStateToggleable;
import com.julihyro.jke.api.multiblock.BlockCoord;
import com.julihyro.jke.api.upgrade.IUpgradeCard;
import com.julihyro.jke.api.upgrade.IUpgradeable;
import com.julihyro.jke.core.upgrade.CoreUpgradeCards;
import com.julihyro.jke.core.upgrade.JkeUpgradeRegistry;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Individual BlockEntity state for a single Capacitor block.
 * Tracks separate hard-cap per-tick IO budgets so connecting multiple faces never bypasses the tier limit.
 */
public final class CapacitorNodeState implements IUpgradeable, IStateToggleable {
    private final BlockCoord coord;
    private final ICapacitorTier tier;
    private final Map<JkeFace, PortMode> configuredModes = new EnumMap<>(JkeFace.class);
    private final ProgressBarConfig singleProgressConfig;
    private final Map<String, Integer> installedUpgrades = new LinkedHashMap<>();

    private boolean enabled = true;
    private long storedFe;
    private UUID multiblockId;
    private long effectiveCapacityFe;
    private long effectiveMaxInputFe;
    private long effectiveMaxOutputFe;
    private long tickInputUsedFe;
    private long tickOutputUsedFe;

    public CapacitorNodeState(BlockCoord coord, ICapacitorTier tier, JkeFace initialFacing) {
        this.coord = coord;
        this.tier = tier;
        this.singleProgressConfig = ProgressBarConfig.singleFacingOnly(initialFacing);
        for (JkeFace face : JkeFace.values()) {
            configuredModes.put(face, PortMode.DISABLED);
        }
        recomputeStats();
    }

    @Override public boolean isEnabled() { return enabled; }
    @Override public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public BlockCoord getCoord() { return coord; }
    public ICapacitorTier getTier() { return tier; }

    public long getStoredFe() { return storedFe; }
    public void setStoredFe(long storedFe) {
        this.storedFe = Math.max(0L, Math.min(effectiveCapacityFe, storedFe));
    }

    public long getEffectiveCapacityFe() { return effectiveCapacityFe; }
    public long getEffectiveMaxInputFe() { return effectiveMaxInputFe; }
    public long getEffectiveMaxOutputFe() { return effectiveMaxOutputFe; }
    public long getEffectiveMaxTransferFe() { return Math.max(effectiveMaxInputFe, effectiveMaxOutputFe); }

    public void resetTickIoBudgets() {
        this.tickInputUsedFe = 0L;
        this.tickOutputUsedFe = 0L;
    }

    public long getRemainingInputBudget() {
        return getRemainingInputBudget(effectiveMaxInputFe);
    }

    public long getRemainingInputBudget(long effectiveMaxOverride) {
        return Math.max(0L, effectiveMaxOverride - tickInputUsedFe);
    }

    public long getRemainingOutputBudget() {
        return getRemainingOutputBudget(effectiveMaxOutputFe);
    }

    public long getRemainingOutputBudget(long effectiveMaxOverride) {
        return Math.max(0L, effectiveMaxOverride - tickOutputUsedFe);
    }

    public void consumeInputBudget(long amount) {
        if (amount > 0) {
            this.tickInputUsedFe += amount;
        }
    }

    public void consumeOutputBudget(long amount) {
        if (amount > 0) {
            this.tickOutputUsedFe += amount;
        }
    }

    public UUID getMultiblockId() { return multiblockId; }
    public void setMultiblockId(UUID multiblockId) { this.multiblockId = multiblockId; }
    public boolean isFormed() { return multiblockId != null; }

    public PortMode getConfiguredMode(JkeFace face) {
        return configuredModes.getOrDefault(face, PortMode.DISABLED);
    }

    public void setConfiguredMode(JkeFace face, PortMode mode) {
        configuredModes.put(face, mode == null ? PortMode.DISABLED : mode);
    }

    public PortMode cycleConfiguredMode(JkeFace face) {
        PortMode next = getConfiguredMode(face).next();
        setConfiguredMode(face, next);
        return next;
    }

    public ProgressBarConfig getSingleProgressConfig() {
        return singleProgressConfig;
    }

    public void recomputeStats() {
        double capacity = tier.getBaseCapacityFe();
        double maxIn = tier.getBaseMaxInputFe();
        double maxOut = tier.getBaseMaxOutputFe();

        JkeUpgradeRegistry registry = JkeUpgradeRegistry.getInstance();
        for (Map.Entry<String, Integer> entry : installedUpgrades.entrySet()) {
            IUpgradeCard card = registry.get(entry.getKey()).orElse(null);
            if (card == null || entry.getValue() <= 0) continue;
            capacity = card.applyEffect("capacity", capacity, entry.getValue());
            maxIn = card.applyEffect("io", maxIn, entry.getValue());
            maxOut = card.applyEffect("io", maxOut, entry.getValue());
        }

        this.effectiveCapacityFe = Math.max(tier.getBaseCapacityFe(), Math.round(capacity));
        this.effectiveMaxInputFe = Math.max(tier.getBaseMaxInputFe(), Math.round(maxIn));
        this.effectiveMaxOutputFe = Math.max(tier.getBaseMaxOutputFe(), Math.round(maxOut));
        if (this.storedFe > this.effectiveCapacityFe) {
            this.storedFe = this.effectiveCapacityFe;
        }
    }

    @Override
    public Set<String> getSupportedUpgradeIds() {
        return Set.of(CoreUpgradeCards.CAPACITY_ID, CoreUpgradeCards.IO_ID);
    }

    @Override
    public int getMaxUpgradeCount(String cardId) {
        IUpgradeCard card = JkeUpgradeRegistry.getInstance().get(cardId).orElse(null);
        if (card == null) {
            return tier.getMaxUpgradeCount(cardId);
        }
        double tierRatio = tier.getMaxUpgradeCount(cardId) / 32.0;
        return Math.max(1, (int) Math.round(card.getDefaultMaxCount() * tierRatio));
    }

    @Override
    public Map<String, Integer> getInstalledUpgrades() {
        return Collections.unmodifiableMap(installedUpgrades);
    }

    public Map<String, Integer> getMutableInstalledUpgrades() {
        return installedUpgrades;
    }

    @Override
    public void onUpgradeChanged(String cardId, int newCount) {
        if (newCount <= 0) {
            installedUpgrades.remove(cardId);
        } else {
            installedUpgrades.put(cardId, newCount);
        }
        recomputeStats();
    }

    @Override
    public boolean canExportUpgrade(String cardId, int amount) {
        int current = installedUpgrades.getOrDefault(cardId, 0);
        if (current < amount || amount <= 0) {
            return false;
        }
        if (CoreUpgradeCards.CAPACITY_ID.equals(cardId)) {
            int remaining = current - amount;
            double projected = tier.getBaseCapacityFe();
            IUpgradeCard card = JkeUpgradeRegistry.getInstance().get(cardId).orElse(null);
            if (card != null && remaining > 0) {
                projected = card.applyEffect("capacity", projected, remaining);
            }
            return storedFe <= Math.round(projected);
        }
        return true;
    }

    @Override
    public String getExportBlockedReason(String cardId, int amount) {
        if (CoreUpgradeCards.CAPACITY_ID.equals(cardId) && !canExportUpgrade(cardId, amount)) {
            return "Drain stored JKE before removing Capacity Upgrade.";
        }
        return "";
    }
}
