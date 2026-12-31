package com.julihyro.jke.common.ui;

import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.PortMode;
import com.julihyro.jke.api.energy.PortType;
import com.julihyro.jke.api.energy.RelativeFace;
import com.julihyro.jke.api.ui.GuiRect;
import com.julihyro.jke.api.ui.JkeCanvas;
import com.julihyro.jke.api.ui.JkeTheme;
import com.julihyro.jke.api.ui.JkeWidgetBuilder;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Shared Side Config overlay controller usable by JKE Machines, Single Capacitors,
 * and Addon blocks implementing {@code IPortConfigurable}.
 *
 * <p>Left vertical tabs display root (non-child) {@link PortType}s. When a block supports
 * child sub-ports under a root port (for example, {@code EXTRA_1} / {@code EXTRA_2} under
 * {@code ITEM}), clicking a face tile cycles seamlessly through:
 * {@code OFF -> IN -> OUT -> [supported child sub-ports...] -> OFF}.
 */
public final class SideConfigOverlayController {
    public static final int OVERLAY_WIDTH = 228;
    public static final int OVERLAY_HEIGHT = 178;

    private static final int TAB_COL_X = 8;
    private static final int TAB_COL_Y = 24;
    private static final int TAB_W = 54;
    private static final int TAB_H = 22;
    private static final int TAB_GAP = 4;

    private static final int CROSS_ORIGIN_X = 144;
    private static final int CROSS_ORIGIN_Y = 40;
    private static final int TILE_SIZE = 28;
    private static final int TILE_GAP = 4;

    private static final int AUTO_EJECT_X = 180;
    private static final int AUTO_EJECT_Y = 3;
    private static final int AUTO_EJECT_W = 20;
    private static final int AUTO_EJECT_H = 15;

    private static final int BULK_X = OVERLAY_WIDTH - 78;
    private static final int BULK_Y = OVERLAY_HEIGHT - 24;
    private static final int BULK_W = 70;
    private static final int BULK_H = 17;

    private static final int ITEM_INPUT_COLOR = 0xFF22C55E;
    private static final int ITEM_OUTPUT_COLOR = 0xFFA855F7;

    public record TileSlot(RelativeFace face, int col, int row) {}

    private static final List<TileSlot> CROSS_LAYOUT = List.of(
            new TileSlot(RelativeFace.TOP,    1, 0),
            new TileSlot(RelativeFace.LEFT,   0, 1),
            new TileSlot(RelativeFace.FRONT,  1, 1),
            new TileSlot(RelativeFace.RIGHT,  2, 1),
            new TileSlot(RelativeFace.BOTTOM, 1, 2),
            new TileSlot(RelativeFace.BACK,   2, 2)
    );

    private final int leftPos;
    private final int topPos;
    private final List<PortType> supportedTypes;
    private final Supplier<JkeFace> facingSupplier;
    private final BiFunction<PortType, JkeFace, PortMode> modeSupplier;
    private final TriConsumer<PortType, JkeFace, PortMode> onSetMode;
    private final BiConsumer<PortType, PortMode> onSetAllModes;
    private final Predicate<PortType> autoEjectTabPredicate;
    private final BooleanSupplier autoEjectUnlockedSupplier;
    private final BooleanSupplier autoEjectEnabledSupplier;
    private final Consumer<Boolean> onToggleAutoEject;
    private final Runnable onClose;
    private final JkeWidgetBuilder.Engine engine;
    private final List<com.julihyro.jke.api.ui.OverlayDecorator> decorators;
    private List<TileSlot> tileLayout = CROSS_LAYOUT;

    // Optional hierarchical child sub-port hooks (populated dynamically by the host block)
    private Function<PortType, List<PortType>> childPortsSupplier = t -> List.of();
    private BiFunction<PortType, JkeFace, PortType> activeChildSupplier = (t, f) -> null;
    private TriConsumer<PortType, JkeFace, Boolean> onCycleFaceChannel = null;

    private boolean open = false;
    private int activeTabIndex = 0;

    @FunctionalInterface
    public interface TriConsumer<A, B, C> {
        void accept(A a, B b, C c);
    }

    public SideConfigOverlayController(
            int leftPos,
            int topPos,
            List<PortType> supportedTypes,
            Supplier<JkeFace> facingSupplier,
            BiFunction<PortType, JkeFace, PortMode> modeSupplier,
            TriConsumer<PortType, JkeFace, PortMode> onSetMode,
            BiConsumer<PortType, PortMode> onSetAllModes,
            Predicate<PortType> autoEjectTabPredicate,
            BooleanSupplier autoEjectUnlockedSupplier,
            BooleanSupplier autoEjectEnabledSupplier,
            Consumer<Boolean> onToggleAutoEject,
            Runnable onClose
    ) {
        this(leftPos, topPos, supportedTypes, facingSupplier, modeSupplier, onSetMode, onSetAllModes,
                autoEjectTabPredicate, autoEjectUnlockedSupplier, autoEjectEnabledSupplier,
                onToggleAutoEject, onClose, JkeWidgetBuilder.DEFAULT_ENGINE);
    }

    public SideConfigOverlayController(
            int leftPos,
            int topPos,
            List<PortType> supportedTypes,
            Supplier<JkeFace> facingSupplier,
            BiFunction<PortType, JkeFace, PortMode> modeSupplier,
            TriConsumer<PortType, JkeFace, PortMode> onSetMode,
            BiConsumer<PortType, PortMode> onSetAllModes,
            Predicate<PortType> autoEjectTabPredicate,
            BooleanSupplier autoEjectUnlockedSupplier,
            BooleanSupplier autoEjectEnabledSupplier,
            Consumer<Boolean> onToggleAutoEject,
            Runnable onClose,
            JkeWidgetBuilder.Engine engine
    ) {
        this.leftPos = leftPos;
        this.topPos = topPos;
        this.supportedTypes = supportedTypes == null || supportedTypes.isEmpty()
                ? List.of(PortType.ENERGY)
                : supportedTypes.stream().filter(t -> !t.isChild()).toList();
        this.facingSupplier = facingSupplier;
        this.modeSupplier = modeSupplier;
        this.onSetMode = onSetMode;
        this.onSetAllModes = onSetAllModes;
        this.autoEjectTabPredicate = autoEjectTabPredicate;
        this.autoEjectUnlockedSupplier = autoEjectUnlockedSupplier;
        this.autoEjectEnabledSupplier = autoEjectEnabledSupplier;
        this.onToggleAutoEject = onToggleAutoEject;
        this.onClose = onClose;
        this.engine = engine != null ? engine : JkeWidgetBuilder.DEFAULT_ENGINE;
        this.decorators = com.julihyro.jke.api.ui.JkeScreenDecorators.get("side_config");
    }

    /**
     * Enables unified parent/child cycling inside a root port tab without adding separate tabs.
     *
     * @param childPortsSupplier returns supported child sub-ports under a root {@link PortType}.
     * @param activeChildSupplier returns the currently active child sub-port on a face (or {@code null}).
     * @param onCycleFaceChannel callback {@code (parent, face, reverse)} sent to the server.
     */
    public SideConfigOverlayController setChildPortSupport(
            Function<PortType, List<PortType>> childPortsSupplier,
            BiFunction<PortType, JkeFace, PortType> activeChildSupplier,
            TriConsumer<PortType, JkeFace, Boolean> onCycleFaceChannel
    ) {
        this.childPortsSupplier = childPortsSupplier != null ? childPortsSupplier : t -> List.of();
        this.activeChildSupplier = activeChildSupplier != null ? activeChildSupplier : (t, f) -> null;
        this.onCycleFaceChannel = onCycleFaceChannel;
        return this;
    }

    /** Allows addons with special multi-face machines to override the 6-tile cross layout. */
    public SideConfigOverlayController setCustomTileLayout(List<TileSlot> customLayout) {
        if (customLayout != null && !customLayout.isEmpty()) {
            this.tileLayout = List.copyOf(customLayout);
        }
        return this;
    }

    public GuiRect getBounds() { return new GuiRect(leftPos, topPos, OVERLAY_WIDTH, OVERLAY_HEIGHT); }

    public boolean isOpen() { return open; }
    public void setOpen(boolean open) { this.open = open; }

    public PortType getActivePortType() {
        if (supportedTypes.isEmpty()) return PortType.ENERGY;
        int idx = Math.max(0, Math.min(supportedTypes.size() - 1, activeTabIndex));
        return supportedTypes.get(idx);
    }

    public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
        if (!open) return;

        canvas.fillRect(leftPos - 600, topPos - 400, 2000, 1200, JkeTheme.OVERLAY_SCRIM);
        engine.drawPanel(canvas, leftPos, topPos, OVERLAY_WIDTH, OVERLAY_HEIGHT, "Side Config");

        int closeX = leftPos + OVERLAY_WIDTH - 22;
        int closeY = topPos + 3;
        boolean closeHover = inside(mouseX, mouseY, closeX, closeY, 18, 14);
        engine.drawButton(canvas, closeX, closeY, 18, 14, "X", false, closeHover);

        PortType activeType = getActivePortType();
        JkeFace facing = facingSupplier.get();

        if (autoEjectTabPredicate.test(activeType)) {
            int ax = leftPos + AUTO_EJECT_X;
            int ay = topPos + AUTO_EJECT_Y;
            boolean unlocked = autoEjectUnlockedSupplier.getAsBoolean();
            boolean aeOn = unlocked && autoEjectEnabledSupplier.getAsBoolean();
            boolean aeHover = inside(mouseX, mouseY, ax, ay, AUTO_EJECT_W, AUTO_EJECT_H);
            engine.drawButton(canvas, ax, ay, AUTO_EJECT_W, AUTO_EJECT_H, "", aeOn, unlocked && aeHover);
            SideTabRail.drawAutoEjectIcon(canvas, ax + 3, ay + 1, 14, unlocked, aeOn);
            if (aeHover) {
                if (!unlocked) {
                    canvas.drawTooltip(List.of("Auto-Eject Locked", "Install Auto-Eject Upgrade to enable."), mouseX, mouseY);
                } else {
                    canvas.drawTooltip(List.of(
                            aeOn ? "Auto-Eject: ON" : "Auto-Eject: OFF",
                            "Auto-pushes items to OUTPUT faces."
                    ), mouseX, mouseY);
                }
            }
        }

        for (int i = 0; i < supportedTypes.size(); i++) {
            PortType type = supportedTypes.get(i);
            int tx = leftPos + TAB_COL_X;
            int ty = topPos + TAB_COL_Y + i * (TAB_H + TAB_GAP);
            boolean active = i == activeTabIndex;
            boolean hovered = inside(mouseX, mouseY, tx, ty, TAB_W, TAB_H);

            int bg = active ? JkeTheme.BUTTON_HOVER : (hovered ? 0xFFB8B8B8 : 0xFF9E9E9E);
            canvas.fillRect(tx, ty, TAB_W, TAB_H, bg);
            canvas.drawBorder(tx, ty, TAB_W, TAB_H, 1, active ? JkeTheme.VANILLA_OUTER_BORDER : JkeTheme.VANILLA_SHADOW);

            int pipColor = colorForMode(type, PortMode.INPUT);
            canvas.fillRect(tx + 3, ty + 3, 4, TAB_H - 6, pipColor);

            String tabName = type.getDisplayName();
            int textY = ty + (TAB_H - canvas.getFontHeight()) / 2 + 1;
            canvas.drawText(tabName, tx + 10, textY, active ? JkeTheme.TEXT_PRIMARY : JkeTheme.TEXT_SECONDARY, false);
        }

        int boxX = leftPos + 68;
        int boxY = topPos + 24;
        int boxW = OVERLAY_WIDTH - 76;
        int boxH = OVERLAY_HEIGHT - 54;
        canvas.drawRecessedBevel(boxX, boxY, boxW, boxH, 0xFF7A7A7A);

        TileSlot hoveredSlot = null;
        String hoveredStateLabel = null;
        JkeFace hoveredWorld = null;

        for (TileSlot slot : tileLayout) {
            int sx = leftPos + CROSS_ORIGIN_X + (slot.col - 1) * (TILE_SIZE + TILE_GAP) - TILE_SIZE / 2;
            int sy = topPos + CROSS_ORIGIN_Y + slot.row * (TILE_SIZE + TILE_GAP);
            JkeFace worldFace = slot.face.toWorldFace(facing);
            PortType activeChild = activeChildSupplier.apply(activeType, worldFace);
            PortMode mode = modeSupplier.apply(activeType, worldFace);
            boolean hovered = inside(mouseX, mouseY, sx, sy, TILE_SIZE, TILE_SIZE);

            int fillColor;
            String modeLbl;
            String stateDesc;
            if (activeChild != null) {
                fillColor = activeChild.getAccentColorArgb();
                modeLbl = activeChild.getShortLabel();
                stateDesc = activeChild.getDisplayName();
            } else {
                fillColor = colorForMode(activeType, mode);
                modeLbl = mode == PortMode.INPUT ? "IN" : (mode == PortMode.OUTPUT ? "OUT" : "OFF");
                stateDesc = mode.name();
            }

            canvas.fillRect(sx, sy, TILE_SIZE, TILE_SIZE, fillColor);
            canvas.drawBorder(sx, sy, TILE_SIZE, TILE_SIZE, 1, hovered ? 0xFFFFFFFF : 0xFF1F242A);
            canvas.fillRect(sx + 1, sy + 1, TILE_SIZE - 2, 1, 0x40FFFFFF);
            canvas.fillRect(sx + 1, sy + 1, 1, TILE_SIZE - 2, 0x40FFFFFF);

            String faceLbl = slot.face.getShortLabel();
            int textColor = (activeChild == null && mode == PortMode.DISABLED)
                    ? 0xFFD8D8D8
                    : (activeChild != null ? 0xFF1F242A : 0xFFFFFFFF);
            canvas.drawCenteredText(faceLbl, sx + TILE_SIZE / 2, sy + 5, textColor, activeChild == null);
            canvas.drawCenteredText(modeLbl, sx + TILE_SIZE / 2, sy + 16, textColor, activeChild == null);

            if (hovered) {
                hoveredSlot = slot;
                hoveredStateLabel = stateDesc;
                hoveredWorld = worldFace;
            }
        }

        canvas.drawText("L: Next  R: Prev", leftPos + 8, topPos + OVERLAY_HEIGHT - 19, JkeTheme.TEXT_SECONDARY, false);

        int bx = leftPos + BULK_X;
        int by = topPos + BULK_Y;
        boolean bulkHover = inside(mouseX, mouseY, bx, by, BULK_W, BULK_H);
        PortMode nextBulk = computeNextBulkMode(activeType);
        String bulkText = "All: " + (nextBulk == PortMode.INPUT ? "IN" : (nextBulk == PortMode.OUTPUT ? "OUT" : "OFF"));
        engine.drawButton(canvas, bx, by, BULK_W, BULK_H, bulkText, false, bulkHover);

        if (bulkHover) {
            canvas.drawTooltip(List.of(
                    "Bulk Set All 6 Faces",
                    "Click to set all " + activeType.getDisplayName() + " faces to " + nextBulk.name()
            ), mouseX, mouseY);
        }

        for (com.julihyro.jke.api.ui.OverlayDecorator dec : decorators) {
            dec.renderExtra(canvas, leftPos, topPos, mouseX, mouseY, partialTick);
        }

        if (hoveredSlot != null) {
            canvas.drawTooltip(List.of(
                    hoveredSlot.face.getDisplayName() + " (" + hoveredWorld.name() + ")",
                    activeType.getDisplayName() + ": " + hoveredStateLabel,
                    "Left-click: next | Right-click: prev"
            ), mouseX, mouseY);
        }
    }

    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (!open) return false;
        for (com.julihyro.jke.api.ui.OverlayDecorator dec : decorators) {
            if (dec.mouseClickedExtra(mouseX, mouseY, button)) return true;
        }

        int closeX = leftPos + OVERLAY_WIDTH - 22;
        int closeY = topPos + 3;
        if (button == 0 && inside(mouseX, mouseY, closeX, closeY, 18, 14)) {
            onClose.run();
            return true;
        }

        PortType activeType = getActivePortType();

        if (button == 0 && autoEjectTabPredicate.test(activeType)) {
            int ax = leftPos + AUTO_EJECT_X;
            int ay = topPos + AUTO_EJECT_Y;
            if (inside(mouseX, mouseY, ax, ay, AUTO_EJECT_W, AUTO_EJECT_H)) {
                if (autoEjectUnlockedSupplier.getAsBoolean()) {
                    onToggleAutoEject.accept(!autoEjectEnabledSupplier.getAsBoolean());
                }
                return true;
            }
        }

        for (int i = 0; i < supportedTypes.size(); i++) {
            int tx = leftPos + TAB_COL_X;
            int ty = topPos + TAB_COL_Y + i * (TAB_H + TAB_GAP);
            if (button == 0 && inside(mouseX, mouseY, tx, ty, TAB_W, TAB_H)) {
                activeTabIndex = i;
                return true;
            }
        }

        int bx = leftPos + BULK_X;
        int by = topPos + BULK_Y;
        if (button == 0 && inside(mouseX, mouseY, bx, by, BULK_W, BULK_H)) {
            onSetAllModes.accept(activeType, computeNextBulkMode(activeType));
            return true;
        }

        JkeFace facing = facingSupplier.get();
        List<PortType> children = childPortsSupplier.apply(activeType);
        for (TileSlot slot : tileLayout) {
            int sx = leftPos + CROSS_ORIGIN_X + (slot.col - 1) * (TILE_SIZE + TILE_GAP) - TILE_SIZE / 2;
            int sy = topPos + CROSS_ORIGIN_Y + slot.row * (TILE_SIZE + TILE_GAP);
            if (inside(mouseX, mouseY, sx, sy, TILE_SIZE, TILE_SIZE)) {
                JkeFace worldFace = slot.face.toWorldFace(facing);
                boolean reverse = button == 1;
                if (onCycleFaceChannel != null && !children.isEmpty()) {
                    onCycleFaceChannel.accept(activeType, worldFace, reverse);
                } else {
                    PortMode cur = modeSupplier.apply(activeType, worldFace);
                    PortMode next = reverse
                            ? switch (cur) {
                                case DISABLED -> PortMode.OUTPUT;
                                case OUTPUT -> PortMode.INPUT;
                                case INPUT -> PortMode.DISABLED;
                            }
                            : cur.next();
                    onSetMode.accept(activeType, worldFace, next);
                }
                return true;
            }
        }

        return inside(mouseX, mouseY, leftPos, topPos, OVERLAY_WIDTH, OVERLAY_HEIGHT);
    }

    private PortMode computeNextBulkMode(PortType type) {
        boolean allInput = true;
        boolean allOutput = true;
        for (JkeFace face : JkeFace.values()) {
            if (activeChildSupplier.apply(type, face) != null) {
                allInput = false;
                allOutput = false;
                break;
            }
            PortMode m = modeSupplier.apply(type, face);
            if (m != PortMode.INPUT) allInput = false;
            if (m != PortMode.OUTPUT) allOutput = false;
        }
        if (allInput) return PortMode.OUTPUT;
        if (allOutput) return PortMode.DISABLED;
        return PortMode.INPUT;
    }

    private static int colorForMode(PortType type, PortMode mode) {
        if (mode == PortMode.DISABLED) return 0xFF555B64;
        if (type.isChild()) {
            return type.getAccentColorArgb();
        }
        if (type == PortType.ITEM) {
            return mode == PortMode.INPUT ? ITEM_INPUT_COLOR : ITEM_OUTPUT_COLOR;
        }
        return mode == PortMode.INPUT ? JkeTheme.PORT_INPUT : JkeTheme.PORT_OUTPUT;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
