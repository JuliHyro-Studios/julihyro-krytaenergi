package com.julihyro.jke.common.ui;

import com.julihyro.jke.api.energy.JkeUnits;
import com.julihyro.jke.api.ui.JkeScreenDecorators;
import com.julihyro.jke.api.ui.OverlayDecorator;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Built-in {@link OverlayDecorator} adding a flush display-unit toggle tab at the
 * bottom-right corner of JKE screens.
 */
public final class EnergyUnitDecorator implements OverlayDecorator {
    private static final AtomicBoolean REGISTERED = new AtomicBoolean(false);
    public static final EnergyUnitDecorator INSTANCE = new EnergyUnitDecorator();

    private EnergyUnitDecorator() {}

    /** Idempotently registers this decorator on built-in JKE screens. */
    public static void registerDefaults() {
        if (REGISTERED.compareAndSet(false, true)) {
            JkeScreenDecorators.register("capacitor", INSTANCE);
            JkeScreenDecorators.register("metallurgic_infuser", INSTANCE);
            JkeScreenDecorators.register("heat_generator", INSTANCE);
        }
    }

    @Override
    public List<SideTabSpec> getExtraSideTabs(int panelLeft, int panelTop, int panelWidth, int panelHeight) {
        return List.of(new SideTabSpec(
                "energy_unit",
                RailSide.BOTTOM_RIGHT,
                (c, x, y, s, h) -> SideTabRail.drawEnergyUnitIcon(c, x, y, s, JkeUnits.getActiveUnitDefinition(), h),
                () -> {
                    String all = JkeUnits.getRegisteredDisplayUnits().stream()
                            .map(JkeUnits.EnergyUnitDefinition::symbol)
                            .reduce((a, b) -> a + " / " + b)
                            .orElse("JKE");
                    return List.of(
                            "Unit: " + JkeUnits.getActiveUnitDefinition().symbol(),
                            "Click to cycle (" + all + ")"
                    );
                },
                JkeUnits::cycleDisplayUnit,
                () -> 0xFF3F444B
        ));
    }
}
