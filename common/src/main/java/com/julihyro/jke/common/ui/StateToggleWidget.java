package com.julihyro.jke.common.ui;

import com.julihyro.jke.api.ui.JkeCanvas;
import com.julihyro.jke.api.ui.JkeTheme;
import com.julihyro.jke.api.ui.JkeWidgetBuilder;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Shared reusable ON / OFF power-state toggle widget (designed to sit at the bottom-right
 * edge of any JKE Capacitor, Machine, or Addon GUI, matching {@link UpgradeOverlayController}).
 *
 * <p><b>Addon usage:</b> Instantiate with your BlockEntity's {@code isEnabled()} supplier and
 * a callback that sends a toggle packet to the server, then call {@link #render} and
 * {@link #mouseClicked} from your screen.
 */
public final class StateToggleWidget {
    public static final int DEFAULT_WIDTH = 44;
    public static final int DEFAULT_HEIGHT = 18;

    private static final int COLOR_ON_BG = 0xFF1E5631;
    private static final int COLOR_ON_HIGHLIGHT = 0xFF22C55E;
    private static final int COLOR_OFF_BG = 0xFF5C1E1E;
    private static final int COLOR_OFF_HIGHLIGHT = 0xFFEF4444;

    private final int x;
    private final int y;
    private final int width;
    private final int height;
    private final BooleanSupplier enabledSupplier;
    private final Consumer<Boolean> onToggle;
    private final String offLabel;
    private final String onLabel;

    public StateToggleWidget(
            int x,
            int y,
            BooleanSupplier enabledSupplier,
            Consumer<Boolean> onToggle
    ) {
        this(x, y, DEFAULT_WIDTH, DEFAULT_HEIGHT, enabledSupplier, onToggle, "ON", "OFF");
    }

    public StateToggleWidget(
            int x,
            int y,
            int width,
            int height,
            BooleanSupplier enabledSupplier,
            Consumer<Boolean> onToggle,
            String onLabel,
            String offLabel
    ) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.enabledSupplier = enabledSupplier;
        this.onToggle = onToggle;
        this.onLabel = onLabel;
        this.offLabel = offLabel;
    }

    public void render(JkeCanvas canvas, int mouseX, int mouseY) {
        boolean on = enabledSupplier.getAsBoolean();
        boolean hovered = isInside(mouseX, mouseY);

        canvas.drawButton(x, y, width, height, false, hovered);

        // Indicator LED bar on left side of switch
        int ledX = x + 4;
        int ledY = y + 4;
        int ledW = 5;
        int ledH = height - 8;
        canvas.fillRect(ledX, ledY, ledW, ledH, on ? COLOR_ON_BG : COLOR_OFF_BG);
        canvas.fillRect(ledX + 1, ledY + 1, ledW - 2, ledH - 2, on ? COLOR_ON_HIGHLIGHT : COLOR_OFF_HIGHLIGHT);

        String label = on ? onLabel : offLabel;
        int textColor = on ? 0xFF14532D : 0xFF7F1D1D;
        int textX = ledX + ledW + 4;
        int textY = y + (height - canvas.getFontHeight()) / 2 + 1;
        canvas.drawText(label, textX, textY, textColor, false);

        if (hovered) {
            canvas.drawTooltip(List.of(
                    on ? "State: ON (Active)" : "State: OFF (Paused/Frozen)",
                    on ? "Click to pause without losing progress." : "Click to resume operation."
            ), mouseX, mouseY);
        }
    }

    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0 || !isInside(mouseX, mouseY)) return false;
        boolean next = !enabledSupplier.getAsBoolean();
        onToggle.accept(next);
        return true;
    }

    private boolean isInside(int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    public static StateToggleWidget bottomRightOfPanel(
            int panelLeft,
            int panelTop,
            int panelWidth,
            int panelHeight,
            BooleanSupplier enabledSupplier,
            Consumer<Boolean> onToggle
    ) {
        int x = panelLeft + panelWidth + 4;
        int y = panelTop + panelHeight - DEFAULT_HEIGHT;
        return new StateToggleWidget(x, y, enabledSupplier, onToggle);
    }
}
