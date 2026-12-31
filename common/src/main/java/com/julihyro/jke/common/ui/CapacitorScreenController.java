package com.julihyro.jke.common.ui;

import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.JkeUnits;
import com.julihyro.jke.api.ui.GuiRect;
import com.julihyro.jke.api.ui.JkeCanvas;
import com.julihyro.jke.api.machine.RedstoneMode;
import com.julihyro.jke.api.security.SecurityMode;
import com.julihyro.jke.api.ui.JkeScreenDecorators;
import com.julihyro.jke.api.ui.JkeTheme;
import com.julihyro.jke.api.ui.OverlayDecorator;
import com.julihyro.jke.api.ui.JkeWidget;
import com.julihyro.jke.api.ui.JkeWidgetBuilder;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Shared 3-tab Capacitor GUI controller showing live hard-cap Max In / Max Out limits.
 */
public final class CapacitorScreenController {
    public static final int PANEL_WIDTH = 256;
    public static final int PANEL_HEIGHT = 206;
    public static final int INV_X = 47;
    public static final int INV_Y = 126;
    public static final int HOTBAR_Y = 182;
    public static final int TAB_HEIGHT = 18;

    public record ViewState(
            String tierName,
            boolean formed,
            String dimensionsLabel,
            int memberCount,
            int upgradeCount,
            int maxUpgradesPerCard,
            long storedFe,
            long capacityFe,
            long inputFePerTick,
            long outputFePerTick,
            long maxInputFePerTick,
            long maxOutputFePerTick,
            boolean barNorth,
            boolean barSouth,
            boolean barEast,
            boolean barWest,
            boolean enabled,
            SecurityMode securityMode,
            String ownerName,
            RedstoneMode redstoneMode
    ) {
        public double ratio() {
            return capacityFe <= 0 ? 0.0 : Math.min(1.0, (double) storedFe / capacityFe);
        }

        public long netFePerTick() {
            return inputFePerTick - outputFePerTick;
        }

        public boolean isBarEnabled(JkeFace face) {
            return switch (face) {
                case NORTH -> barNorth;
                case SOUTH -> barSouth;
                case EAST -> barEast;
                case WEST -> barWest;
                default -> false;
            };
        }
    }

    private int activeTab = 0; // 0=General, 1=Energy, 2=Config
    private final JkeWidget root;
    public static final int EQUIP_RAIL_REL_Y = 34;

    private final SideTabRail sideRail;
    private final EquipmentRailWidget equipmentRail;
    private final List<OverlayDecorator> decorators;

    public CapacitorScreenController(
            int leftPos,
            int topPos,
            Supplier<ViewState> stateSupplier,
            BiConsumer<JkeFace, Boolean> onToggleFace,
            Runnable onOpenUpgradeOverlay,
            Consumer<Boolean> onToggleEnabled,
            Runnable onOpenSideConfig,
            Runnable onOpenSecurity,
            Runnable onCycleRedstone
    ) {
        this(leftPos, topPos, stateSupplier, onToggleFace, onOpenUpgradeOverlay, onToggleEnabled, onOpenSideConfig, onOpenSecurity, onCycleRedstone, JkeWidgetBuilder.DEFAULT_ENGINE);
    }

    public CapacitorScreenController(
            int leftPos,
            int topPos,
            Supplier<ViewState> stateSupplier,
            BiConsumer<JkeFace, Boolean> onToggleFace,
            Runnable onOpenUpgradeOverlay,
            Consumer<Boolean> onToggleEnabled,
            Runnable onOpenSideConfig,
            Runnable onOpenSecurity,
            Runnable onCycleRedstone,
            JkeWidgetBuilder.Engine engine
    ) {
        this.leftPos = leftPos;
        this.topPos = topPos;
        JkeWidgetBuilder.ScopedFactory ui = JkeWidgetBuilder.withEngine(engine);

        int pageX = leftPos + 8;
        int pageY = topPos + 18;
        int pageW = PANEL_WIDTH - 16;   // 240
        int pageH = 98;

        int halfW = (pageW - 18) / 2;   // 111
        int rightCardX = pageX + 6 + halfW + 6;
        int flowCardX = pageX + 6;
        int flowCardW = pageW - 12;     // 228

        // --- TAB 0: GENERAL ---
        JkeWidget generalStructureCard = ui.panel(pageX + 6, pageY + 14, halfW, 47)
                .inner()
                .add(ui.label(pageX + 12, pageY + 17, () -> "Bank Info", JkeTheme.ACCENT_GOLD_DARK))
                .add(ui.labelRight(pageX + 6 + halfW - 6, pageY + 17,
                        () -> stateSupplier.get().formed() ? "Shared" : "", JkeTheme.TEXT_SECONDARY))
                .add(ui.label(pageX + 12, pageY + 28, () -> "Size: " + stateSupplier.get().dimensionsLabel()))
                .add(ui.label(pageX + 12, pageY + 38, () -> "Blocks: " + stateSupplier.get().memberCount()))
                .add(ui.labelRight(pageX + 6 + halfW - 6, pageY + 38,
                        () -> stateSupplier.get().formed() ? "Pool" : "", JkeTheme.TEXT_SECONDARY))
                .add(ui.label(pageX + 12, pageY + 48, () -> "Upgrades: " + stateSupplier.get().upgradeCount()))
                .build();

        JkeWidget generalEnergyCard = ui.panel(rightCardX, pageY + 14, halfW, 47)
                .inner()
                .add(ui.label(rightCardX + 6, pageY + 17, () -> "Energy", JkeTheme.ACCENT_GOLD_DARK))
                .add(ui.label(rightCardX + 6, pageY + 28, () -> "Stored: " + JkeUnits.formatJke(stateSupplier.get().storedFe())))
                .add(ui.label(rightCardX + 6, pageY + 38, () -> "Max: " + JkeUnits.formatJke(stateSupplier.get().capacityFe())))
                .add(ui.label(rightCardX + 6, pageY + 48, () -> String.format("Fill: %.1f%%", stateSupplier.get().ratio() * 100.0)))
                .build();

        JkeWidget generalFlowCard = ui.panel(flowCardX, pageY + 64, flowCardW, 16)
                .inner()
                .add(ui.label(flowCardX + 6, pageY + 68,
                        () -> "Max I: " + JkeUnits.formatJkeRate(stateSupplier.get().maxInputFePerTick()),
                        JkeTheme.PORT_INPUT_TEXT))
                .add(ui.labelRight(flowCardX + flowCardW - 6, pageY + 68,
                        () -> "Max O: " + JkeUnits.formatJkeRate(stateSupplier.get().maxOutputFePerTick()),
                        JkeTheme.PORT_OUTPUT_TEXT))
                .build();

        JkeWidget generalPage = ui.panel(pageX, pageY, pageW, pageH)
                .inner()
                .visibleWhen(() -> activeTab == 0)
                .add(ui.label(pageX + 8, pageY + 4, () -> stateSupplier.get().tierName(), JkeTheme.ACCENT_GOLD_DARK))
                .add(ui.labelRight(pageX + pageW - 8, pageY + 4,
                        () -> !stateSupplier.get().enabled() ? "Frozen" : (stateSupplier.get().formed() ? "Combined" : "Single"),
                        JkeTheme.TEXT_SECONDARY))
                .add(generalStructureCard)
                .add(generalEnergyCard)
                .add(generalFlowCard)
                .add(ui.energyBar(
                        pageX + 6, pageY + 83, pageW - 12, 11,
                        () -> stateSupplier.get().ratio(),
                        () -> buildBarTooltip(stateSupplier.get())))
                .build();

        // --- TAB 1: ENERGY ---
        JkeWidget energyStatsCard = ui.panel(pageX + 6, pageY + 5, pageW - 12, 64)
                .inner()
                .add(ui.label(pageX + 12, pageY + 10, () -> "Stored: " + JkeUnits.formatJke(stateSupplier.get().storedFe()), JkeTheme.ACCENT_GOLD_DARK))
                .add(ui.label(pageX + 12, pageY + 23, () -> "Max: " + JkeUnits.formatJke(stateSupplier.get().capacityFe())))
                .add(ui.label(pageX + 12, pageY + 36, () -> "In:  +" + JkeUnits.formatJkeRate(stateSupplier.get().inputFePerTick())
                        + " / " + JkeUnits.formatJkeRate(stateSupplier.get().maxInputFePerTick()), JkeTheme.PORT_INPUT_TEXT))
                .add(ui.label(pageX + 12, pageY + 49, () -> "Out: -" + JkeUnits.formatJkeRate(stateSupplier.get().outputFePerTick())
                        + " / " + JkeUnits.formatJkeRate(stateSupplier.get().maxOutputFePerTick()), JkeTheme.PORT_OUTPUT_TEXT))
                .add(ui.labelRight(pageX + pageW - 12, pageY + 10,
                        () -> String.format("%.2f%% Full", stateSupplier.get().ratio() * 100.0),
                        JkeTheme.TEXT_SECONDARY))
                .build();

        JkeWidget energyPage = ui.panel(pageX, pageY, pageW, pageH)
                .inner()
                .visibleWhen(() -> activeTab == 1)
                .add(energyStatsCard)
                .add(ui.label(pageX + 6, pageY + 73, () -> "Charge Level", JkeTheme.TEXT_SECONDARY))
                .add(ui.energyBar(
                        pageX + 6, pageY + 83, pageW - 12, 11,
                        () -> stateSupplier.get().ratio(),
                        () -> buildBarTooltip(stateSupplier.get())))
                .build();

        // --- TAB 2: CONFIG ---
        JkeWidget configPage = ui.panel(pageX, pageY, pageW, pageH)
                .inner()
                .visibleWhen(() -> activeTab == 2)
                .add(ui.label(pageX + 10, pageY + 5, () -> "Side Energy Bars", JkeTheme.ACCENT_GOLD_DARK))
                .add(ui.toggle(pageX + 10, pageY + 17, 106, 18, "North",
                        () -> stateSupplier.get().barNorth(), val -> onToggleFace.accept(JkeFace.NORTH, val)))
                .add(ui.toggle(pageX + 124, pageY + 17, 106, 18, "South",
                        () -> stateSupplier.get().barSouth(), val -> onToggleFace.accept(JkeFace.SOUTH, val)))
                .add(ui.toggle(pageX + 10, pageY + 39, 106, 18, "East",
                        () -> stateSupplier.get().barEast(), val -> onToggleFace.accept(JkeFace.EAST, val)))
                .add(ui.toggle(pageX + 124, pageY + 39, 106, 18, "West",
                        () -> stateSupplier.get().barWest(), val -> onToggleFace.accept(JkeFace.WEST, val)))
                .add(ui.label(pageX + 10, pageY + 63,
                        () -> stateSupplier.get().formed()
                                ? "Applies to whole combined bank."
                                : "Applies to this single block.",
                        JkeTheme.TEXT_SECONDARY))
                .add(ui.label(pageX + 10, pageY + 74,
                        () -> "Wrench: Shift + Scroll changes mode",
                        JkeTheme.TEXT_SECONDARY))
                .add(ui.label(pageX + 10, pageY + 85,
                        () -> "Shift + Right Click toggles face port.",
                        JkeTheme.TEXT_SECONDARY))
                .build();

        this.root = ui.panel(leftPos, topPos, PANEL_WIDTH, PANEL_HEIGHT)
                .title("Julihyro KrytaEnergi")
                .add(ui.tabBar(leftPos + 8, topPos - TAB_HEIGHT + 1, 76, TAB_HEIGHT,
                        List.of("General", "Energy", "Config"),
                        () -> activeTab,
                        idx -> activeTab = idx))
                .add(generalPage)
                .add(energyPage)
                .add(configPage)
                .build();
        this.equipmentRail = new EquipmentRailWidget(leftPos, topPos + EQUIP_RAIL_REL_Y, true, engine);
        EnergyUnitDecorator.registerDefaults();
        this.decorators = JkeScreenDecorators.get("capacitor");
        this.sideRail = new SideTabRail(leftPos, topPos, PANEL_WIDTH, PANEL_HEIGHT)
                .addLeft("side_config", () -> !stateSupplier.get().formed(),
                        SideTabRail::drawSideConfigIcon,
                        () -> List.of("Side Config", "Single block only (use Wrench on multiblock)"),
                        onOpenSideConfig,
                        () -> JkeTheme.VANILLA_BG)
                .addRight("upgrades", () -> true,
                        SideTabRail::drawUpgradeIcon,
                        () -> List.of("Upgrades", "Manage installed upgrade cards"),
                        onOpenUpgradeOverlay,
                        () -> JkeTheme.VANILLA_BG)
                .addRight("security", () -> true,
                        (c, x, y, s, h) -> SideTabRail.drawSecurityIcon(c, x, y, s, stateSupplier.get().securityMode(), h),
                        () -> {
                            ViewState st = stateSupplier.get();
                            String owner = (st.ownerName() == null || st.ownerName().isEmpty()) ? "Unknown" : st.ownerName();
                            return List.of(
                                    "Security: " + st.securityMode().getDisplayName(),
                                    "Owner: " + owner,
                                    "Click to cycle (Owner/OP)"
                            );
                        },
                        onOpenSecurity,
                        () -> stateSupplier.get().securityMode().getAccentColorArgb())
                .addRight("redstone", () -> true,
                        (c, x, y, s, h) -> SideTabRail.drawRedstoneIcon(c, x, y, s, stateSupplier.get().redstoneMode(), h),
                        () -> List.of(
                                "Redstone: " + stateSupplier.get().redstoneMode().getDisplayName(),
                                "Click to cycle mode"
                        ),
                        onCycleRedstone,
                        () -> stateSupplier.get().redstoneMode().getAccentColorArgb())
                .setBottomRight("power",
                        (c, x, y, s, h) -> SideTabRail.drawPowerIcon(c, x, y, s, stateSupplier.get().enabled(), h),
                        () -> {
                            boolean on = stateSupplier.get().enabled();
                            return List.of(
                                    on ? "State: ON (Active)" : "State: OFF (Frozen)",
                                    on ? "Click to freeze energy bank" : "Click to resume"
                            );
                        },
                        () -> onToggleEnabled.accept(!stateSupplier.get().enabled()),
                        () -> stateSupplier.get().enabled() ? 0xFF1E5631 : 0xFF6B1E1E)
                .applyDecorators(decorators);
    }

    private static List<String> buildBarTooltip(ViewState s) {
        double pct = s.ratio() * 100.0;
        return List.of(
                JkeUnits.formatJke(s.storedFe()) + " / " + JkeUnits.formatJke(s.capacityFe())
                        + String.format(" (%.1f%%)", pct),
                "In: +" + JkeUnits.formatJkeRate(s.inputFePerTick()) + " / " + JkeUnits.formatJkeRate(s.maxInputFePerTick()),
                "Out: -" + JkeUnits.formatJkeRate(s.outputFePerTick()) + " / " + JkeUnits.formatJkeRate(s.maxOutputFePerTick())
        );
    }

    public int getActiveTab() { return activeTab; }
    public void setActiveTab(int activeTab) { this.activeTab = Math.max(0, Math.min(2, activeTab)); }
    private final int leftPos;
    private final int topPos;

    public EquipmentRailWidget getEquipmentRail() { return equipmentRail; }

    /** Returns extra screen-space bounds (flush side tabs + 2+5 Equipment/Charge rail) for JEI. */
    public List<GuiRect> getExtraGuiBounds() {
        List<GuiRect> rects = new java.util.ArrayList<>(sideRail.getExtraGuiBounds());
        rects.add(equipmentRail.getBounds());
        return rects;
    }

    public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
        root.render(canvas, mouseX, mouseY, partialTick);
        // Main Capacitor Player Inventory (3x9 + hotbar 9x1)
        canvas.drawText("Inventory", leftPos + INV_X, topPos + INV_Y - 9, JkeTheme.TEXT_SECONDARY, false);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                canvas.drawSlotFrame(leftPos + INV_X + col * 18, topPos + INV_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            canvas.drawSlotFrame(leftPos + INV_X + col * 18, topPos + HOTBAR_Y);
        }

        equipmentRail.render(canvas, mouseX, mouseY);
        sideRail.render(canvas, mouseX, mouseY);
        for (OverlayDecorator dec : decorators) {
            dec.renderExtra(canvas, leftPos, topPos, mouseX, mouseY, partialTick);
        }
    }
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (sideRail.mouseClicked(mouseX, mouseY, button)) return true;
        for (OverlayDecorator dec : decorators) {
            if (dec.mouseClickedExtra(mouseX, mouseY, button)) return true;
        }
        return root.mouseClicked(mouseX, mouseY, button);
    }
    public boolean mouseScrolled(int mouseX, int mouseY, double delta) { return root.mouseScrolled(mouseX, mouseY, delta); }
}
