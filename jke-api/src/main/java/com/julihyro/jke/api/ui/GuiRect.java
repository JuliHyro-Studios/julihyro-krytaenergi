package com.julihyro.jke.api.ui;

/**
 * Loader-agnostic screen-space rectangle used to report extra GUI bounds
 * (side icon tabs, armor rails, open overlays, and addon decorators) to mod viewers such as JEI.
 */
public record GuiRect(int x, int y, int width, int height) {
    public boolean isValid() {
        return width > 0 && height > 0;
    }

    public boolean contains(int px, int py) {
        return px >= x && px < x + width && py >= y && py < y + height;
    }
}
