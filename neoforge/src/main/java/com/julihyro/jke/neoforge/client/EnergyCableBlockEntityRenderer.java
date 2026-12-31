package com.julihyro.jke.neoforge.client;

import com.julihyro.jke.api.cable.CableSideMode;
import com.julihyro.jke.neoforge.JulihyroKrytaEnergiMod;
import com.julihyro.jke.neoforge.block.EnergyCableBlock;
import com.julihyro.jke.neoforge.block.EnergyCableBlockEntity;
import com.julihyro.jke.neoforge.util.FaceConversion;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * Seamless renderer for Universal Energy Cables:
 * <ol>
 *   <li>Continuous translucent green energy core inside the hollow tube (omitting internal
 *       end-cap quads along connected sides so there are zero alpha seams across blocks).</li>
 *   <li>Per-arm {@code INPUT (PULL)} (cyan) and {@code OUTPUT (PUSH)} (amber) connector collars.</li>
 * </ol>
 */
public final class EnergyCableBlockEntityRenderer implements BlockEntityRenderer<EnergyCableBlockEntity> {
    private static final ResourceLocation CORE_TEX =
            ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "textures/block/energy_cable_core_glow.png");
    private static final ResourceLocation COLLAR_IN_TEX =
            ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "textures/block/energy_cable_collar_input.png");
    private static final ResourceLocation COLLAR_OUT_TEX =
            ResourceLocation.fromNamespaceAndPath(JulihyroKrytaEnergiMod.MOD_ID, "textures/block/energy_cable_collar_output.png");

    private static final float C_MIN = 5.9f / 16.0f;
    private static final float C_MAX = 10.1f / 16.0f;

    public EnergyCableBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(EnergyCableBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof EnergyCableBlock)) {
            return;
        }
        float fill = be.getSyncedFillRatio();

        // 1. Continuous smooth emerald-green energy core (hidden when empty, bright when full)
        if (fill > 0.01f) {
            float alpha = Math.min(0.95f, 0.16f + fill * 0.79f);
            float r = 0.06f + fill * 0.12f;
            float g = 0.58f + fill * 0.42f;
            float b = 0.24f + fill * 0.20f;
            int glowBlock = (int) Math.round(5 + fill * 10);
            int glowLight = LightTexture.pack(glowBlock, LightTexture.sky(packedLight));

            boolean n = EnergyCableBlock.hasArm(state, Direction.NORTH);
            boolean s = EnergyCableBlock.hasArm(state, Direction.SOUTH);
            boolean w = EnergyCableBlock.hasArm(state, Direction.WEST);
            boolean e = EnergyCableBlock.hasArm(state, Direction.EAST);
            boolean d = EnergyCableBlock.hasArm(state, Direction.DOWN);
            boolean u = EnergyCableBlock.hasArm(state, Direction.UP);

            VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(CORE_TEX));
            // Core skips faces where an arm connects so there's zero internal seam
            drawBoxMasked(poseStack, vc, C_MIN, C_MIN, C_MIN, C_MAX, C_MAX, C_MAX,
                    r, g, b, alpha, glowLight, packedOverlay, !n, !s, !w, !e, !d, !u);

            // Each arm renders only its 4 longitudinal faces — fuses seamlessly across block boundaries!
            if (n) drawBoxMasked(poseStack, vc, C_MIN, C_MIN, 0.0f, C_MAX, C_MAX, C_MIN, r, g, b, alpha, glowLight, packedOverlay, false, false, true, true, true, true);
            if (s) drawBoxMasked(poseStack, vc, C_MIN, C_MIN, C_MAX, C_MAX, C_MAX, 1.0f, r, g, b, alpha, glowLight, packedOverlay, false, false, true, true, true, true);
            if (w) drawBoxMasked(poseStack, vc, 0.0f, C_MIN, C_MIN, C_MIN, C_MAX, C_MAX, r, g, b, alpha, glowLight, packedOverlay, true, true, false, false, true, true);
            if (e) drawBoxMasked(poseStack, vc, C_MAX, C_MIN, C_MIN, 1.0f, C_MAX, C_MAX, r, g, b, alpha, glowLight, packedOverlay, true, true, false, false, true, true);
            if (d) drawBoxMasked(poseStack, vc, C_MIN, 0.0f, C_MIN, C_MAX, C_MIN, C_MAX, r, g, b, alpha, glowLight, packedOverlay, true, true, true, true, false, false);
            if (u) drawBoxMasked(poseStack, vc, C_MIN, C_MAX, C_MIN, C_MAX, 1.0f, C_MAX, r, g, b, alpha, glowLight, packedOverlay, true, true, true, true, false, false);
        }

        // 2. Per-arm INPUT (PULL) / OUTPUT (PUSH) collar rings right on the connected end
        for (Direction dir : Direction.values()) {
            if (!EnergyCableBlock.hasArm(state, dir)) {
                continue;
            }
            CableSideMode mode = be.getProcessor().getSavedMode(FaceConversion.toJkeFace(dir));
            if (mode != CableSideMode.INPUT && mode != CableSideMode.OUTPUT) {
                continue;
            }
            ResourceLocation tex = (mode == CableSideMode.INPUT) ? COLLAR_IN_TEX : COLLAR_OUT_TEX;
            VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(tex));
            float oMin = 4.2f / 16.0f;
            float oMax = 11.8f / 16.0f;
            float depth = 2.0f / 16.0f;
            switch (dir) {
                case NORTH -> drawBoxMasked(poseStack, vc, oMin, oMin, 0.0f, oMax, oMax, depth, 1f, 1f, 1f, 1f, packedLight, packedOverlay, true, true, true, true, true, true);
                case SOUTH -> drawBoxMasked(poseStack, vc, oMin, oMin, 1.0f - depth, oMax, oMax, 1.0f, 1f, 1f, 1f, 1f, packedLight, packedOverlay, true, true, true, true, true, true);
                case WEST -> drawBoxMasked(poseStack, vc, 0.0f, oMin, oMin, depth, oMax, oMax, 1f, 1f, 1f, 1f, packedLight, packedOverlay, true, true, true, true, true, true);
                case EAST -> drawBoxMasked(poseStack, vc, 1.0f - depth, oMin, oMin, 1.0f, oMax, oMax, 1f, 1f, 1f, 1f, packedLight, packedOverlay, true, true, true, true, true, true);
                case DOWN -> drawBoxMasked(poseStack, vc, oMin, 0.0f, oMin, oMax, depth, oMax, 1f, 1f, 1f, 1f, packedLight, packedOverlay, true, true, true, true, true, true);
                case UP -> drawBoxMasked(poseStack, vc, oMin, 1.0f - depth, oMin, oMax, 1.0f, oMax, 1f, 1f, 1f, 1f, packedLight, packedOverlay, true, true, true, true, true, true);
            }
        }
    }

    private static void drawBoxMasked(PoseStack poseStack, VertexConsumer vc,
                                      float x0, float y0, float z0, float x1, float y1, float z1,
                                      float r, float g, float b, float a, int light, int overlay,
                                      boolean drawN, boolean drawS, boolean drawW, boolean drawE,
                                      boolean drawD, boolean drawU) {
        Matrix4f m = poseStack.last().pose();
        if (drawN) quad(vc, m, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, light, overlay, 0, 0, -1);
        if (drawS) quad(vc, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, light, overlay, 0, 0, 1);
        if (drawW) quad(vc, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, light, overlay, -1, 0, 0);
        if (drawE) quad(vc, m, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, light, overlay, 1, 0, 0);
        if (drawD) quad(vc, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a, light, overlay, 0, -1, 0);
        if (drawU) quad(vc, m, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, a, light, overlay, 0, 1, 0);
    }

    private static void quad(VertexConsumer vc, Matrix4f m,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float r, float g, float b, float a,
                             int light, int overlay, float nx, float ny, float nz) {
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
    }
}
