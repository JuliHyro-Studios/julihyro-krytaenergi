package com.julihyro.jke.common.ui;

import com.julihyro.jke.api.ui.GuiRect;
import com.julihyro.jke.api.ui.JkeCanvas;
import com.julihyro.jke.api.ui.SlotRole;
import com.julihyro.jke.api.ui.JkeScreenDecorators;
import com.julihyro.jke.api.ui.JkeTheme;
import com.julihyro.jke.api.ui.JkeWidget;
import com.julihyro.jke.api.ui.JkeWidgetBuilder;
import com.julihyro.jke.api.ui.OverlayDecorator;
import com.julihyro.jke.api.upgrade.IUpgradeCard;
import com.julihyro.jke.core.upgrade.JkeUpgradeRegistry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Shared Upgrade Overlay controller usable by Capacitors, Machines, and Addon blocks implementing IUpgradeable.
 * Layout:
 * - Left: Installed cards scrollable list (real item icon + count + visible scrollbar).
 * - Right: Insert slot, Export slot, and conditional Export button (visible only when a card is selected).
 * - Middle: Compact Mekanism-style **icon-only** "List card" grid (18x18 tiles, supported bright / unsupported dimmed,
 *   hover shows full card name + description + status; scrollable with mini scrollbar for large addon packs).
 * - Bottom: Player inventory region using vanilla slot frames.
 * - Supports addon {@link OverlayDecorator} extensions registered under {@code "upgrade_overlay"}.
 */
public final class UpgradeOverlayController {
    public static final int OVERLAY_WIDTH = 228;
    public static final int OVERLAY_HEIGHT = 216;

    public static final int INSERT_SLOT_REL_X = 148;
    public static final int INSERT_SLOT_REL_Y = 36;
    public static final int EXPORT_SLOT_REL_X = 186;
    public static final int EXPORT_SLOT_REL_Y = 36;

    private static final int LIST_CARD_X = 8;
    private static final int LIST_CARD_Y = 98;
    private static final int LIST_CARD_W = OVERLAY_WIDTH - 16; // 212
    private static final int LIST_CARD_H = 26;
    private static final int ICON_TILE = 18;
    private static final int ICON_GAP = 2;

    private final int leftPos;
    private final int topPos;
    private final Supplier<Map<String, Integer>> installedSupplier;
    private final Supplier<Set<String>> supportedSupplier;
    private final Supplier<String> statusMessageSupplier;
    private final Function<String, Integer> maxPerCardSupplier;
    private final JkeWidgetBuilder.Engine engine;
    private final JkeWidget root;
    private final List<OverlayDecorator> decorators;

    private String selectedCardId = null;
    private boolean open = false;
    private int cardListScrollRow = 0;

    public UpgradeOverlayController(
            int leftPos,
            int topPos,
            Supplier<Map<String, Integer>> installedSupplier,
            Supplier<Set<String>> supportedSupplier,
            Supplier<String> statusMessageSupplier,
            Consumer<String> onExportSelected,
            Runnable onClose
    ) {
        this(leftPos, topPos, installedSupplier, supportedSupplier,
                cardId -> JkeUpgradeRegistry.getInstance().get(cardId).map(IUpgradeCard::getDefaultMaxCount).orElse(32),
                statusMessageSupplier, onExportSelected, onClose, JkeWidgetBuilder.DEFAULT_ENGINE);
    }

    public UpgradeOverlayController(
            int leftPos,
            int topPos,
            Supplier<Map<String, Integer>> installedSupplier,
            Supplier<Set<String>> supportedSupplier,
            Function<String, Integer> maxPerCardSupplier,
            Supplier<String> statusMessageSupplier,
            Consumer<String> onExportSelected,
            Runnable onClose
    ) {
        this(leftPos, topPos, installedSupplier, supportedSupplier, maxPerCardSupplier,
                statusMessageSupplier, onExportSelected, onClose, JkeWidgetBuilder.DEFAULT_ENGINE);
    }

    public UpgradeOverlayController(
            int leftPos,
            int topPos,
            Supplier<Map<String, Integer>> installedSupplier,
            Supplier<Set<String>> supportedSupplier,
            Supplier<String> statusMessageSupplier,
            Consumer<String> onExportSelected,
            Runnable onClose,
            JkeWidgetBuilder.Engine engine
    ) {
        this(leftPos, topPos, installedSupplier, supportedSupplier,
                cardId -> JkeUpgradeRegistry.getInstance().get(cardId).map(IUpgradeCard::getDefaultMaxCount).orElse(32),
                statusMessageSupplier, onExportSelected, onClose, engine);
    }

    public UpgradeOverlayController(
            int leftPos,
            int topPos,
            Supplier<Map<String, Integer>> installedSupplier,
            Supplier<Set<String>> supportedSupplier,
            Function<String, Integer> maxPerCardSupplier,
            Supplier<String> statusMessageSupplier,
            Consumer<String> onExportSelected,
            Runnable onClose,
            JkeWidgetBuilder.Engine engine
    ) {
        this.leftPos = leftPos;
        this.topPos = topPos;
        this.installedSupplier = installedSupplier;
        this.supportedSupplier = supportedSupplier;
        this.maxPerCardSupplier = maxPerCardSupplier != null
                ? maxPerCardSupplier
                : cardId -> JkeUpgradeRegistry.getInstance().get(cardId).map(IUpgradeCard::getDefaultMaxCount).orElse(32);
        this.statusMessageSupplier = statusMessageSupplier;
        this.engine = engine != null ? engine : JkeWidgetBuilder.DEFAULT_ENGINE;
        this.decorators = JkeScreenDecorators.get("upgrade_overlay");

        JkeWidgetBuilder.ScopedFactory ui = JkeWidgetBuilder.withEngine(this.engine);

        this.root = ui.panel(leftPos, topPos, OVERLAY_WIDTH, OVERLAY_HEIGHT)
                .title("Upgrades")
                .visibleWhen(() -> open)
                .add(ui.button(leftPos + OVERLAY_WIDTH - 22, topPos + 3, 18, 14, "X", onClose))
                .add(ui.scrollList(
                        leftPos + 8, topPos + 22, 126, 62, 18,
                        this::buildInstalledItems,
                        () -> selectedCardId,
                        id -> selectedCardId = id))
                .add(ui.label(leftPos + INSERT_SLOT_REL_X - 2, topPos + 25, () -> "Insert", JkeTheme.TEXT_SECONDARY))
                .add(ui.label(leftPos + EXPORT_SLOT_REL_X - 2, topPos + 25, () -> "Export", JkeTheme.TEXT_SECONDARY))
                .add(ui.button(
                        leftPos + 146, topPos + 62, 68, 18,
                        () -> "Export",
                        () -> selectedCardId != null && installedSupplier.get().getOrDefault(selectedCardId, 0) > 0,
                        () -> {
                            if (selectedCardId != null) {
                                onExportSelected.accept(selectedCardId);
                            }
                        }))
                .add(ui.label(leftPos + 8, topPos + 87, () -> "List card", JkeTheme.ACCENT_GOLD_DARK))
                .add(ui.label(leftPos + 62, topPos + 87, () -> {
                    String msg = statusMessageSupplier.get();
                    return msg == null ? "" : msg;
                }, JkeTheme.PORT_OUTPUT_TEXT))
                .build();
    }

    public GuiRect getBounds() { return new GuiRect(leftPos, topPos, OVERLAY_WIDTH, OVERLAY_HEIGHT); }

    public boolean isOpen() { return open; }
    public void setOpen(boolean open) {
        this.open = open;
        if (!open) {
            selectedCardId = null;
            cardListScrollRow = 0;
        }
    }

    public String getSelectedCardId() { return selectedCardId; }

    private List<JkeWidgetBuilder.ListItem> buildInstalledItems() {
        List<JkeWidgetBuilder.ListItem> list = new ArrayList<>();
        JkeUpgradeRegistry registry = JkeUpgradeRegistry.getInstance();
        for (Map.Entry<String, Integer> e : installedSupplier.get().entrySet()) {
            if (e.getValue() <= 0) continue;
            IUpgradeCard card = registry.get(e.getKey()).orElse(null);
            String label = card != null ? card.getDisplayName() : e.getKey();
            if (label.endsWith(" Upgrade")) {
                label = label.substring(0, label.length() - " Upgrade".length());
            }
            int color = card != null ? card.getAccentColorArgb() : JkeTheme.ACCENT_GOLD;
            int max = Math.max(1, maxPerCardSupplier.apply(e.getKey()));
            list.add(new JkeWidgetBuilder.ListItem(e.getKey(), label, e.getValue() + "/" + max, color));
        }
        return list;
    }

    private void renderRegisteredCardsStrip(JkeCanvas canvas, int mouseX, int mouseY) {
        int stripX = leftPos + LIST_CARD_X;
        int stripY = topPos + LIST_CARD_Y;
        canvas.drawRecessedBevel(stripX, stripY, LIST_CARD_W, LIST_CARD_H, 0xFF8B8B8B);

        List<IUpgradeCard> allCards = new ArrayList<>(JkeUpgradeRegistry.getInstance().getAll());
        Set<String> supported = supportedSupplier.get();

        // Compact Mekanism-style icon-only grid: fits ~10 cards per row!
        int innerW = LIST_CARD_W - 12;
        int perRow = Math.max(1, (innerW + ICON_GAP) / (ICON_TILE + ICON_GAP));
        int totalRows = Math.max(1, (allCards.size() + perRow - 1) / perRow);
        int visibleRows = 1;
        int maxScrollRow = Math.max(0, totalRows - visibleRows);
        if (cardListScrollRow > maxScrollRow) cardListScrollRow = maxScrollRow;
        if (cardListScrollRow < 0) cardListScrollRow = 0;

        IUpgradeCard hoveredCard = null;
        boolean hoveredSupported = false;

        int startIdx = cardListScrollRow * perRow;
        int endIdx = Math.min(allCards.size(), startIdx + perRow);

        for (int i = startIdx; i < endIdx; i++) {
            IUpgradeCard card = allCards.get(i);
            int col = i - startIdx;
            int tx = stripX + 4 + col * (ICON_TILE + ICON_GAP);
            int ty = stripY + (LIST_CARD_H - ICON_TILE) / 2;

            boolean isSupported = supported.contains(card.getId());
            boolean hovered = mouseX >= tx && mouseX < tx + ICON_TILE && mouseY >= ty && mouseY < ty + ICON_TILE;

            int bg = isSupported ? (hovered ? 0xFFE8E8E8 : 0xFFCFCFCF) : 0xFF7D7D7D;
            int border = hovered ? 0xFFFFFFFF : (isSupported ? 0xFF3F444B : 0xFF63686E);

            canvas.fillRect(tx, ty, ICON_TILE, ICON_TILE, bg);
            canvas.drawBorder(tx, ty, ICON_TILE, ICON_TILE, 1, border);
            // Crisp real item icon (dimmed if unsupported)
            canvas.drawCardIcon(card.getId(), tx + 1, ty + 1, ICON_TILE - 2, card.getAccentColorArgb(), !isSupported);

            if (hovered) {
                hoveredCard = card;
                hoveredSupported = isSupported;
            }
        }

        // Visible mini scrollbar when registered cards exceed 1 row
        if (maxScrollRow > 0) {
            int trackX = stripX + LIST_CARD_W - 6;
            int trackY = stripY + 2;
            int trackW = 4;
            int trackH = LIST_CARD_H - 4;
            int thumbH = Math.max(8, (trackH * visibleRows) / totalRows);
            int thumbY = trackY + (int) Math.round(((double) cardListScrollRow / maxScrollRow) * (trackH - thumbH));
            engine.drawScrollbar(canvas, trackX, trackY, trackW, trackH, thumbY, thumbH, false);
        }

        if (hoveredCard != null) {
            if (hoveredSupported) {
                int max = Math.max(1, maxPerCardSupplier.apply(hoveredCard.getId()));
                int cur = installedSupplier.get().getOrDefault(hoveredCard.getId(), 0);
                canvas.drawTooltip(List.of(
                        hoveredCard.getDisplayName(),
                        hoveredCard.getDescription(),
                        "Installed: " + cur + " / " + max
                ), mouseX, mouseY);
            } else {
                canvas.drawTooltip(List.of(
                        hoveredCard.getDisplayName(),
                        hoveredCard.getDescription(),
                        "Not supported here"
                ), mouseX, mouseY);
            }
        }
    }

    public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
        if (!open) return;
        canvas.fillRect(leftPos - 600, topPos - 400, 2000, 1200, JkeTheme.OVERLAY_SCRIM);
        root.render(canvas, mouseX, mouseY, partialTick);
        renderRegisteredCardsStrip(canvas, mouseX, mouseY);
        engine.drawColoredSlot(canvas, leftPos + INSERT_SLOT_REL_X, topPos + INSERT_SLOT_REL_Y, SlotRole.UPGRADE_INSERT);
        engine.drawColoredSlot(canvas, leftPos + EXPORT_SLOT_REL_X, topPos + EXPORT_SLOT_REL_Y, SlotRole.UPGRADE_EXPORT);
        canvas.drawText("Inventory", leftPos + 32, topPos + 131, engine.secondaryTextColor(), engine.useTextShadow());
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                engine.drawSlotFrame(canvas, leftPos + 32 + col * 18, topPos + 140 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            engine.drawSlotFrame(canvas, leftPos + 32 + col * 18, topPos + 196);
        }
        for (OverlayDecorator dec : decorators) {
            dec.renderExtra(canvas, leftPos, topPos, mouseX, mouseY, partialTick);
        }
    }

    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (!open) return false;
        for (OverlayDecorator dec : decorators) {
            if (dec.mouseClickedExtra(mouseX, mouseY, button)) return true;
        }
        return root.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        return open && root.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    public boolean mouseReleased(int mouseX, int mouseY, int button) {
        return open && root.mouseReleased(mouseX, mouseY, button);
    }

    public boolean mouseScrolled(int mouseX, int mouseY, double delta) {
        if (!open) return false;
        int sx = leftPos + LIST_CARD_X;
        int sy = topPos + LIST_CARD_Y;
        if (mouseX >= sx && mouseX < sx + LIST_CARD_W && mouseY >= sy && mouseY < sy + LIST_CARD_H) {
            cardListScrollRow = Math.max(0, cardListScrollRow - (int) Math.signum(delta));
            return true;
        }
        return root.mouseScrolled(mouseX, mouseY, delta);
    }
}
