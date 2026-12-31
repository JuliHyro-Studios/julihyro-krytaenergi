package com.julihyro.jke.api.ui;

import java.util.List;

/**
 * Loader-agnostic drawing surface for code-drawn GUIs.
 * Default methods follow classic Minecraft styling (beveled base panel, recessed slots, crisp creative-style tabs,
 * and a slot-matched recessed energy bar). Platform adapters and addons may override any drawing method.
 */
public interface JkeCanvas {
    void fillRect(int x, int y, int width, int height, int argbColor);

    void fillGradientVertical(int x, int y, int width, int height, int topColorArgb, int bottomColorArgb);

    void fillGradientHorizontal(int x, int y, int width, int height, int leftColorArgb, int rightColorArgb);

    void drawBorder(int x, int y, int width, int height, int thickness, int argbColor);

    void drawText(String text, int x, int y, int argbColor, boolean shadow);

    int getTextWidth(String text);

    int getFontHeight();

    void drawTooltip(List<String> lines, int mouseX, int mouseY);

    void pushScissor(int x, int y, int width, int height);

    void popScissor();

    default void drawCenteredText(String text, int centerX, int y, int argbColor, boolean shadow) {
        int w = getTextWidth(text);
        drawText(text, centerX - w / 2, y, argbColor, shadow);
    }

    /**
     * Draws an upgrade card icon. Platform adapters override this to render the real item texture;
     * the default fallback draws a framed swatch for headless/non-item canvases.
     */
    default void drawCardIcon(String cardId, int x, int y, int size, int fallbackColorArgb, boolean dimmed) {
        fillRect(x, y, size, size, fallbackColorArgb);
        drawBorder(x, y, size, size, 1, dimmed ? 0xFF7A7A7A : 0xFF373737);
        if (dimmed) {
            fillRect(x, y, size, size, 0x88A4A4A4);
        }
    }

    /**
     * Draws a classic Minecraft container base panel with crisp 3D bevel edges.
     */
    default void drawPanel(int x, int y, int width, int height) {
        fillRect(x + 1, y, width - 2, 1, JkeTheme.VANILLA_OUTER_BORDER);
        fillRect(x + 1, y + height - 1, width - 2, 1, JkeTheme.VANILLA_OUTER_BORDER);
        fillRect(x, y + 1, 1, height - 2, JkeTheme.VANILLA_OUTER_BORDER);
        fillRect(x + width - 1, y + 1, 1, height - 2, JkeTheme.VANILLA_OUTER_BORDER);

        fillRect(x + 1, y + 1, width - 2, height - 2, JkeTheme.VANILLA_BG);

        fillRect(x + 1, y + 1, width - 3, 2, JkeTheme.VANILLA_HIGHLIGHT);
        fillRect(x + 1, y + 1, 2, height - 3, JkeTheme.VANILLA_HIGHLIGHT);

        fillRect(x + 2, y + height - 3, width - 3, 2, JkeTheme.VANILLA_SHADOW);
        fillRect(x + width - 3, y + 2, 2, height - 3, JkeTheme.VANILLA_SHADOW);

        fillRect(x + width - 3, y + 1, 2, 2, JkeTheme.VANILLA_BG);
        fillRect(x + 1, y + height - 3, 2, 2, JkeTheme.VANILLA_BG);
    }

    /**
     * Draws a clean recessed inner container box matching vanilla slot bevel logic.
     */
    default void drawInnerPanel(int x, int y, int width, int height) {
        drawRecessedBevel(x, y, width, height, 0xFFBCBCBC);
    }

    /**
     * Draws a recessed 3D beveled frame (exact language of Minecraft's container/slot.png).
     */
    default void drawRecessedBevel(int x, int y, int width, int height, int interiorColorArgb) {
        fillRect(x, y, width, height, interiorColorArgb);
        fillRect(x, y, width - 1, 1, JkeTheme.VANILLA_SLOT_SHADOW);
        fillRect(x, y, 1, height - 1, JkeTheme.VANILLA_SLOT_SHADOW);
        fillRect(x + 1, y + height - 1, width - 1, 1, JkeTheme.VANILLA_HIGHLIGHT);
        fillRect(x + width - 1, y + 1, 1, height - 1, JkeTheme.VANILLA_HIGHLIGHT);
        fillRect(x + width - 1, y, 1, 1, JkeTheme.VANILLA_SLOT_CORNER);
        fillRect(x, y + height - 1, 1, 1, JkeTheme.VANILLA_SLOT_CORNER);
    }

    /**
     * Draws a horizontal energy progress bar framed with a recessed slot-matched bevel and gold/brass fill.
     */
    default void drawEnergyBarHorizontal(int x, int y, int width, int height, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        drawRecessedBevel(x, y, width, height, JkeTheme.BAR_BG);

        int innerX = x + 1;
        int innerY = y + 1;
        int innerW = Math.max(0, width - 2);
        int innerH = Math.max(0, height - 2);

        int fillW = (int) Math.round(innerW * clamped);
        if (fillW > 0 && innerH > 0) {
            fillGradientVertical(innerX, innerY, fillW, innerH, JkeTheme.BAR_END, JkeTheme.BAR_START);
            fillRect(innerX, innerY, fillW, 1, JkeTheme.BAR_GLOSS);
        }

        if (innerW >= 16 && innerH > 0) {
            for (int q = 1; q <= 3; q++) {
                int tx = innerX + (innerW * q) / 4;
                fillRect(tx, innerY, 1, innerH, JkeTheme.BAR_TICK);
            }
        }
    }

    /**
     * Draws a vertical energy progress bar framed with a recessed slot-matched bevel and gold/brass fill.
     */
    default void drawEnergyBarVertical(int x, int y, int width, int height, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        drawRecessedBevel(x, y, width, height, JkeTheme.BAR_BG);

        int innerX = x + 1;
        int innerY = y + 1;
        int innerW = Math.max(0, width - 2);
        int innerH = Math.max(0, height - 2);

        int fillH = (int) Math.round(innerH * clamped);
        if (fillH > 0 && innerW > 0) {
            int fy = innerY + (innerH - fillH);
            fillGradientVertical(innerX, fy, innerW, fillH, JkeTheme.BAR_END, JkeTheme.BAR_START);
            fillRect(innerX, fy, innerW, 1, JkeTheme.BAR_GLOSS);
        }

        if (innerH >= 16 && innerW > 0) {
            for (int q = 1; q <= 3; q++) {
                int ty = innerY + (innerH * q) / 4;
                fillRect(innerX, ty, innerW, 1, JkeTheme.BAR_TICK);
            }
        }
    }

    /**
     * Draws an 18x18 inventory slot frame. Platform adapters override this to draw vanilla's container/slot sprite.
     */
    default void drawSlotFrame(int x, int y) {
        drawRecessedBevel(x, y, 18, 18, JkeTheme.VANILLA_SLOT_BG);
    }

    /**
     * Draws a PNG icon texture (e.g. {@code "jke:textures/gui/icons/side_config.png"}).
     * Platform adapters override this to render the texture directly; headless canvases safely no-op.
     */
    default void drawIcon(String texturePath, int x, int y, int width, int height) {
        // No-op fallback for headless/test canvases
    }

    /**
     * Draws the shared 18x18 slot base texture with a semantic border tint and optional silhouette icon.
     */
    default void drawColoredSlot(int x, int y, SlotRole role) {
        drawColoredSlot(x, y, role, role != null ? role.getIconTexture() : null);
    }

    /**
     * Draws the shared 18x18 slot base texture with a semantic border tint and explicit icon override.
     */
    default void drawColoredSlot(int x, int y, SlotRole role, String iconTextureOverride) {
        drawSlotFrame(x, y);
        if (role != null && role.hasColoredBorder()) {
            drawBorder(x, y, 18, 18, 1, role.getBorderColorArgb());
        }
        if (iconTextureOverride != null && !iconTextureOverride.isEmpty()) {
            drawIcon(iconTextureOverride, x + 1, y + 1, 16, 16);
        }
    }

    /**
     * Draws a classic Minecraft button. Platform adapters override this to draw vanilla's widget/button sprites.
     */
    default void drawButton(int x, int y, int width, int height, boolean active, boolean hovered) {
        if (active) {
            fillRect(x, y, width, height, JkeTheme.VANILLA_OUTER_BORDER);
            fillRect(x + 1, y + 1, width - 2, height - 2, JkeTheme.BUTTON_ACTIVE);
            fillRect(x + 1, y + 1, width - 3, 1, JkeTheme.ACCENT_GOLD);
            fillRect(x + 1, y + 1, 1, height - 3, JkeTheme.ACCENT_GOLD);
            fillRect(x + 2, y + height - 2, width - 3, 1, JkeTheme.VANILLA_SHADOW);
            fillRect(x + width - 2, y + 2, 1, height - 3, JkeTheme.VANILLA_SHADOW);
        } else {
            int bg = hovered ? JkeTheme.BUTTON_HOVER : JkeTheme.BUTTON_BG;
            fillRect(x, y, width, height, JkeTheme.VANILLA_OUTER_BORDER);
            fillRect(x + 1, y + 1, width - 2, height - 2, bg);
            fillRect(x + 1, y + 1, width - 3, 1, JkeTheme.VANILLA_HIGHLIGHT);
            fillRect(x + 1, y + 1, 1, height - 3, JkeTheme.VANILLA_HIGHLIGHT);
            fillRect(x + 2, y + height - 2, width - 3, 1, JkeTheme.VANILLA_SHADOW);
            fillRect(x + width - 2, y + 2, 1, height - 3, JkeTheme.VANILLA_SHADOW);
        }
    }

    /**
     * Draws a razor-sharp 1px beveled Creative-style top tab with zero stretched borders.
     */
    default void drawTab(int x, int y, int width, int height, int index, int totalCount, boolean active, boolean hovered) {
        if (active) {
            fillRect(x + 1, y + 1, width - 2, height + 3, JkeTheme.VANILLA_BG);

            fillRect(x + 2, y, width - 4, 1, JkeTheme.VANILLA_OUTER_BORDER);
            fillRect(x + 1, y + 1, 1, 1, JkeTheme.VANILLA_OUTER_BORDER);
            fillRect(x + width - 2, y + 1, 1, 1, JkeTheme.VANILLA_OUTER_BORDER);
            fillRect(x, y + 2, 1, height, JkeTheme.VANILLA_OUTER_BORDER);
            fillRect(x + width - 1, y + 2, 1, height, JkeTheme.VANILLA_OUTER_BORDER);

            fillRect(x + 2, y + 1, width - 4, 1, JkeTheme.VANILLA_HIGHLIGHT);
            fillRect(x + 1, y + 2, 1, height, JkeTheme.VANILLA_HIGHLIGHT);

            fillRect(x + width - 2, y + 2, 1, height, JkeTheme.VANILLA_SHADOW);
            fillRect(x + 2, y + 2, width - 4, 2, JkeTheme.BAR_MID);
        } else {
            int top = y + 3;
            int h = height - 3;
            int bg = hovered ? 0xFFB4B4B4 : 0xFF9C9C9C;

            fillRect(x + 1, top + 1, width - 2, h - 1, bg);

            fillRect(x + 2, top, width - 4, 1, JkeTheme.VANILLA_OUTER_BORDER);
            fillRect(x + 1, top + 1, 1, 1, JkeTheme.VANILLA_OUTER_BORDER);
            fillRect(x + width - 2, top + 1, 1, 1, JkeTheme.VANILLA_OUTER_BORDER);
            fillRect(x, top + 2, 1, h - 2, JkeTheme.VANILLA_OUTER_BORDER);
            fillRect(x + width - 1, top + 2, 1, h - 2, JkeTheme.VANILLA_OUTER_BORDER);

            fillRect(x + 2, top + 1, width - 4, 1, hovered ? 0xFFE2E2E2 : 0xFFC2C2C2);
            fillRect(x + 1, top + 2, 1, h - 2, hovered ? 0xFFDADADA : 0xFFB8B8B8);

            fillRect(x + width - 2, top + 2, 1, h - 2, 0xFF6B6B6B);
        }
    }

    /**
     * Draws a crisp downward-pointing progress arrow matching vanilla container styling.
     */
    default void drawProgressArrowDown(int x, int y, int width, int height, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        int shaftW = Math.max(4, width / 2);
        int shaftX = x + (width - shaftW) / 2;
        int headH = Math.max(5, height / 2);
        int shaftH = Math.max(2, height - headH);

        // Background track
        fillRect(shaftX, y, shaftW, shaftH, 0xFF8B8B8B);
        for (int row = 0; row < headH; row++) {
            int rowW = Math.max(2, width - (row * width) / headH);
            int rx = x + (width - rowW) / 2;
            fillRect(rx, y + shaftH + row, rowW, 1, 0xFF8B8B8B);
        }

        // Gold filled progress from top down
        int fillH = (int) Math.round(height * clamped);
        if (fillH <= 0) return;

        int filledShaft = Math.min(fillH, shaftH);
        if (filledShaft > 0) {
            fillGradientVertical(shaftX, y, shaftW, filledShaft, JkeTheme.BAR_END, JkeTheme.BAR_MID);
        }
        int filledHead = Math.max(0, fillH - shaftH);
        for (int row = 0; row < filledHead && row < headH; row++) {
            int rowW = Math.max(2, width - (row * width) / headH);
            int rx = x + (width - rowW) / 2;
            fillRect(rx, y + shaftH + row, rowW, 1, JkeTheme.BAR_START);
        }
    }
}
