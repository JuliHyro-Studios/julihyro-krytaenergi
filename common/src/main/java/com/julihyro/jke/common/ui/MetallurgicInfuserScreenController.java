package com.julihyro.jke.common.ui;

import com.julihyro.jke.api.energy.JkeUnits;
import com.julihyro.jke.api.machine.AbstractMachineProcessor;
import com.julihyro.jke.api.machine.RedstoneMode;
import com.julihyro.jke.api.security.SecurityMode;
import com.julihyro.jke.api.ui.GuiRect;
import com.julihyro.jke.api.ui.JkeCanvas;
import com.julihyro.jke.api.ui.JkeScreenDecorators;
import com.julihyro.jke.api.ui.JkeTheme;
import com.julihyro.jke.api.ui.JkeWidget;
import com.julihyro.jke.api.ui.JkeWidgetBuilder;
import com.julihyro.jke.api.ui.OverlayDecorator;
import com.julihyro.jke.api.ui.SlotRole;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Shared GUI controller for the tiered Metallurgic Infuser:
 * - Left column: vertical energy bar + portable discharge slot
 * - Yellow shared Extra slots ({@code EXTRA 1} &amp; {@code EXTRA 2}) right beside the energy bar
 * - Main parallel processing lanes ({@code Input -> Arrow -> Output}), scaling from 1 to 4 columns by tier
 * - Flush icon tabs ({@link SideTabRail}) extensible via {@link JkeScreenDecorators} under {@code "metallurgic_infuser"}
 */
public final class MetallurgicInfuserScreenController {
    public static final int PANEL_HEIGHT = 216;
    public static final int MIN_PANEL_WIDTH = 228;

    // Energy bar & discharge slot (left)
    public static final int ENERGY_BAR_X = 12;
    public static final int ENERGY_BAR_Y = 28;
    public static final int SLOT_ENERGY_X = 11;
    public static final int SLOT_ENERGY_Y = 106;

    // Shared Extra slots right beside the energy bar (Yellow accent, IN-only on Extra sub-ports)
    public static final int SLOT_EXTRA_1_X = 32;
    public static final int SLOT_EXTRA_1_Y = 54;
    public static final int SLOT_EXTRA_2_X = 32;
    public static final int SLOT_EXTRA_2_Y = 82;

    // Parallel main lane geometry
    public static final int LANES_START_X = 58;
    public static final int LANE_STEP_X = 24;
    public static final int SLOT_MAIN_IN_Y = 32;
    public static final int ARROW_Y = 54;
    public static final int ARROW_H = 22;
    public static final int SLOT_MAIN_OUT_Y = 80;

    // Status card width
    private static final int STATUS_Y = 28;
    private static final int STATUS_W = 88;
    private static final int STATUS_H = 92;

    // Shared vertical inventory positions matching UpgradeOverlayController
    public static final int INV_Y = 140;
    public static final int HOTBAR_Y = 196;

    /** Computes panel width for the given parallel lane count (1..4). */
    public static int panelWidthForLanes(int laneCount) {
        int lanes = Math.max(1, Math.min(4, laneCount));
        int contentEnd = LANES_START_X + lanes * LANE_STEP_X + 6 + STATUS_W + 8;
        return Math.max(MIN_PANEL_WIDTH, contentEnd);
    }

    /** Computes centered player inventory X for the given panel width. */
    public static int invXForPanelWidth(int panelWidth) {
        return Math.max(8, (panelWidth - 162) / 2);
    }

    /** Computes the X coordinate of main lane {@code laneIndex} (0-based). */
    public static int laneX(int laneIndex) {
        return LANES_START_X + laneIndex * LANE_STEP_X;
    }

    /** Computes the X coordinate of the Status card for {@code laneCount}. */
    public static int statusXForLanes(int laneCount) {
        return LANES_START_X + Math.max(1, Math.min(4, laneCount)) * LANE_STEP_X + 6;
    }

    public record ViewState(
            String title,
            int laneCount,
            long storedFe,
            long capacityFe,
            double[] laneProgressRatios,
            int maxProgressTicks,
            double speedMultiplier,
            double efficiencyMultiplier,
            double bonusChance,
            long energyPerTickFe,
            long maxInputFePerTick,
            boolean enabled,
            int statusCode,
            SecurityMode securityMode,
            String ownerName,
            RedstoneMode redstoneMode
    ) {
        public double energyRatio() {
            return capacityFe <= 0 ? 0.0 : Math.min(1.0, (double) storedFe / capacityFe);
        }

        public double progressRatio(int lane) {
            if (laneProgressRatios == null || lane < 0 || lane >= laneProgressRatios.length) return 0.0;
            return Math.max(0.0, Math.min(1.0, laneProgressRatios[lane]));
        }

        public double maxLaneProgress() {
            if (laneProgressRatios == null || laneProgressRatios.length == 0) return 0.0;
            double m = 0.0;
            for (double d : laneProgressRatios) {
                if (d > m) m = d;
            }
            return Math.max(0.0, Math.min(1.0, m));
        }

        public AbstractMachineProcessor.Status status() {
            return enabled ? AbstractMachineProcessor.Status.byCode(statusCode) : AbstractMachineProcessor.Status.PAUSED;
        }
    }

    private final int leftPos;
    private final int topPos;
    private final int laneCount;
    private final int panelWidth;
    private final int invX;
    private final Supplier<ViewState> stateSupplier;
    private final JkeWidget root;
    private final SideTabRail sideRail;
    private final List<OverlayDecorator> decorators;

    public MetallurgicInfuserScreenController(
            int leftPos,
            int topPos,
            int laneCount,
            Supplier<ViewState> stateSupplier,
            Runnable onOpenUpgradeOverlay,
            Consumer<Boolean> onToggleEnabled,
            Runnable onOpenSideConfig,
            Runnable onOpenSecurity,
            Runnable onCycleRedstone
    ) {
        this.leftPos = leftPos;
        this.topPos = topPos;
        this.laneCount = Math.max(1, Math.min(4, laneCount));
        this.panelWidth = panelWidthForLanes(this.laneCount);
        this.invX = invXForPanelWidth(this.panelWidth);
        this.stateSupplier = stateSupplier;
        EnergyUnitDecorator.registerDefaults();
        this.decorators = new java.util.ArrayList<>(JkeScreenDecorators.get("metallurgic_infuser"));

        int statusX = statusXForLanes(this.laneCount);
        JkeWidget statusCard = JkeWidgetBuilder.panel(leftPos + statusX, topPos + STATUS_Y, STATUS_W, STATUS_H)
                .inner()
                .add(JkeWidgetBuilder.label(leftPos + statusX + 6, topPos + STATUS_Y + 6,
                        () -> "Status", JkeTheme.ACCENT_GOLD_DARK))
                .add(JkeWidgetBuilder.label(leftPos + statusX + 6, topPos + STATUS_Y + 19,
                        () -> stateSupplier.get().status().getDisplayName(),
                        () -> statusColor(stateSupplier.get().status())))
                .add(JkeWidgetBuilder.label(leftPos + statusX + 6, topPos + STATUS_Y + 34,
                        () -> String.format("Spd: %.2fx", stateSupplier.get().speedMultiplier()),
                        JkeTheme.TEXT_PRIMARY))
                .add(JkeWidgetBuilder.label(leftPos + statusX + 6, topPos + STATUS_Y + 46,
                        () -> String.format("Eff: %.0f%%", stateSupplier.get().efficiencyMultiplier() * 100.0),
                        JkeTheme.TEXT_PRIMARY))
                .add(JkeWidgetBuilder.label(leftPos + statusX + 6, topPos + STATUS_Y + 58,
                        () -> "Use: " + JkeUnits.formatJkeRate(stateSupplier.get().energyPerTickFe()),
                        JkeTheme.PORT_OUTPUT_TEXT))
                .add(JkeWidgetBuilder.label(leftPos + statusX + 6, topPos + STATUS_Y + 70,
                        () -> "Max: " + JkeUnits.formatJkeRate(stateSupplier.get().maxInputFePerTick()),
                        JkeTheme.PORT_INPUT_TEXT))
                .add(JkeWidgetBuilder.label(leftPos + statusX + 6, topPos + STATUS_Y + 81,
                        () -> "Lanes: " + this.laneCount,
                        JkeTheme.TEXT_SECONDARY))
                .build();

        String panelTitle = stateSupplier.get().title();
        this.root = JkeWidgetBuilder.panel(leftPos, topPos, panelWidth, PANEL_HEIGHT)
                .title(panelTitle == null || panelTitle.isBlank() ? "Metallurgic Infuser" : panelTitle)
                .add(JkeWidgetBuilder.energyBarVertical(
                        leftPos + ENERGY_BAR_X, topPos + ENERGY_BAR_Y, 14, 74,
                        () -> stateSupplier.get().energyRatio(),
                        () -> {
                            ViewState s = stateSupplier.get();
                            return List.of(
                                    JkeUnits.formatJke(s.storedFe()) + " / " + JkeUnits.formatJke(s.capacityFe()),
                                    String.format("%.1f%%", s.energyRatio() * 100.0),
                                    "Max In: " + JkeUnits.formatJkeRate(s.maxInputFePerTick()),
                                    String.format("Bonus: %.0f%%", s.bonusChance() * 100.0)
                            );
                        }))
                .add(statusCard)
                .add(JkeWidgetBuilder.label(leftPos + invX, topPos + 130, () -> "Inventory", JkeTheme.TEXT_SECONDARY))
                .build();

        this.sideRail = new SideTabRail(leftPos, topPos, panelWidth, PANEL_HEIGHT)
                .addLeft("side_config", () -> true,
                        SideTabRail::drawSideConfigIcon,
                        () -> List.of("Side Config", "Configure Energy, Item & Extra ports"),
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
                                    on ? "State: ON (Active)" : "State: OFF (Paused)",
                                    on ? "Click to pause (keeps progress)" : "Click to resume"
                            );
                        },
                        () -> onToggleEnabled.accept(!stateSupplier.get().enabled()),
                        () -> stateSupplier.get().enabled() ? 0xFF1E5631 : 0xFF6B1E1E)
                .applyDecorators(decorators);
    }

    private static int statusColor(AbstractMachineProcessor.Status status) {
        return switch (status) {
            case WORKING -> 0xFF15803D;
            case NO_POWER -> 0xFFB45309;
            case OUTPUT_FULL -> 0xFFB91C1C;
            case PAUSED -> 0xFF7F1D1D;
            case IDLE -> JkeTheme.TEXT_SECONDARY;
        };
    }

    public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
        root.render(canvas, mouseX, mouseY, partialTick);

        // Portable energy discharge slot below energy bar
        canvas.drawColoredSlot(leftPos + SLOT_ENERGY_X, topPos + SLOT_ENERGY_Y, SlotRole.ENERGY_DISCHARGE);

        // Yellow Extra 1 & Extra 2 slots beside the energy bar
        canvas.drawText("E1", leftPos + SLOT_EXTRA_1_X + 3, topPos + SLOT_EXTRA_1_Y - 9, 0xFFCA8A04, false);
        canvas.drawColoredSlot(leftPos + SLOT_EXTRA_1_X, topPos + SLOT_EXTRA_1_Y, SlotRole.EXTRA_1);
        canvas.drawText("E2", leftPos + SLOT_EXTRA_2_X + 3, topPos + SLOT_EXTRA_2_Y - 9, 0xFFCA8A04, false);
        canvas.drawColoredSlot(leftPos + SLOT_EXTRA_2_X, topPos + SLOT_EXTRA_2_Y, SlotRole.EXTRA_2);

        // Parallel Main lanes (Input -> Arrow -> Output)
        ViewState state = stateSupplier.get();
        for (int i = 0; i < laneCount; i++) {
            int lx = laneX(i);
            canvas.drawColoredSlot(leftPos + lx, topPos + SLOT_MAIN_IN_Y, SlotRole.INPUT);
            canvas.drawProgressArrowDown(leftPos + lx + 2, topPos + ARROW_Y, 14, ARROW_H, state.progressRatio(i));
            canvas.drawColoredSlot(leftPos + lx, topPos + SLOT_MAIN_OUT_Y, SlotRole.OUTPUT);
        }

        // Player inventory grid (9x3 + hotbar 9x1)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                canvas.drawSlotFrame(leftPos + invX + col * 18, topPos + INV_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            canvas.drawSlotFrame(leftPos + invX + col * 18, topPos + HOTBAR_Y);
        }

        sideRail.render(canvas, mouseX, mouseY);

        for (OverlayDecorator dec : decorators) {
            dec.renderExtra(canvas, leftPos, topPos, mouseX, mouseY, partialTick);
        }
    }

    /** Attaches a per-screen {@link OverlayDecorator} (for example, {@link AutoSortDecorator}). */
    public MetallurgicInfuserScreenController attachDecorator(OverlayDecorator decorator) {
        if (decorator != null) {
            this.decorators.add(decorator);
            this.sideRail.applyDecorators(List.of(decorator));
        }
        return this;
    }

    /** Returns extra screen-space bounds (flush side tabs) so JEI never overlaps them. */
    public List<GuiRect> getExtraGuiBounds() {
        return sideRail.getExtraGuiBounds();
    }

    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (sideRail.mouseClicked(mouseX, mouseY, button)) return true;
        for (OverlayDecorator dec : decorators) {
            if (dec.mouseClickedExtra(mouseX, mouseY, button)) return true;
        }
        return root.mouseClicked(mouseX, mouseY, button);
    }
}
