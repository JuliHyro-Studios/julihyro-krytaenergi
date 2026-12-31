package com.julihyro.jke.common.ui;

import com.julihyro.jke.api.energy.JkeUnits;
import com.julihyro.jke.api.machine.RedstoneMode;
import com.julihyro.jke.api.security.SecurityMode;
import com.julihyro.jke.api.ui.GuiRect;
import com.julihyro.jke.api.ui.JkeCanvas;
import com.julihyro.jke.api.ui.JkeTheme;
import com.julihyro.jke.api.ui.OverlayDecorator;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Mekanism-style flush square icon tab rail glued directly to the left and right edges
 * of a GUI panel (no gap, open seam on the joining side).
 *
 * <p>All built-in tabs use crisp language-agnostic pixel icons with full tooltips on hover:
 * <ul>
 *   <li>Left rail: Side Config (face grid icon) + addon decorators.</li>
 *   <li>Right rail (top): Upgrades (up arrow icon), Security (padlock icon) + addon decorators.</li>
 *   <li>Right rail (bottom): Power State switch ({@code 1 / 0} toggle icon).</li>
 * </ul>
 */
public final class SideTabRail {
    public static final int TAB_SIZE = 22;
    public static final int TAB_GAP = 2;

    private final int panelLeft;
    private final int panelTop;
    private final int panelWidth;
    private final int panelHeight;

    private final List<TabEntry> leftTabs = new ArrayList<>();
    private final List<TabEntry> rightTopTabs = new ArrayList<>();
    private final List<TabEntry> rightBottomTabs = new ArrayList<>();

    private record TabEntry(
            String id,
            BooleanSupplier visibleSupplier,
            OverlayDecorator.SideTabSpec.IconRenderer iconRenderer,
            Supplier<List<String>> tooltipSupplier,
            Runnable onClick,
            Supplier<Integer> accentColorSupplier
    ) {}

    public SideTabRail(int panelLeft, int panelTop, int panelWidth, int panelHeight) {
        this.panelLeft = panelLeft;
        this.panelTop = panelTop;
        this.panelWidth = panelWidth;
        this.panelHeight = panelHeight;
    }

    public SideTabRail addLeft(
            String id,
            BooleanSupplier visibleSupplier,
            OverlayDecorator.SideTabSpec.IconRenderer icon,
            Supplier<List<String>> tooltipSupplier,
            Runnable onClick,
            Supplier<Integer> accentColorSupplier
    ) {
        leftTabs.add(new TabEntry(id, visibleSupplier, icon, tooltipSupplier, onClick, accentColorSupplier));
        return this;
    }

    public SideTabRail addRight(
            String id,
            BooleanSupplier visibleSupplier,
            OverlayDecorator.SideTabSpec.IconRenderer icon,
            Supplier<List<String>> tooltipSupplier,
            Runnable onClick,
            Supplier<Integer> accentColorSupplier
    ) {
        rightTopTabs.add(new TabEntry(id, visibleSupplier, icon, tooltipSupplier, onClick, accentColorSupplier));
        return this;
    }

    public SideTabRail setBottomRight(
            String id,
            OverlayDecorator.SideTabSpec.IconRenderer icon,
            Supplier<List<String>> tooltipSupplier,
            Runnable onClick,
            Supplier<Integer> accentColorSupplier
    ) {
        this.rightBottomTabs.clear();
        this.rightBottomTabs.add(new TabEntry(id, () -> true, icon, tooltipSupplier, onClick, accentColorSupplier));
        return this;
    }

    public SideTabRail addBottomRight(
            String id,
            OverlayDecorator.SideTabSpec.IconRenderer icon,
            Supplier<List<String>> tooltipSupplier,
            Runnable onClick,
            Supplier<Integer> accentColorSupplier
    ) {
        this.rightBottomTabs.add(new TabEntry(id, () -> true, icon, tooltipSupplier, onClick, accentColorSupplier));
        return this;
    }

    public SideTabRail applyDecorators(List<OverlayDecorator> decorators) {
        if (decorators == null) return this;
        for (OverlayDecorator dec : decorators) {
            for (OverlayDecorator.SideTabSpec spec : dec.getExtraSideTabs(panelLeft, panelTop, panelWidth, panelHeight)) {
                TabEntry entry = new TabEntry(
                        spec.id(),
                        () -> true,
                        spec.iconRenderer(),
                        spec.tooltipSupplier(),
                        spec.onClick(),
                        spec.accentColorSupplier()
                );
                switch (spec.side()) {
                    case LEFT -> leftTabs.add(entry);
                    case BOTTOM_RIGHT -> rightBottomTabs.add(entry);
                    default -> rightTopTabs.add(entry);
                }
            }
        }
        return this;
    }

    /**
     * Returns screen-space bounding rectangles for all currently visible tabs
     * (left rail, right rail, bottom-right power tab, and addon decorator tabs).
     * Used by JEI's {@code IGuiContainerHandler#getGuiExtraAreas} so JEI never overlaps tabs.
     */
    public List<GuiRect> getExtraGuiBounds() {
        List<GuiRect> rects = new ArrayList<>();
        int ly = panelTop + 8;
        for (TabEntry t : leftTabs) {
            if (!t.visibleSupplier.getAsBoolean()) continue;
            rects.add(new GuiRect(panelLeft - TAB_SIZE + 1, ly, TAB_SIZE, TAB_SIZE));
            ly += TAB_SIZE + TAB_GAP;
        }
        int ry = panelTop + 8;
        for (TabEntry t : rightTopTabs) {
            if (!t.visibleSupplier.getAsBoolean()) continue;
            rects.add(new GuiRect(panelLeft + panelWidth - 1, ry, TAB_SIZE, TAB_SIZE));
            ry += TAB_SIZE + TAB_GAP;
        }
        int rby = panelTop + panelHeight - TAB_SIZE - 8;
        for (TabEntry t : rightBottomTabs) {
            if (!t.visibleSupplier.getAsBoolean()) continue;
            rects.add(new GuiRect(panelLeft + panelWidth - 1, rby, TAB_SIZE, TAB_SIZE));
            rby -= (TAB_SIZE + TAB_GAP);
        }
        return rects;
    }

    public void render(JkeCanvas canvas, int mouseX, int mouseY) {
        List<String> hoveredTooltip = null;

        // Left rail (flush to panelLeft)
        int ly = panelTop + 8;
        for (TabEntry t : leftTabs) {
            if (!t.visibleSupplier.getAsBoolean()) continue;
            int tx = panelLeft - TAB_SIZE + 1;
            boolean hovered = inside(mouseX, mouseY, tx, ly, TAB_SIZE, TAB_SIZE);
            drawFlushTab(canvas, tx, ly, TAB_SIZE, true, hovered, t.accentColorSupplier.get());
            t.iconRenderer.render(canvas, tx + 3, ly + 3, TAB_SIZE - 6, hovered);
            if (hovered && t.tooltipSupplier != null) hoveredTooltip = t.tooltipSupplier.get();
            ly += TAB_SIZE + TAB_GAP;
        }

        // Right top rail (flush to panelLeft + panelWidth)
        int ry = panelTop + 8;
        for (TabEntry t : rightTopTabs) {
            if (!t.visibleSupplier.getAsBoolean()) continue;
            int tx = panelLeft + panelWidth - 1;
            boolean hovered = inside(mouseX, mouseY, tx, ry, TAB_SIZE, TAB_SIZE);
            drawFlushTab(canvas, tx, ry, TAB_SIZE, false, hovered, t.accentColorSupplier.get());
            t.iconRenderer.render(canvas, tx + 3, ry + 3, TAB_SIZE - 6, hovered);
            if (hovered && t.tooltipSupplier != null) hoveredTooltip = t.tooltipSupplier.get();
            ry += TAB_SIZE + TAB_GAP;
        }

        // Bottom-right tabs stacked upward from bottom edge (flush)
        int rby = panelTop + panelHeight - TAB_SIZE - 8;
        for (TabEntry t : rightBottomTabs) {
            if (!t.visibleSupplier.getAsBoolean()) continue;
            int tx = panelLeft + panelWidth - 1;
            boolean hovered = inside(mouseX, mouseY, tx, rby, TAB_SIZE, TAB_SIZE);
            drawFlushTab(canvas, tx, rby, TAB_SIZE, false, hovered, t.accentColorSupplier.get());
            t.iconRenderer.render(canvas, tx + 3, rby + 3, TAB_SIZE - 6, hovered);
            if (hovered && t.tooltipSupplier != null) hoveredTooltip = t.tooltipSupplier.get();
            rby -= (TAB_SIZE + TAB_GAP);
        }

        if (hoveredTooltip != null && !hoveredTooltip.isEmpty()) {
            canvas.drawTooltip(hoveredTooltip, mouseX, mouseY);
        }
    }

    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0) return false;

        int ly = panelTop + 8;
        for (TabEntry t : leftTabs) {
            if (!t.visibleSupplier.getAsBoolean()) continue;
            int tx = panelLeft - TAB_SIZE + 1;
            if (inside(mouseX, mouseY, tx, ly, TAB_SIZE, TAB_SIZE)) {
                t.onClick.run();
                return true;
            }
            ly += TAB_SIZE + TAB_GAP;
        }

        int ry = panelTop + 8;
        for (TabEntry t : rightTopTabs) {
            if (!t.visibleSupplier.getAsBoolean()) continue;
            int tx = panelLeft + panelWidth - 1;
            if (inside(mouseX, mouseY, tx, ry, TAB_SIZE, TAB_SIZE)) {
                t.onClick.run();
                return true;
            }
            ry += TAB_SIZE + TAB_GAP;
        }

        int rby = panelTop + panelHeight - TAB_SIZE - 8;
        for (TabEntry t : rightBottomTabs) {
            if (!t.visibleSupplier.getAsBoolean()) continue;
            int tx = panelLeft + panelWidth - 1;
            if (inside(mouseX, mouseY, tx, rby, TAB_SIZE, TAB_SIZE)) {
                t.onClick.run();
                return true;
            }
            rby -= (TAB_SIZE + TAB_GAP);
        }
        return false;
    }

    /** Draws the icon for any registered {@link JkeUnits.EnergyUnitDefinition} inside a side rail tab. */
    public static void drawEnergyUnitIcon(JkeCanvas c, int x, int y, int size, JkeUnits.EnergyUnitDefinition unit, boolean hovered) {
        c.drawIcon(unit.iconTexture(), x, y, size, size);
    }

    /** Backwards-compatible overload for built-in {@link JkeUnits.EnergyDisplayUnit}. */
    public static void drawEnergyUnitIcon(JkeCanvas c, int x, int y, int size, JkeUnits.EnergyDisplayUnit unit, boolean hovered) {
        drawEnergyUnitIcon(c, x, y, size, unit.toDefinition(), hovered);
    }

    private static void drawFlushTab(JkeCanvas c, int x, int y, int size, boolean isLeft, boolean hovered, int accentArgb) {
        int bg = hovered ? 0xFFD8D8D8 : (accentArgb != 0 ? accentArgb : JkeTheme.VANILLA_BG);
        int hi = 0x50FFFFFF;
        int sh = 0x60000000;
        int border = JkeTheme.VANILLA_OUTER_BORDER;

        c.fillRect(x, y, size, size, bg);
        // Inner bevel
        c.fillRect(x + 1, y + 1, size - 2, 1, hi);
        c.fillRect(x + 1, y + size - 2, size - 2, 1, sh);
        if (isLeft) {
            c.fillRect(x + 1, y + 1, 1, size - 2, hi);
        } else {
            c.fillRect(x + size - 2, y + 1, 1, size - 2, sh);
        }

        // Outer black frame EXCEPT the joining seam!
        c.fillRect(x, y, size, 1, border);                // top
        c.fillRect(x, y + size - 1, size, 1, border);     // bottom
        if (isLeft) {
            c.fillRect(x, y, 1, size, border);            // left outer edge only
        } else {
            c.fillRect(x + size - 1, y, 1, size, border); // right outer edge only
        }

        // Crisp inner recessed well for the icon
        c.drawRecessedBevel(x + 2, y + 2, size - 4, size - 4, hovered ? 0xFF70757D : 0xFF5D626A);
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // =========================================================================
    // Crisp Built-in Pixel Icons (16x16 coordinate space inside the tab well)
    // =========================================================================

    /** Texture paths for built-in GUI icons (easily overridden by resource packs or addons). */
    public static final String ICON_SIDE_CONFIG = "jke:textures/gui/icons/side_config.png";
    public static final String ICON_UPGRADE = "jke:textures/gui/icons/upgrade.png";
    public static final String ICON_SECURITY_PUBLIC = "jke:textures/gui/icons/security_public.png";
    public static final String ICON_SECURITY_PRIVATE = "jke:textures/gui/icons/security_private.png";
    public static final String ICON_SECURITY_TRUSTED = "jke:textures/gui/icons/security_trusted.png";
    public static final String ICON_POWER_ON = "jke:textures/gui/icons/power_on.png";
    public static final String ICON_POWER_OFF = "jke:textures/gui/icons/power_off.png";
    public static final String ICON_AUTO_EJECT_ON = "jke:textures/gui/icons/auto_eject_on.png";
    public static final String ICON_AUTO_EJECT_OFF = "jke:textures/gui/icons/auto_eject_off.png";
    public static final String ICON_REDSTONE_IGNORED = "jke:textures/gui/icons/redstone_ignored.png";
    public static final String ICON_REDSTONE_HIGH = "jke:textures/gui/icons/redstone_high.png";
    public static final String ICON_REDSTONE_LOW = "jke:textures/gui/icons/redstone_low.png";
    public static final String ICON_REDSTONE_DISABLED = "jke:textures/gui/icons/redstone_disabled.png";

    /** Side Config icon drawn from PNG resource. */
    public static void drawSideConfigIcon(JkeCanvas c, int x, int y, int size, boolean hovered) {
        c.drawIcon(ICON_SIDE_CONFIG, x, y, size, size);
    }

    /** Upgrades icon drawn from PNG resource. */
    public static void drawUpgradeIcon(JkeCanvas c, int x, int y, int size, boolean hovered) {
        c.drawIcon(ICON_UPGRADE, x, y, size, size);
    }

    /** Security padlock icon drawn from PNG resource (3 states). */
    public static void drawSecurityIcon(JkeCanvas c, int x, int y, int size, SecurityMode mode, boolean hovered) {
        String tex = mode == SecurityMode.PRIVATE ? ICON_SECURITY_PRIVATE
                : mode == SecurityMode.TRUSTED ? ICON_SECURITY_TRUSTED
                : ICON_SECURITY_PUBLIC;
        c.drawIcon(tex, x, y, size, size);
    }

    /** Power state toggle icon drawn from PNG resource (ON / OFF). */
    public static void drawPowerIcon(JkeCanvas c, int x, int y, int size, boolean on, boolean hovered) {
        c.drawIcon(on ? ICON_POWER_ON : ICON_POWER_OFF, x, y, size, size);
    }

    /** Redstone Control icon drawn from PNG resource (4 modes). */
    public static void drawRedstoneIcon(JkeCanvas c, int x, int y, int size, RedstoneMode mode, boolean hovered) {
        String tex = mode == RedstoneMode.HIGH ? ICON_REDSTONE_HIGH
                : mode == RedstoneMode.LOW ? ICON_REDSTONE_LOW
                : mode == RedstoneMode.DISABLED ? ICON_REDSTONE_DISABLED
                : ICON_REDSTONE_IGNORED;
        c.drawIcon(tex, x, y, size, size);
    }

    /** Auto-Eject icon drawn from PNG resource (ON / OFF / locked tint). */
    public static void drawAutoEjectIcon(JkeCanvas c, int x, int y, int size, boolean unlocked, boolean on) {
        c.drawIcon(unlocked && on ? ICON_AUTO_EJECT_ON : ICON_AUTO_EJECT_OFF, x, y, size, size);
        if (!unlocked) {
            c.fillRect(x, y, size, size, 0x8020242A);
        }
    }
}
