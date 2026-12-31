package com.julihyro.jke.neoforge.item;

import com.julihyro.jke.api.energy.JkeUnits;
import com.julihyro.jke.core.generator.CoreHeatGeneratorTier;
import com.julihyro.jke.neoforge.block.HeatGeneratorBlock;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * BlockItem for JKE Heat Generators displaying persisted FE buffer, hot fluid (mB), and installed upgrade cards.
 */
public final class HeatGeneratorBlockItem extends BlockItem {
    private final CoreHeatGeneratorTier tier;

    public HeatGeneratorBlockItem(HeatGeneratorBlock block, Properties properties) {
        super(block, properties);
        this.tier = block.getTier();
    }

    public CoreHeatGeneratorTier getTier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        Long storedFe = stack.get(JkeRegistries.STORED_FE.get());
        if (storedFe != null && storedFe > 0L) {
            tooltip.add(Component.literal("Energy: " + JkeUnits.formatJke(storedFe))
                    .withStyle(ChatFormatting.AQUA));
        }
        Integer storedMb = stack.get(JkeRegistries.STORED_FLUID_MB.get());
        if (storedMb != null && storedMb > 0) {
            tooltip.add(Component.literal("Tank: " + storedMb + " mB")
                    .withStyle(ChatFormatting.RED));
        }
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
