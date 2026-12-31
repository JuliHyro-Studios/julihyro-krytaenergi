package com.julihyro.jke.neoforge.client;

import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.api.energy.WrenchMode;
import com.julihyro.jke.neoforge.block.CableShapes;
import com.julihyro.jke.neoforge.block.EnergyCableBlock;
import com.julihyro.jke.neoforge.block.EnergyCableBlockEntity;
import com.julihyro.jke.neoforge.item.JkeWrenchItem;
import com.julihyro.jke.neoforge.network.JkeNetwork;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Client-side input & visual helpers:
 * <ul>
 *   <li>Shift + Scroll Wheel switches {@link JkeWrenchItem} modes.</li>
 *   <li>Draws a per-part highlight outline on the exact raycasted cable segment when holding the Wrench.</li>
 * </ul>
 */
public final class JkeClientEvents {
    private JkeClientEvents() {}

    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.screen != null) return;
        if (!player.isShiftKeyDown()) return;
        if (!(player.getMainHandItem().getItem() instanceof JkeWrenchItem)) return;
        if (event.getScrollDeltaY() == 0.0) return;

        PacketDistributor.sendToServer(new JkeNetwork.CycleWrenchModePayload());
        event.setCanceled(true);
    }

    public static void onRenderHighlight(RenderHighlightEvent.Block event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) return;
        if (!(player.getMainHandItem().getItem() instanceof JkeWrenchItem wrench)) return;
        WrenchMode mode = JkeWrenchItem.getWrenchMode(player.getMainHandItem());
        if (mode.getPortType() != PortType.ENERGY) return;

        BlockHitResult hitResult = event.getTarget();
        BlockPos pos = hitResult.getBlockPos();
        if (!(mc.level.getBlockState(pos).getBlock() instanceof EnergyCableBlock)) return;
        if (!(mc.level.getBlockEntity(pos) instanceof EnergyCableBlockEntity cable)) return;

        Vec3 eye = player.getEyePosition(event.getDeltaTracker().getGameTimeDeltaPartialTick(true))
                .subtract(pos.getX(), pos.getY(), pos.getZ());
        Vec3 hit = hitResult.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        Vec3 dirVec = hit.subtract(eye).normalize().scale(6.0);
        CableShapes.HitPart part = CableShapes.raycastPart(eye, eye.add(dirVec), cable.getVisibleArmsArray(), hitResult.getDirection());

        AABB box = part.localBox().inflate(0.005);
        Vec3 cam = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        VertexConsumer vc = event.getMultiBufferSource().getBuffer(RenderType.lines());

        poseStack.pushPose();
        poseStack.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);
        LevelRenderer.renderLineBox(poseStack, vc, box, 0.22f, 0.96f, 0.56f, 0.95f);
        poseStack.popPose();
        event.setCanceled(true);
    }
}
