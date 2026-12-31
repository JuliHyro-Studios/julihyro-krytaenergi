package com.julihyro.jke.common.render;

import com.julihyro.jke.api.energy.PortMode;

/**
 * Pure geometry calculator for code-drawn progress bars on Single and Multiblock Capacitor faces.
 * Coordinates are in block-space units (1.0 = 16 pixels).
 */
public final class ProgressBarLayout {
    public static final float PIXEL = 1.0f / 16.0f;

    public record BarRect(float uMin, float uMax, float vMin, float vMax) {}

    private ProgressBarLayout() {}

    /**
     * Single Capacitor front-face progress bar.
     * Hidden/cut automatically when the face is turned into an INPUT or OUTPUT port.
     */
    public static BarRect computeSingleBar(PortMode effectivePortMode) {
        if (effectivePortMode != PortMode.DISABLED) {
            return null;
        }
        return new BarRect(6.0f * PIXEL, 10.0f * PIXEL, 2.0f * PIXEL, 14.0f * PIXEL);
    }

    /**
     * Multiblock long vertical progress bar spanning from bottom to top of a side face.
     * - Odd face width (e.g. 3): centered cleanly on the middle column.
     * - Even face width (e.g. 2, 4): straddles the center seam by 2 pixels on each side (total 4 px wide).
     */
    public static BarRect computeMultiblockBar(int faceWidthBlocks, int heightBlocks) {
        float totalU = Math.max(1, faceWidthBlocks);
        float centerU = totalU * 0.5f;
        float halfWidth;
        if (faceWidthBlocks % 2 == 0) {
            // Even width: spread 2 px on each side of the center seam
            halfWidth = 2.0f * PIXEL;
        } else {
            // Odd width: centered bar 4 px wide (2 px either side of center)
            halfWidth = 2.0f * PIXEL;
        }
        float vMargin = 2.0f * PIXEL;
        float vMax = Math.max(vMargin + PIXEL, heightBlocks - vMargin);
        return new BarRect(centerU - halfWidth, centerU + halfWidth, vMargin, vMax);
    }
}
