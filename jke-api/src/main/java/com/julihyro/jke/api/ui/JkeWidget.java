package com.julihyro.jke.api.ui;

/**
 * Base contract for all JKE code-drawn UI widgets.
 */
public interface JkeWidget {
    int getX();
    int getY();
    int getWidth();
    int getHeight();

    boolean isVisible();

    void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick);

    default boolean mouseClicked(int mouseX, int mouseY, int button) {
        return false;
    }

    default boolean mouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        return false;
    }

    default boolean mouseReleased(int mouseX, int mouseY, int button) {
        return false;
    }

    default boolean mouseScrolled(int mouseX, int mouseY, double delta) {
        return false;
    }

    default boolean isHovered(int mouseX, int mouseY) {
        return isVisible()
                && mouseX >= getX() && mouseX < getX() + getWidth()
                && mouseY >= getY() && mouseY < getY() + getHeight();
    }
}
