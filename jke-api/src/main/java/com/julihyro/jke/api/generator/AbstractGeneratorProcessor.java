package com.julihyro.jke.api.generator;

import com.julihyro.jke.api.machine.IStateToggleable;
import com.julihyro.jke.api.upgrade.IUpgradeCard;
import com.julihyro.jke.api.upgrade.IUpgradeable;
import com.julihyro.jke.api.upgrade.UpgradeRegistry;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Loader-agnostic energy &amp; upgrade runtime for JKE generators.
 *
 * <p>Deliberately agnostic of concrete generation mechanics (fluid tanks, solid fuels,
 * solar rays, wind, etc.): subclasses or host block entities compute their own generation
 * per tick and feed FE into {@link #produceEnergy(long)}.
 */
public class AbstractGeneratorProcessor implements IUpgradeable, IStateToggleable {
    public enum Status {
        IDLE(0, "Idle"),
        GENERATING(1, "Generating"),
        BUFFER_FULL(2, "Buffer Full"),
        PAUSED(3, "Paused");

        private final int code;
        private final String displayName;

        Status(int code, String displayName) {
            this.code = code;
            this.displayName = displayName;
        }

        public int getCode() { return code; }
        public String getDisplayName() { return displayName; }

        public static Status byCode(int code) {
            for (Status s : values()) {
                if (s.code == code) return s;
            }
            return IDLE;
        }
    }

    private final IGeneratorSpec spec;
    private final UpgradeRegistry upgradeRegistry;
    private final Map<String, Integer> installedUpgrades = new LinkedHashMap<>();

    private long storedFe = 0L;
    private long effectiveCapacityFe;
    private long effectiveMaxOutputFe;
    private long remainingOutputBudgetFe;
    private double speedMultiplier = 1.0;
    private double efficiencyMultiplier = 1.0;
    private double tankMultiplier = 1.0;
    private boolean enabled = true;
    private Status status = Status.IDLE;

    public AbstractGeneratorProcessor(IGeneratorSpec spec, UpgradeRegistry upgradeRegistry) {
        this.spec = spec;
        this.upgradeRegistry = upgradeRegistry;
        recomputeStats();
        resetTickOutputBudget();
    }

    public IGeneratorSpec getSpec() { return spec; }
    public long getStoredFe() { return storedFe; }
    public long getEffectiveCapacityFe() { return effectiveCapacityFe; }
    public long getEffectiveMaxOutputFe() { return effectiveMaxOutputFe; }
    public long getRemainingOutputBudgetFe() { return Math.max(0L, remainingOutputBudgetFe); }
    public double getSpeedMultiplier() { return speedMultiplier; }
    public double getEfficiencyMultiplier() { return efficiencyMultiplier; }
    public double getTankMultiplier() { return tankMultiplier; }
    public Status getStatus() { return enabled ? status : Status.PAUSED; }

    public void setStatus(Status status) {
        this.status = status == null ? Status.IDLE : status;
    }

    public void setStoredFe(long fe) {
        this.storedFe = Math.max(0L, Math.min(effectiveCapacityFe, fe));
    }

    public long getFreeSpaceFe() {
        return Math.max(0L, effectiveCapacityFe - storedFe);
    }

    public boolean isBufferFull() {
        return storedFe >= effectiveCapacityFe;
    }

    public void resetTickOutputBudget() {
        this.remainingOutputBudgetFe = effectiveMaxOutputFe;
    }

    /**
     * Adds internally generated energy to this generator's buffer.
     *
     * @return the amount of FE actually accepted into the buffer.
     */
    public long produceEnergy(long amount) {
        if (!enabled || amount <= 0L) return 0L;
        long accepted = Math.min(amount, getFreeSpaceFe());
        if (accepted > 0L) {
            storedFe += accepted;
        }
        return accepted;
    }

    /**
     * Extracts energy from this generator's buffer subject to the per-tick output budget.
     */
    public long extractEnergy(long amount, boolean simulate) {
        if (amount <= 0L || remainingOutputBudgetFe <= 0L) return 0L;
        long extracted = Math.min(Math.min(amount, remainingOutputBudgetFe), storedFe);
        if (!simulate && extracted > 0L) {
            storedFe -= extracted;
            remainingOutputBudgetFe -= extracted;
        }
        return extracted;
    }

    @Override public boolean isEnabled() { return enabled; }

    @Override
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Map<String, Integer> getMutableInstalledUpgrades() {
        return installedUpgrades;
    }

    @Override
    public Map<String, Integer> getInstalledUpgrades() {
        return Collections.unmodifiableMap(installedUpgrades);
    }

    @Override
    public Set<String> getSupportedUpgradeIds() {
        return spec.getSupportedUpgradeIds();
    }

    @Override
    public int getMaxUpgradeCount(String cardId) {
        if (!spec.getSupportedUpgradeIds().contains(cardId)) {
            return 0;
        }
        IUpgradeCard card = upgradeRegistry.get(cardId).orElse(null);
        int baseMax = card != null ? card.getDefaultMaxCount() : spec.getMaxUpgradesPerCard();
        if (baseMax <= 1) return baseMax;
        return Math.max(1, (int) Math.round(baseMax * (spec.getMaxUpgradesPerCard() / 16.0)));
    }

    @Override
    public void onUpgradeChanged(String cardId, int newCount) {
        if (newCount <= 0) {
            installedUpgrades.remove(cardId);
        } else {
            installedUpgrades.put(cardId, Math.min(getMaxUpgradeCount(cardId), newCount));
        }
        recomputeStats();
    }

    public int getInstalledUpgradeCount(String cardId) {
        return installedUpgrades.getOrDefault(cardId, 0);
    }

    public boolean canInstallUpgrade(String cardId) {
        return getMaxUpgradeCount(cardId) > 0 && getInstalledUpgradeCount(cardId) < getMaxUpgradeCount(cardId);
    }

    public boolean installUpgrade(String cardId, int count) {
        if (count <= 0) return false;
        int max = getMaxUpgradeCount(cardId);
        int cur = getInstalledUpgradeCount(cardId);
        if (cur >= max) return false;
        installedUpgrades.put(cardId, Math.min(max, cur + count));
        recomputeStats();
        return true;
    }

    public int removeUpgrade(String cardId, int count) {
        if (count <= 0) return 0;
        int cur = getInstalledUpgradeCount(cardId);
        int removed = Math.min(cur, count);
        if (removed <= 0) return 0;
        int remain = cur - removed;
        if (remain <= 0) installedUpgrades.remove(cardId);
        else installedUpgrades.put(cardId, remain);
        recomputeStats();
        return removed;
    }

    /**
     * Recomputes effective capacity, output rate, speed, efficiency, and tank multipliers
     * from installed upgrade cards. Subclasses may override to interpret custom addon cards.
     */
    public void recomputeStats() {
        double capMult = 1.0;
        double outMult = 1.0;
        double spdMult = 1.0;
        double effMult = 1.0;
        double tnkMult = 1.0;

        for (Map.Entry<String, Integer> entry : installedUpgrades.entrySet()) {
            int count = entry.getValue();
            if (count <= 0) continue;
            IUpgradeCard card = upgradeRegistry.get(entry.getKey()).orElse(null);
            if (card == null) continue;
            capMult += card.getGeneratorBufferBonusPerCard() * count;
            outMult += card.getGeneratorOutputBonusPerCard() * count;
            spdMult += card.getGeneratorSpeedBonusPerCard() * count;
            effMult += card.getGeneratorEfficiencyBonusPerCard() * count;
            tnkMult += card.getGeneratorTankBonusPerCard() * count;
        }

        this.effectiveCapacityFe = Math.max(1L, Math.round(spec.getBaseCapacityFe() * capMult));
        this.effectiveMaxOutputFe = Math.max(1L, Math.round(spec.getBaseMaxOutputFe() * outMult));
        this.speedMultiplier = Math.max(0.1, spdMult);
        this.efficiencyMultiplier = Math.max(0.1, effMult);
        this.tankMultiplier = Math.max(1.0, tnkMult);
        if (storedFe > effectiveCapacityFe) {
            storedFe = effectiveCapacityFe;
        }
    }
}
