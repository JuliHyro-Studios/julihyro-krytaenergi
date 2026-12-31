package com.julihyro.jke.neoforge.item;

import com.julihyro.jke.api.energy.JkeUnits;
import com.julihyro.jke.api.machine.IMachineTier;
import com.julihyro.jke.neoforge.block.MetallurgicInfuserBlock;
import com.julihyro.jke.neoforge.registry.JkeRegistries;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * BlockItem for JKE Metallurgic Infusers displaying persisted FE buffer and installed upgrade cards.
 */
public final class MachineBlockItem extends BlockItem {
    private final IMachineTier tier;

    public MachineBlockItem(MetallurgicInfuserBlock block, Properties properties) {
        super(block, properties);
        this.tier = block.getTier();
    }

    public IMachineTier getTier() {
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
