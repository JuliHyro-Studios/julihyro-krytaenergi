package com.julihyro.jke.neoforge.item;

import com.julihyro.jke.api.capacitor.ICapacitorTier;
import com.julihyro.jke.api.energy.JkeUnits;
import com.julihyro.jke.core.upgrade.CoreUpgradeCards;
import com.julihyro.jke.neoforge.block.CapacitorBlock;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.List;

/**
 * Portable energy-storing BlockItem for JKE Capacitors.
 * Persists FE in a NeoForge 1.21.1 DataComponent, exposes {@link IEnergyStorage},
 * renders a clean energy bar under the item icon, and shows JKE stored energy in tooltips.
 */
public final class CapacitorBlockItem extends BlockItem {
    private final ICapacitorTier tier;

    public CapacitorBlockItem(CapacitorBlock block, Properties properties) {
        super(block, properties.stacksTo(1));
        this.tier = block.getTier();
    }

    public ICapacitorTier getTier() {
        return tier;
    }

    public static long getStoredFe(ItemStack stack) {
        Long val = stack.get(JkeRegistries.STORED_FE.get());
        return val == null ? 0L : Math.max(0L, val);
    }

    public static void setStoredFe(ItemStack stack, long fe) {
        long clamped = Math.max(0L, fe);
        if (clamped <= 0L) {
            stack.remove(JkeRegistries.STORED_FE.get());
        } else {
            stack.set(JkeRegistries.STORED_FE.get(), clamped);
        }
    }

    public long getEffectiveCapacityFe(ItemStack stack) {
        var ups = stack.get(JkeRegistries.STORED_UPGRADES.get());
        int capCards = ups == null ? 0 : ups.getOrDefault(CoreUpgradeCards.CAPACITY_ID, 0);
        return Math.round(tier.getBaseCapacityFe() * (1.0 + 0.25 * capCards));
    }

    public long getEffectiveMaxInputFe(ItemStack stack) {
        var ups = stack.get(JkeRegistries.STORED_UPGRADES.get());
        int ioCards = ups == null ? 0 : ups.getOrDefault(CoreUpgradeCards.IO_ID, 0);
        return Math.round(tier.getBaseMaxInputFe() * (1.0 + 0.50 * ioCards));
    }

    public long getEffectiveMaxOutputFe(ItemStack stack) {
        var ups = stack.get(JkeRegistries.STORED_UPGRADES.get());
        int ioCards = ups == null ? 0 : ups.getOrDefault(CoreUpgradeCards.IO_ID, 0);
        return Math.round(tier.getBaseMaxOutputFe() * (1.0 + 0.50 * ioCards));
    }

    public IEnergyStorage createEnergyStorage(ItemStack stack) {
        final long capacity = getEffectiveCapacityFe(stack);
        final long maxIn = getEffectiveMaxInputFe(stack);
        final long maxOut = getEffectiveMaxOutputFe(stack);
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                if (toReceive <= 0 || stack.getCount() != 1) return 0;
                long stored = getStoredFe(stack);
                long space = Math.max(0L, capacity - stored);
                long accepted = Math.min(Math.min(toReceive, maxIn), space);
                if (!simulate && accepted > 0) {
                    setStoredFe(stack, stored + accepted);
                }
                return (int) Math.min(Integer.MAX_VALUE, accepted);
            }

            @Override
            public int extractEnergy(int toExtract, boolean simulate) {
                if (toExtract <= 0 || stack.getCount() != 1) return 0;
                long stored = getStoredFe(stack);
                long extracted = Math.min(Math.min(toExtract, maxOut), stored);
                if (!simulate && extracted > 0) {
                    setStoredFe(stack, stored - extracted);
                }
                return (int) Math.min(Integer.MAX_VALUE, extracted);
            }

            @Override
            public int getEnergyStored() {
                return (int) Math.min(Integer.MAX_VALUE, getStoredFe(stack));
            }

            @Override
            public int getMaxEnergyStored() {
                return (int) Math.min(Integer.MAX_VALUE, capacity);
            }

            @Override public boolean canExtract() { return true; }
            @Override public boolean canReceive() { return true; }
        };
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getStoredFe(stack) > 0L;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        long cap = getEffectiveCapacityFe(stack);
        if (cap <= 0L) return 0;
        double ratio = Math.min(1.0, (double) getStoredFe(stack) / cap);
        return Math.round(13.0f * (float) ratio);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xFF38BDF8;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        long stored = getStoredFe(stack);
        long cap = getEffectiveCapacityFe(stack);
        tooltip.add(Component.literal(JkeUnits.formatJke(stored) + " / " + JkeUnits.formatJke(cap))
                .withStyle(ChatFormatting.AQUA));
        var upgrades = stack.get(JkeRegistries.STORED_UPGRADES.get());
        if (upgrades != null && !upgrades.isEmpty()) {
            int total = upgrades.values().stream().mapToInt(Integer::intValue).sum();
            if (total > 0) {
                tooltip.add(Component.literal("Upgrades: " + total + " card(s)")
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }
}
