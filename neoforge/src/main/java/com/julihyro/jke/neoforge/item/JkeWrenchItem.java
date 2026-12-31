package com.julihyro.jke.neoforge.item;

import com.julihyro.jke.api.block.IWrenchRotatable;
import com.julihyro.jke.api.energy.IPortConfigurable;
import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.api.energy.WrenchMode;
import com.julihyro.jke.neoforge.util.FaceConversion;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Multi-mode JKE Wrench powered by extensible {@link WrenchMode}:
 * <ul>
 *   <li>{@code Configurator (<PortType>)} — dynamically derived from {@link PortType#getRootTypes()}.</li>
 *   <li>{@code Rotate} (built-in) — rotates blocks implementing {@link IWrenchRotatable}.</li>
 *   <li>{@code Empty} (built-in) — intentionally performs no action to prevent misclicks.</li>
 * </ul>
 */
public final class JkeWrenchItem extends Item {
    private static final String MODE_TAG = "JkeWrenchMode";

    public JkeWrenchItem(Properties properties) {
        super(properties);
    }

    public static WrenchMode getWrenchMode(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return WrenchMode.forPortType(PortType.ENERGY);
        }
        CompoundTag tag = customData.copyTag();
        return tag.contains(MODE_TAG)
                ? WrenchMode.byId(tag.getString(MODE_TAG))
                : WrenchMode.forPortType(PortType.ENERGY);
    }

    /**
     * Returns the active root {@link PortType} when in a Configurator mode, or {@code null}
     * when in a built-in mode such as {@code Rotate} or {@code Empty}.
     */
    @Nullable
    public static PortType getMode(ItemStack stack) {
        return getWrenchMode(stack).getPortType();
    }

    public static void setWrenchMode(ItemStack stack, WrenchMode mode) {
        WrenchMode safe = mode == null ? WrenchMode.forPortType(PortType.ENERGY) : mode;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(MODE_TAG, safe.getId()));
    }

    public static WrenchMode cycleMode(ItemStack stack) {
        WrenchMode next = getWrenchMode(stack).next();
        setWrenchMode(stack, next);
        return next;
    }

    /**
     * Attempts to rotate a block that opts into {@link IWrenchRotatable} (on either the Block
     * or its BlockEntity). Respects {@link IWrenchRotatable#canWrenchRotate()} guards.
     *
     * @return {@code true} if the target opted in (whether rotation succeeded or was blocked)
     */
    public static boolean tryRotate(Level level, BlockPos pos, BlockState state, Player player) {
        BlockEntity be = level.getBlockEntity(pos);
        IWrenchRotatable rotatable = null;
        if (be instanceof IWrenchRotatable beRot) {
            rotatable = beRot;
        } else if (state.getBlock() instanceof IWrenchRotatable blockRot) {
            rotatable = blockRot;
        }
        if (rotatable == null) {
            return false;
        }
        if (!rotatable.canWrenchRotate()) {
            player.displayClientMessage(Component.literal(rotatable.getRotateDeniedReason()).withStyle(ChatFormatting.RED), true);
            return true;
        }
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            Direction current = state.getValue(HorizontalDirectionalBlock.FACING);
            JkeFace nextFace = IWrenchRotatable.rotateClockwise(FaceConversion.toJkeFace(current));
            Direction nextDir = FaceConversion.toDirection(nextFace);
            level.setBlock(pos, state.setValue(HorizontalDirectionalBlock.FACING, nextDir), Block.UPDATE_ALL);

            // Rotate all supported side ports (root + child) clockwise along with the block facing
            BlockEntity updatedBe = level.getBlockEntity(pos);
            if (updatedBe instanceof IPortConfigurable configurable) {
                JkeFace[] horizontal = new JkeFace[] { JkeFace.NORTH, JkeFace.EAST, JkeFace.SOUTH, JkeFace.WEST };
                for (PortType type : PortType.values()) {
                    if (!configurable.supportsPortType(type)) {
                        continue;
                    }
                    PortMode[] snapshot = new PortMode[horizontal.length];
                    for (int i = 0; i < horizontal.length; i++) {
                        snapshot[i] = configurable.getPortMode(type, horizontal[i]);
                    }
                    for (int i = 0; i < horizontal.length; i++) {
                        JkeFace dest = IWrenchRotatable.rotateClockwise(horizontal[i]);
                        configurable.setPortMode(type, dest, snapshot[i]);
                    }
                }
                updatedBe.setChanged();
                BlockState newState = level.getBlockState(pos);
                level.sendBlockUpdated(pos, newState, newState, Block.UPDATE_CLIENTS);
                level.updateNeighborsAt(pos, newState.getBlock());
            }

            player.displayClientMessage(
                    Component.literal("Rotated -> " + nextDir.getName().toUpperCase()).withStyle(ChatFormatting.GOLD),
                    true
            );
            return true;
        }
        return false;
    }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        WrenchMode mode = getWrenchMode(stack);
        tooltip.add(Component.literal("Mode: " + mode.getDisplayName())
                .withStyle(style -> style.withColor(TextColor.fromRgb(mode.getAccentColorArgb() & 0xFFFFFF))));
        if (mode.isEmpty()) {
            tooltip.add(Component.literal("Safe mode: right-click does nothing").withStyle(ChatFormatting.DARK_GRAY));
        } else if (mode.isRotate()) {
            tooltip.add(Component.literal("Shift + Right Click to rotate JKE/addon blocks").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal("Shift + Right Click to configure face/cable arm").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal("Shift + Scroll to switch mode").withStyle(ChatFormatting.DARK_GRAY));
    }
}
