package com.julihyro.jke.neoforge.item;

import com.julihyro.jke.api.cable.ICableTier;
import com.julihyro.jke.neoforge.block.EnergyCableBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * BlockItem for JKE Universal Energy Cables displaying tier throughput and per-segment buffer.
 */
public final class EnergyCableBlockItem extends BlockItem {
    public EnergyCableBlockItem(EnergyCableBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!(getBlock() instanceof EnergyCableBlock cb)) {
            return;
        }
        ICableTier tier = cb.getTier();
        tooltip.add(Component.literal("Tier: " + tier.getDisplayName())
                .withStyle(style -> style.withColor(TextColor.fromRgb(tier.getAccentColorArgb() & 0xFFFFFF))));
        tooltip.add(Component.literal("Transfer: " + String.format("%,d", tier.getTransferRatePerTick()) + " FE/t")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Buffer: " + String.format("%,d", tier.getBufferCapacity()) + " FE / segment")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
