package com.julihyro.jke.api.ui;

import java.util.List;
import java.util.function.Supplier;

/**
 * Extension hook allowing addon developers to inject custom flush side tabs,
 * widgets, or overlays directly into JKE screens (or their own screens)
 * without copying or replacing the original GUI code.
 */
public interface OverlayDecorator {
    enum RailSide { LEFT, RIGHT, BOTTOM_RIGHT }

    /**
     * Descriptor for an injected flush square icon tab.
     */
    record SideTabSpec(
            String id,
            RailSide side,
            IconRenderer iconRenderer,
            Supplier<List<String>> tooltipSupplier,
            Runnable onClick,
            Supplier<Integer> accentColorSupplier
    ) {
        @FunctionalInterface
        public interface IconRenderer {
            void render(JkeCanvas canvas, int x, int y, int size, boolean hovered);
        }
    }

    /**
     * Optional extra flush icon tabs injected onto the left or right edge of the GUI panel.
     */
    default List<SideTabSpec> getExtraSideTabs(int panelLeft, int panelTop, int panelWidth, int panelHeight) {
        return List.of();
    }

    /**
     * Optional custom rendering drawn after the base screen content.
     */
    default void renderExtra(JkeCanvas canvas, int panelLeft, int panelTop, int mouseX, int mouseY, float partialTick) {}

    /**
     * Optional mouse click handler for custom injected elements.
     *
     * @return {@code true} if the click was consumed.
     */
    default boolean mouseClickedExtra(int mouseX, int mouseY, int button) {
        return false;
    }
}
