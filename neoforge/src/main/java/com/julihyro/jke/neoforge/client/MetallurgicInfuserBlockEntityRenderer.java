package com.julihyro.jke.neoforge.client;

import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.api.ui.JkeTheme;
import com.julihyro.jke.neoforge.block.MetallurgicInfuserBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * Code-drawn BlockEntityRenderer for JKE Metallurgic Infusers.
 * Renders 4-corner port brackets on all 6 faces:
 * - ENERGY (outer corners): Blue (INPUT) / Orange (OUTPUT)
 * - ITEM (inset corners): Green (INPUT) / Purple (OUTPUT)
 * - Supported child sub-ports under ITEM (e.g. EXTRA_1 / EXTRA_2): accent color (yellow)
 */
public final class MetallurgicInfuserBlockEntityRenderer implements BlockEntityRenderer<MetallurgicInfuserBlockEntity> {
    private static final float ENERGY_EPS = 0.005f;
    private static final float ITEM_EPS = 0.006f;
    private static final float PX = 1.0f / 16.0f;

    private static final int ITEM_INPUT_COLOR = 0xFF22C55E;
    private static final int ITEM_OUTPUT_COLOR = 0xFFA855F7;

    public MetallurgicInfuserBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public AABB getRenderBoundingBox(MetallurgicInfuserBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(0.1);
    }

    @Override
    public void render(MetallurgicInfuserBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.debugQuads());
        Matrix4f mat = poseStack.last().pose();

        for (JkeFace face : JkeFace.values()) {
            PortMode energyMode = be.getPortMode(PortType.ENERGY, face);
            if (energyMode != PortMode.DISABLED) {
                int color = energyMode == PortMode.INPUT ? JkeTheme.PORT_INPUT : JkeTheme.PORT_OUTPUT;
                drawCorners(mat, consumer, face, color, 0f, 4.0f * PX, 1.5f * PX, ENERGY_EPS);
            }

            PortType activeChild = be.getActiveChildPortType(PortType.ITEM, face);
            if (activeChild != null) {
                drawCorners(mat, consumer, face, activeChild.getAccentColorArgb(), 2.0f * PX, 3.5f * PX, 1.5f * PX, ITEM_EPS);
            } else {
                PortMode itemMode = be.getPortMode(PortType.ITEM, face);
                if (itemMode != PortMode.DISABLED) {
                    int color = itemMode == PortMode.INPUT ? ITEM_INPUT_COLOR : ITEM_OUTPUT_COLOR;
                    drawCorners(mat, consumer, face, color, 2.0f * PX, 3.0f * PX, 1.25f * PX, ITEM_EPS);
                }
            }
        }
    }

    private void drawCorners(Matrix4f mat, VertexConsumer consumer, JkeFace face,
                             int argb, float inset, float len, float t, float eps) {
        float min = inset;
        float max = 1f - inset;
        float[][] rects = {
                {min, min, min + len, min + t}, {min, min, min + t, min + len},
                {max - len, min, max, min + t}, {max - t, min, max, min + len},
                {min, max - t, min + len, max}, {min, max - len, min + t, max},
                {max - len, max - t, max, max}, {max - t, max - len, max, max}
        };
        for (float[] r : rects) {
            float u0 = r[0], v0 = r[1], u1 = r[2], v1 = r[3];
            switch (face) {
                case NORTH -> drawQuadNorth(mat, consumer, u0, v0, u1, v1, -eps, argb);
                case SOUTH -> drawQuadSouth(mat, consumer, u0, v0, u1, v1, 1f + eps, argb);
                case WEST  -> drawQuadWest(mat, consumer, u0, v0, u1, v1, -eps, argb);
                case EAST  -> drawQuadEast(mat, consumer, u0, v0, u1, v1, 1f + eps, argb);
                case UP    -> drawQuadUp(mat, consumer, u0, v0, u1, v1, 1f + eps, argb);
                case DOWN  -> drawQuadDown(mat, consumer, u0, v0, u1, v1, -eps, argb);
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
