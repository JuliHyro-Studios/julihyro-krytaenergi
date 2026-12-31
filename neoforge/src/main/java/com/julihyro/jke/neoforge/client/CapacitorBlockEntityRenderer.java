package com.julihyro.jke.neoforge.client;

import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.api.ui.JkeTheme;
import com.julihyro.jke.common.render.ProgressBarLayout;
import com.julihyro.jke.neoforge.block.CapacitorBlockEntity;
import com.julihyro.jke.neoforge.util.FaceConversion;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * Code-drawn BlockEntityRenderer for JKE Capacitors (world-space coordinates relative to block/controller):
 * - Zero BlockState explosion: draws 4 blue corners (INPUT) / 4 orange corners (OUTPUT) on exposed configured faces.
 * - Single Capacitor: draws progress bar on every enabled horizontal face (cut when that face is a port).
 * - Multiblock: controller draws a tall vertical progress bar flush on each enabled outer side face
 *   (straddling the center seam 2px each side on even widths). Port corners render cleanly on top via Z-offset.
 */
public final class CapacitorBlockEntityRenderer implements BlockEntityRenderer<CapacitorBlockEntity> {
    private static final float BAR_EPS = 0.002f;
    private static final float FILL_EPS = 0.003f;
    private static final float PORT_EPS = 0.005f;
    private static final float PX = 1.0f / 16.0f;

    public CapacitorBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public AABB getRenderBoundingBox(CapacitorBlockEntity be) {
        BlockPos pos = be.getBlockPos();
        if (be.isClientFormed() && be.isClientIsController()) {
            return new AABB(
                    pos.getX() - 0.1, pos.getY() - 0.1, pos.getZ() - 0.1,
                    pos.getX() + be.getClientBoundsWidth() + 0.1,
                    pos.getY() + be.getClientBoundsHeight() + 0.1,
                    pos.getZ() + be.getClientBoundsDepth() + 0.1
            );
        }
        return new AABB(pos).inflate(0.1);
    }

    @Override
    public void render(CapacitorBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.debugQuads());
        Matrix4f mat = poseStack.last().pose();
        double ratio = be.getClientCapacityFe() <= 0
                ? 0.0
                : Math.min(1.0, (double) be.getClientStoredFe() / be.getClientCapacityFe());

        // 1. Draw 4 corner brackets on any face with effective INPUT (blue) or OUTPUT (orange)
        for (JkeFace face : JkeFace.values()) {
            PortMode mode = be.getEffectivePortMode(face);
            if (mode == PortMode.DISABLED) continue;
            int color = mode == PortMode.INPUT ? JkeTheme.PORT_INPUT : JkeTheme.PORT_OUTPUT;
            drawPortCorners(mat, consumer, face, color);
        }

        // 2. Single capacitor: draw progress bar on ALL enabled horizontal faces (cut when face is a port)
        if (!be.isClientFormed()) {
            for (JkeFace face : JkeFace.HORIZONTALS) {
                if (!be.getClientProgressConfig().isEnabled(face)) continue;
                ProgressBarLayout.BarRect rect = ProgressBarLayout.computeSingleBar(be.getEffectivePortMode(face));
                if (rect != null) {
                    drawFaceBar(mat, consumer, face, 1, 1, 1, rect, ratio);
                }
            }
            return;
        }

        // 3. Multiblock: controller draws tall vertical bar flush on each enabled outer horizontal face
        if (!be.isClientIsController()) return;
        int w = be.getClientBoundsWidth();
        int d = be.getClientBoundsDepth();
        int h = be.getClientBoundsHeight();

        for (JkeFace face : JkeFace.HORIZONTALS) {
            if (!be.getClientProgressConfig().isEnabled(face)) continue;
            int span = (face == JkeFace.NORTH || face == JkeFace.SOUTH) ? w : d;
            ProgressBarLayout.BarRect rect = ProgressBarLayout.computeMultiblockBar(span, h);
            drawFaceBar(mat, consumer, face, w, d, h, rect, ratio);
        }
    }

    private void drawFaceBar(Matrix4f mat, VertexConsumer consumer, JkeFace face,
                             int w, int d, int h, ProgressBarLayout.BarRect rect, double ratio) {
        float pad = 0.5f * PX;
        float fillInnerH = Math.max(0f, (rect.vMax() - rect.vMin()) - pad * 2f);
        float fillY0 = rect.vMin() + pad;
        float fillY1 = fillY0 + fillInnerH * (float) ratio;

        switch (face) {
            case NORTH -> {
                float zBg = -BAR_EPS;
                float zFg = -FILL_EPS;
                drawQuadNorth(mat, consumer, rect.uMin(), rect.vMin(), rect.uMax(), rect.vMax(), zBg, JkeTheme.BAR_BG);
                if (ratio > 0.0) {
                    drawQuadNorth(mat, consumer, rect.uMin() + pad, fillY0, rect.uMax() - pad, fillY1, zFg, JkeTheme.ACCENT_GOLD);
                }
            }
            case SOUTH -> {
                float zBg = d + BAR_EPS;
                float zFg = d + FILL_EPS;
                drawQuadSouth(mat, consumer, rect.uMin(), rect.vMin(), rect.uMax(), rect.vMax(), zBg, JkeTheme.BAR_BG);
                if (ratio > 0.0) {
                    drawQuadSouth(mat, consumer, rect.uMin() + pad, fillY0, rect.uMax() - pad, fillY1, zFg, JkeTheme.ACCENT_GOLD);
                }
            }
            case WEST -> {
                float xBg = -BAR_EPS;
                float xFg = -FILL_EPS;
                drawQuadWest(mat, consumer, rect.uMin(), rect.vMin(), rect.uMax(), rect.vMax(), xBg, JkeTheme.BAR_BG);
                if (ratio > 0.0) {
                    drawQuadWest(mat, consumer, rect.uMin() + pad, fillY0, rect.uMax() - pad, fillY1, xFg, JkeTheme.ACCENT_GOLD);
                }
            }
            case EAST -> {
                float xBg = w + BAR_EPS;
                float xFg = w + FILL_EPS;
                drawQuadEast(mat, consumer, rect.uMin(), rect.vMin(), rect.uMax(), rect.vMax(), xBg, JkeTheme.BAR_BG);
                if (ratio > 0.0) {
                    drawQuadEast(mat, consumer, rect.uMin() + pad, fillY0, rect.uMax() - pad, fillY1, xFg, JkeTheme.ACCENT_GOLD);
                }
            }
            default -> {}
        }
    }

    private void drawPortCorners(Matrix4f mat, VertexConsumer consumer, JkeFace face, int argb) {
        float len = 4.0f * PX;
        float t = 1.5f * PX;
        // 8 small rectangles forming the 4 L-shaped corners around a 1x1 face
        float[][] rects = {
                {0f, 0f, len, t},           {0f, 0f, t, len},
                {1f - len, 0f, 1f, t},      {1f - t, 0f, 1f, len},
                {0f, 1f - t, len, 1f},      {0f, 1f - len, t, 1f},
                {1f - len, 1f - t, 1f, 1f}, {1f - t, 1f - len, 1f, 1f}
        };
        for (float[] r : rects) {
            float u0 = r[0], v0 = r[1], u1 = r[2], v1 = r[3];
            switch (face) {
                case NORTH -> drawQuadNorth(mat, consumer, u0, v0, u1, v1, -PORT_EPS, argb);
                case SOUTH -> drawQuadSouth(mat, consumer, u0, v0, u1, v1, 1f + PORT_EPS, argb);
                case WEST  -> drawQuadWest(mat, consumer, u0, v0, u1, v1, -PORT_EPS, argb);
                case EAST  -> drawQuadEast(mat, consumer, u0, v0, u1, v1, 1f + PORT_EPS, argb);
                case UP    -> drawQuadUp(mat, consumer, u0, v0, u1, v1, 1f + PORT_EPS, argb);
                case DOWN  -> drawQuadDown(mat, consumer, u0, v0, u1, v1, -PORT_EPS, argb);
            }
        }
    }

    private void drawQuadNorth(Matrix4f mat, VertexConsumer c, float x0, float y0, float x1, float y1, float z, int argb) {
        put(c, mat, x1, y0, z, argb);
        put(c, mat, x0, y0, z, argb);
        put(c, mat, x0, y1, z, argb);
        put(c, mat, x1, y1, z, argb);
    }

    private void drawQuadSouth(Matrix4f mat, VertexConsumer c, float x0, float y0, float x1, float y1, float z, int argb) {
        put(c, mat, x0, y0, z, argb);
        put(c, mat, x1, y0, z, argb);
        put(c, mat, x1, y1, z, argb);
        put(c, mat, x0, y1, z, argb);
    }

    private void drawQuadWest(Matrix4f mat, VertexConsumer c, float z0, float y0, float z1, float y1, float x, int argb) {
        put(c, mat, x, y0, z0, argb);
        put(c, mat, x, y0, z1, argb);
        put(c, mat, x, y1, z1, argb);
        put(c, mat, x, y1, z0, argb);
    }

    private void drawQuadEast(Matrix4f mat, VertexConsumer c, float z0, float y0, float z1, float y1, float x, int argb) {
        put(c, mat, x, y0, z1, argb);
        put(c, mat, x, y0, z0, argb);
        put(c, mat, x, y1, z0, argb);
        put(c, mat, x, y1, z1, argb);
    }

    private void drawQuadUp(Matrix4f mat, VertexConsumer c, float x0, float z0, float x1, float z1, float y, int argb) {
        put(c, mat, x0, y, z1, argb);
        put(c, mat, x1, y, z1, argb);
        put(c, mat, x1, y, z0, argb);
        put(c, mat, x0, y, z0, argb);
    }

    private void drawQuadDown(Matrix4f mat, VertexConsumer c, float x0, float z0, float x1, float z1, float y, int argb) {
        put(c, mat, x0, y, z0, argb);
        put(c, mat, x1, y, z0, argb);
        put(c, mat, x1, y, z1, argb);
        put(c, mat, x0, y, z1, argb);
    }

    private void put(VertexConsumer c, Matrix4f mat, float x, float y, float z, int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        c.addVertex(mat, x, y, z).setColor(r, g, b, a);
    }
}
