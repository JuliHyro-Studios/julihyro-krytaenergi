package com.julihyro.jke.common.ui;

import com.julihyro.jke.api.ui.JkeCanvas;
import com.julihyro.jke.api.ui.OverlayDecorator;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Reusable {@link OverlayDecorator} adding a flush Auto-Sort toggle tab to multi-lane machine screens.
 * Only renders when {@code supportedSupplier.getAsBoolean()} is {@code true} (for example, lane count &gt;= 2).
 */
public final class AutoSortDecorator implements OverlayDecorator {
    private final BooleanSupplier supportedSupplier;
    private final BooleanSupplier enabledSupplier;
    private final Consumer<Boolean> onToggle;

    public AutoSortDecorator(
            BooleanSupplier supportedSupplier,
            BooleanSupplier enabledSupplier,
            Consumer<Boolean> onToggle
    ) {
        this.supportedSupplier = supportedSupplier;
        this.enabledSupplier = enabledSupplier;
        this.onToggle = onToggle;
    }

    @Override
    public List<SideTabSpec> getExtraSideTabs(int panelLeft, int panelTop, int panelWidth, int panelHeight) {
        if (!supportedSupplier.getAsBoolean()) {
            return List.of();
        }
        return List.of(new SideTabSpec(
                "auto_sort",
                RailSide.RIGHT,
                this::drawSortIcon,
                () -> {
                    boolean on = enabledSupplier.getAsBoolean();
                    return List.of(
                            on ? "Auto-Sort: ON" : "Auto-Sort: OFF",
                            "Balances matching items across input lanes."
                    );
                },
                () -> onToggle.accept(!enabledSupplier.getAsBoolean()),
                () -> enabledSupplier.getAsBoolean() ? 0xFF15803D : 0xFF475569
        ));
    }

    private void drawSortIcon(JkeCanvas canvas, int x, int y, int size, boolean hovered) {
        boolean on = enabledSupplier.getAsBoolean();
        int color = on ? 0xFF86EFAC : (hovered ? 0xFFFFFFFF : 0xFFCBD5E1);
        int cx = x + size / 2;
        int cy = y + size / 2;
        // Three horizontal balanced lane bars + vertical arrow accent
        canvas.fillRect(cx - 5, cy - 4, 10, 2, color);
        canvas.fillRect(cx - 3, cy - 1, 6, 2, color);
        canvas.fillRect(cx - 5, cy + 2, 10, 2, color);
    }
}
