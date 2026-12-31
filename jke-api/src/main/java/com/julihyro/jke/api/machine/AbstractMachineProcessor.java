package com.julihyro.jke.api.machine;

import com.julihyro.jke.api.upgrade.IUpgradeCard;
import com.julihyro.jke.api.upgrade.IUpgradeable;
import com.julihyro.jke.api.upgrade.UpgradeRegistry;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Reusable processing engine for JKE Machines.
 * Handles ON/OFF pause-and-resume (implements {@link IStateToggleable}), Energy/IO/Speed/Efficiency/Auto-Eject/Bonus-Output
 * upgrade scaling, tick progress, energy consumption, and clean status reporting.
 *
 * <p>When {@link #isEnabled()} is {@code false}, {@link #tick(IMachineRecipe, boolean)} pauses immediately
 * and preserves {@code progressTicks} and {@code maxProgressTicks} so players never lose in-progress crafts.
 */
public class AbstractMachineProcessor implements IUpgradeable, IStateToggleable {
    public enum Status {
        IDLE(0, "Idle"),
        WORKING(1, "Working"),
        NO_POWER(2, "No Power"),
        OUTPUT_FULL(3, "Output Full"),
        PAUSED(4, "Paused");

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

    private final IMachineSpec spec;
    private final UpgradeRegistry upgradeRegistry;
    private final Map<String, Integer> installedUpgrades = new LinkedHashMap<>();

    private boolean enabled = true;
    private long storedFe;
    private long effectiveCapacityFe;
    private long effectiveMaxInputFe;
    private long remainingInputBudgetFe;
    private double baseSpeedMultiplier = 1.0;
    private double speedMultiplier = 1.0;
    private double efficiencyMultiplier = 1.0;
    private double bonusOutputChance = 0.0;
    private boolean autoEject = false;

    private int progressTicks;
    private int maxProgressTicks;
    private long lastEnergyPerTick;
    private boolean active;
    private Status status = Status.IDLE;

    public AbstractMachineProcessor(IMachineSpec spec, UpgradeRegistry upgradeRegistry) {
        this.spec = spec;
        this.upgradeRegistry = upgradeRegistry;
        recomputeStats();
        resetTickInputBudget();
    }

    public IMachineSpec getSpec() { return spec; }
    public long getStoredFe() { return storedFe; }
    public long getEffectiveCapacityFe() { return effectiveCapacityFe; }
    public long getEffectiveMaxInputFe() { return effectiveMaxInputFe; }
    public double getBaseSpeedMultiplier() { return baseSpeedMultiplier; }
    public void setBaseSpeedMultiplier(double baseSpeedMultiplier) {
        this.baseSpeedMultiplier = Math.max(0.1, baseSpeedMultiplier);
        recomputeStats();
    }
    public double getSpeedMultiplier() { return speedMultiplier; }
    public double getEfficiencyMultiplier() { return efficiencyMultiplier; }
    public double getBonusOutputChance() { return bonusOutputChance; }
    public boolean hasAutoEject() { return autoEject; }
    public int getProgressTicks() { return progressTicks; }
    public int getMaxProgressTicks() { return maxProgressTicks; }
    public long getLastEnergyPerTick() { return lastEnergyPerTick; }
    public boolean isActive() { return active; }
    public Status getStatus() { return status; }

    @Override
    public boolean isEnabled() { return enabled; }

    @Override
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            // Pause cleanly: NEVER reset progressTicks or maxProgressTicks here!
            this.active = false;
            this.lastEnergyPerTick = 0L;
            this.status = Status.PAUSED;
        } else if (this.status == Status.PAUSED) {
            this.status = Status.IDLE;
        }
    }

    public double getProgressRatio() {
        return maxProgressTicks <= 0 ? 0.0 : Math.min(1.0, (double) progressTicks / maxProgressTicks);
    }

    public double getEnergyRatio() {
        return effectiveCapacityFe <= 0 ? 0.0 : Math.min(1.0, (double) storedFe / effectiveCapacityFe);
    }

    public double getEstimatedSecondsRemaining() {
        if (maxProgressTicks <= 0 || progressTicks >= maxProgressTicks) return 0.0;
        return Math.max(0.0, (maxProgressTicks - progressTicks) / 20.0);
    }

    public void setStoredFe(long storedFe) {
        this.storedFe = Math.max(0L, Math.min(effectiveCapacityFe, storedFe));
    }

    public void setProgress(int progressTicks, int maxProgressTicks) {
        this.progressTicks = Math.max(0, progressTicks);
        this.maxProgressTicks = Math.max(0, maxProgressTicks);
    }

    public long getRemainingInputBudgetFe() {
        return Math.max(0L, remainingInputBudgetFe);
    }

    public void resetTickInputBudget() {
        this.remainingInputBudgetFe = effectiveMaxInputFe;
    }

    public long receiveEnergy(long amount, boolean simulate) {
        if (amount <= 0 || remainingInputBudgetFe <= 0) return 0;
        long space = Math.max(0L, effectiveCapacityFe - storedFe);
        long accepted = Math.min(Math.min(amount, remainingInputBudgetFe), space);
        if (!simulate && accepted > 0) {
            storedFe += accepted;
            remainingInputBudgetFe -= accepted;
        }
        return accepted;
    }

    /**
     * Advances processing by 1 tick for the currently matched recipe.
     *
     * @return {@code true} when a craft just completed and the host should consume inputs &amp; emit outputs.
     */
    public boolean tick(IMachineRecipe recipe, boolean canFitOutput) {
        if (!enabled) {
            active = false;
            lastEnergyPerTick = 0L;
            status = Status.PAUSED;
            return false; // Preserve progressTicks and maxProgressTicks!
        }

        if (recipe == null) {
            active = false;
            lastEnergyPerTick = 0L;
            progressTicks = 0;
            maxProgressTicks = 0;
            status = Status.IDLE;
            return false;
        }

        if (!canFitOutput) {
            active = false;
            lastEnergyPerTick = 0L;
            status = Status.OUTPUT_FULL;
            return false;
        }

        int targetTicks = Math.max(1, (int) Math.round(recipe.getProcessTicks() / Math.max(0.1, speedMultiplier)));
        if (maxProgressTicks > 0 && maxProgressTicks != targetTicks) {
            // Keep proportional progress when speed upgrades are added/removed mid-craft
            progressTicks = Math.min(targetTicks - 1, (int) Math.round(getProgressRatio() * targetTicks));
        }
        maxProgressTicks = targetTicks;

        double scaledRecipeFe = recipe.getEnergyFe() * Math.max(0.25, efficiencyMultiplier);
        long fePerTick = Math.max(1L, Math.round(scaledRecipeFe / targetTicks));
        if (storedFe < fePerTick) {
            active = false;
            lastEnergyPerTick = 0L;
            status = Status.NO_POWER;
            return false; // Pause cleanly while out of energy
        }

        active = true;
        status = Status.WORKING;
        lastEnergyPerTick = fePerTick;
        storedFe -= fePerTick;
        progressTicks++;
        if (progressTicks >= targetTicks) {
            progressTicks = 0;
            return true;
        }
        return false;
    }

    public void recomputeStats() {
        double capacity = spec.getBaseCapacityFe();
        double maxIn = spec.getBaseMaxInputFe();
        double speed = this.baseSpeedMultiplier;
        double efficiency = 1.0;
        double bonus = 0.0;
        double autoEjectVal = 0.0;

        if (upgradeRegistry != null) {
            for (Map.Entry<String, Integer> entry : installedUpgrades.entrySet()) {
                int count = entry.getValue();
                if (count <= 0) continue;
                IUpgradeCard card = upgradeRegistry.get(entry.getKey()).orElse(null);
                if (card == null) continue;
                capacity = card.applyEffect("machine_energy", capacity, count);
                maxIn = card.applyEffect("io", maxIn, count);
                speed = card.applyEffect("speed", speed, count);
                efficiency = card.applyEffect("efficiency", efficiency, count);
                bonus = card.applyEffect("bonus_output", bonus, count);
                autoEjectVal = card.applyEffect("auto_eject", autoEjectVal, count);
            }
        }

        this.effectiveCapacityFe = Math.max(spec.getBaseCapacityFe(), Math.round(capacity));
        this.effectiveMaxInputFe = Math.max(spec.getBaseMaxInputFe(), Math.round(maxIn));
        if (this.remainingInputBudgetFe > this.effectiveMaxInputFe) this.remainingInputBudgetFe = this.effectiveMaxInputFe;
        this.speedMultiplier = Math.max(0.1, speed);
        this.efficiencyMultiplier = Math.max(0.25, Math.min(1.0, efficiency));
        this.bonusOutputChance = Math.max(0.0, Math.min(0.60, bonus));
        this.autoEject = autoEjectVal >= 1.0;

        if (this.storedFe > this.effectiveCapacityFe) {
            this.storedFe = this.effectiveCapacityFe;
        }
    }

    @Override
    public Set<String> getSupportedUpgradeIds() {
        return spec.getSupportedUpgradeIds();
    }

    @Override
    public int getMaxUpgradeCount(String cardId) {
        IUpgradeCard card = upgradeRegistry.get(cardId).orElse(null);
        int specMax = Math.max(1, spec.getMaxUpgradeCount(cardId));
        if (card != null) {
            int baseMax = Math.max(1, card.getDefaultMaxCount());
            if (baseMax == 1) return 1; // Toggle upgrades (e.g. auto_eject) never scale above 1
            double tierRatio = specMax / 16.0;
            return Math.max(1, (int) Math.round(baseMax * tierRatio));
        }
        return specMax;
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
}
