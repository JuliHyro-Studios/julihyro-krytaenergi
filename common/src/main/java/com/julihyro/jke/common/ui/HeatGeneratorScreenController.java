package com.julihyro.jke.common.ui;

import com.julihyro.jke.api.energy.JkeUnits;
import com.julihyro.jke.api.generator.AbstractGeneratorProcessor;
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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Shared 3-column GUI controller for JKE Heat Generators:
 * - Left: fuel input slot ({@link SlotRole#INPUT})
 * - Center: vertical hot fluid gauge ({@code mB / maxMb} tooltip on hover)
 * - Right: vertical energy bar matching {@link MetallurgicInfuserScreenController} + charge slot
 * - Flush icon tabs ({@link SideTabRail}) extensible via {@link JkeScreenDecorators} under {@code "heat_generator"}
 */
public final class HeatGeneratorScreenController {
    public static final int PANEL_WIDTH = 228;
    public static final int PANEL_HEIGHT = 216;

    // Left: fuel input slot
    public static final int SLOT_FUEL_X = 24;
    public static final int SLOT_FUEL_Y = 60;

    // Center: hot fluid vertical gauge
    public static final int TANK_X = 68;
    public static final int TANK_Y = 28;
    public static final int TANK_W = 24;
    public static final int TANK_H = 74;

    // Status card (between tank and energy bar)
    public static final int STATUS_X = 100;
    public static final int STATUS_Y = 28;
    public static final int STATUS_W = 90;
    public static final int STATUS_H = 74;

    // Right: vertical energy bar & charge slot (same visual style as MetallurgicInfuser)
    public static final int ENERGY_BAR_X = 198;
    public static final int ENERGY_BAR_Y = 28;
    public static final int ENERGY_BAR_W = 14;
    public static final int ENERGY_BAR_H = 74;
    public static final int SLOT_CHARGE_X = 197;
    public static final int SLOT_CHARGE_Y = 106;

    // Player inventory (centered)
    public static final int INV_X = 32;
    public static final int INV_Y = 140;
    public static final int HOTBAR_Y = 196;

    public record ViewState(
            String title,
            long storedFe,
            long capacityFe,
            int storedMb,
            int maxMb,
            long currentFePerTick,
            int currentMbPerTick,
            long maxOutputFe,
            boolean enabled,
            int statusCode,
            SecurityMode securityMode,
            String ownerName,
            RedstoneMode redstoneMode
    ) {
        public double energyRatio() {
            return capacityFe <= 0 ? 0.0 : Math.min(1.0, (double) storedFe / capacityFe);
        }

        public AbstractGeneratorProcessor.Status status() {
            return enabled ? AbstractGeneratorProcessor.Status.byCode(statusCode) : AbstractGeneratorProcessor.Status.PAUSED;
        }
    }

    private final int leftPos;
    private final int topPos;
    private final Supplier<ViewState> stateSupplier;
    private final JkeWidget root;
    private final SideTabRail sideRail;
    @FunctionalInterface
    public interface TankFluidRenderer {
        /**
         * Renders the real fluid sprite inside the tank bounds ({@code x, y, width, height}).
         */
        void render(int x, int y, int width, int height, double fillRatio);
    }

    private final List<OverlayDecorator> decorators;
    private TankFluidRenderer tankFluidRenderer;

    public HeatGeneratorScreenController setTankFluidRenderer(TankFluidRenderer renderer) {
        this.tankFluidRenderer = renderer;
        return this;
    }

    public HeatGeneratorScreenController(
            int leftPos,
            int topPos,
            Supplier<ViewState> stateSupplier,
            Runnable onOpenUpgradeOverlay,
            Consumer<Boolean> onToggleEnabled,
            Runnable onOpenSideConfig,
            Runnable onOpenSecurity,
            Runnable onCycleRedstone
    ) {
        this.leftPos = leftPos;
        this.topPos = topPos;
        this.stateSupplier = stateSupplier;
        EnergyUnitDecorator.registerDefaults();
        this.decorators = new ArrayList<>(JkeScreenDecorators.get("heat_generator"));

        JkeWidget statusCard = JkeWidgetBuilder.panel(leftPos + STATUS_X, topPos + STATUS_Y, STATUS_W, STATUS_H)
                .inner()
                .add(JkeWidgetBuilder.label(leftPos + STATUS_X + 6, topPos + STATUS_Y + 6,
                        () -> "Status", JkeTheme.ACCENT_GOLD_DARK))
                .add(JkeWidgetBuilder.label(leftPos + STATUS_X + 6, topPos + STATUS_Y + 19,
                        () -> stateSupplier.get().status().getDisplayName(),
                        () -> statusColor(stateSupplier.get().status())))
                .add(JkeWidgetBuilder.label(leftPos + STATUS_X + 6, topPos + STATUS_Y + 34,
                        () -> "+" + JkeUnits.formatJkeRate(stateSupplier.get().currentFePerTick()),
                        0xFF15803D))
                .add(JkeWidgetBuilder.label(leftPos + STATUS_X + 6, topPos + STATUS_Y + 47,
                        () -> "-" + stateSupplier.get().currentMbPerTick() + " mB/t",
                        0xFFEA580C))
                .add(JkeWidgetBuilder.label(leftPos + STATUS_X + 6, topPos + STATUS_Y + 60,
                        () -> "Out: " + JkeUnits.formatJkeRate(stateSupplier.get().maxOutputFe()),
                        JkeTheme.TEXT_SECONDARY))
                .build();

        String panelTitle = stateSupplier.get().title();
        this.root = JkeWidgetBuilder.panel(leftPos, topPos, PANEL_WIDTH, PANEL_HEIGHT)
                .title(panelTitle == null || panelTitle.isBlank() ? "Heat Generator" : panelTitle)
                .add(JkeWidgetBuilder.energyBarVertical(
                        leftPos + ENERGY_BAR_X, topPos + ENERGY_BAR_Y, ENERGY_BAR_W, ENERGY_BAR_H,
                        () -> stateSupplier.get().energyRatio(),
                        () -> {
                            ViewState s = stateSupplier.get();
                            return List.of(
                                    JkeUnits.formatJke(s.storedFe()) + " / " + JkeUnits.formatJke(s.capacityFe()),
                                    String.format("%.1f%%", s.energyRatio() * 100.0),
                                    "Generating: +" + JkeUnits.formatJkeRate(s.currentFePerTick()),
                                    "Max Out: " + JkeUnits.formatJkeRate(s.maxOutputFe())
                            );
                        }))
                .add(statusCard)
                .add(JkeWidgetBuilder.label(leftPos + SLOT_FUEL_X - 4, topPos + SLOT_FUEL_Y - 11,
                        () -> "Fuel", JkeTheme.TEXT_SECONDARY))
                .add(JkeWidgetBuilder.label(leftPos + INV_X, topPos + INV_Y - 11,
                        () -> "Inventory", JkeTheme.TEXT_SECONDARY))
                .build();

        this.sideRail = new SideTabRail(leftPos, topPos, PANEL_WIDTH, PANEL_HEIGHT)
                .addLeft("side_config", () -> true,
                        SideTabRail::drawSideConfigIcon,
                        () -> List.of("Side Config", "Energy (OUT) / Item (IN)"),
                        onOpenSideConfig,
                        () -> JkeTheme.VANILLA_BG)
                .addRight("upgrades", () -> true,
                        SideTabRail::drawUpgradeIcon,
                        () -> List.of("Upgrades", "Manage installed cards"),
                        onOpenUpgradeOverlay,
                        () -> JkeTheme.VANILLA_BG)
                .addRight("security", () -> true,
                        (c, x, y, s, h) -> SideTabRail.drawSecurityIcon(c, x, y, s, stateSupplier.get().securityMode(), h),
                        () -> {
                            ViewState st = stateSupplier.get();
                            String owner = (st.ownerName() == null || st.ownerName().isEmpty()) ? "Unclaimed" : st.ownerName();
                            return List.of(
                                    "Security: " + st.securityMode().getDisplayName(),
                                    "Owner: " + owner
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
                                    on ? "Click to pause" : "Click to resume"
                            );
                        },
                        () -> onToggleEnabled.accept(!stateSupplier.get().enabled()),
                        () -> stateSupplier.get().enabled() ? 0xFF1E5631 : 0xFF6B1E1E)
                .applyDecorators(decorators);
    }

    private static int statusColor(AbstractGeneratorProcessor.Status status) {
        return switch (status) {
            case GENERATING -> 0xFF15803D;
            case BUFFER_FULL -> 0xFFB45309;
            case PAUSED -> 0xFF7F1D1D;
            case IDLE -> JkeTheme.TEXT_SECONDARY;
        };
    }

    public void render(JkeCanvas canvas, int mouseX, int mouseY, float partialTick) {
        root.render(canvas, mouseX, mouseY, partialTick);

        // Fuel input slot (red) & charge slot (cyan)
        canvas.drawColoredSlot(leftPos + SLOT_FUEL_X, topPos + SLOT_FUEL_Y, SlotRole.INPUT);
        canvas.drawColoredSlot(leftPos + SLOT_CHARGE_X, topPos + SLOT_CHARGE_Y, SlotRole.ENERGY_CHARGE);

        // Arrow from fuel slot toward fluid tank
        canvas.drawText(">", leftPos + SLOT_FUEL_X + 27, topPos + SLOT_FUEL_Y + 5, 0xFFEA580C, false);

        // Vertical hot fluid gauge (center)
        int tx = leftPos + TANK_X;
        int ty = topPos + TANK_Y;
        canvas.drawRecessedBevel(tx, ty, TANK_W, TANK_H, 0xFF2B2220);
        ViewState st = stateSupplier.get();
        double ratio = st.maxMb() <= 0 ? 0.0 : Math.min(1.0, (double) st.storedMb() / st.maxMb());
        if (ratio > 0.0) {
            int innerW = TANK_W - 4;
            int innerH = TANK_H - 4;
            if (tankFluidRenderer != null) {
                tankFluidRenderer.render(tx + 2, ty + 2, innerW, innerH, ratio);
            } else {
                int fillH = Math.max(1, (int) Math.round(innerH * ratio));
                int fy = ty + 2 + (innerH - fillH);
                canvas.fillRect(tx + 2, fy, innerW, fillH, 0xE6CF5B13);
                canvas.fillRect(tx + 2, fy, innerW, Math.min(2, fillH), 0xE6F49725);
            }
        }
        // Subtle vertical glass sheen & gauge tick marks
        canvas.fillRect(tx + 3, ty + 2, 2, TANK_H - 4, 0x1EFFFFFF);
        for (int i = 1; i <= 3; i++) {
            int tickY = ty + (TANK_H * i) / 4;
            canvas.fillRect(tx + 2, tickY, 6, 1, 0x80FFFFFF);
        }

        // Player inventory grid (9x3 + hotbar)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                canvas.drawSlotFrame(leftPos + INV_X + col * 18, topPos + INV_Y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            canvas.drawSlotFrame(leftPos + INV_X + col * 18, topPos + HOTBAR_Y);
        }

        sideRail.render(canvas, mouseX, mouseY);

        for (OverlayDecorator dec : decorators) {
            dec.renderExtra(canvas, leftPos, topPos, mouseX, mouseY, partialTick);
        }

        // Hover tooltip for hot fluid gauge
        if (mouseX >= tx && mouseX < tx + TANK_W && mouseY >= ty && mouseY < ty + TANK_H) {
            canvas.drawTooltip(List.of(
                    "Hot Fluid Tank",
                    st.storedMb() + " / " + st.maxMb() + " mB",
                    "Consumption: " + st.currentMbPerTick() + " mB/t"
            ), mouseX, mouseY);
        }
    }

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
