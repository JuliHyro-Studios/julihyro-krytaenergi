package com.julihyro.jke.api.energy;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Conversion, formatting, and extensible display-unit registry between FE (backend unit)
 * and user-selectable display units (built-in: JKE / FE / RF; addons may register more such as EU or AE).
 *
 * <p>Core rule: {@code 1 JKE = 100 FE}, {@code 1 RF = 1 FE}.
 */
public final class JkeUnits {
    public static final long FE_PER_JKE = 100L;

    /**
     * Descriptor for a displayable energy unit registered in {@link JkeUnits}.
     * Addons can register new units with custom conversion ratios and 16x16 icon textures.
     */
    public record EnergyUnitDefinition(
            String id,
            String symbol,
            double fePerUnit,
            int accentColorArgb,
            String iconTexture
    ) {
        public EnergyUnitDefinition {
            if (id == null || id.isBlank()) throw new IllegalArgumentException("Unit id cannot be blank");
            if (symbol == null || symbol.isBlank()) symbol = id.toUpperCase(Locale.ROOT);
            if (fePerUnit <= 0.0 || !Double.isFinite(fePerUnit)) {
                throw new IllegalArgumentException("fePerUnit must be positive finite");
            }
            if (iconTexture == null || iconTexture.isBlank()) {
                iconTexture = "jke:textures/gui/icons/energy_unit_fe.png";
            }
        }
    }

    public enum EnergyDisplayUnit {
        JKE("jke", "JKE", 100.0, 0xFFB8860B, "jke:textures/gui/icons/energy_unit_jke.png"),
        FE("fe", "FE", 1.0, 0xFF0284C7, "jke:textures/gui/icons/energy_unit_fe.png"),
        RF("rf", "RF", 1.0, 0xFFB91C1C, "jke:textures/gui/icons/energy_unit_rf.png");

        private final String id;
        private final String symbol;
        private final double fePerUnit;
        private final int accentColorArgb;
        private final String iconTexture;

        EnergyDisplayUnit(String id, String symbol, double fePerUnit, int accentColorArgb, String iconTexture) {
            this.id = id;
            this.symbol = symbol;
            this.fePerUnit = fePerUnit;
            this.accentColorArgb = accentColorArgb;
            this.iconTexture = iconTexture;
        }

        public String getId() { return id; }
        public String getSymbol() { return symbol; }
        public double getFePerUnit() { return fePerUnit; }
        public int getAccentColorArgb() { return accentColorArgb; }
        public String getIconTexture() { return iconTexture; }

        public EnergyUnitDefinition toDefinition() {
            return new EnergyUnitDefinition(id, symbol, fePerUnit, accentColorArgb, iconTexture);
        }

        public EnergyDisplayUnit next() {
            EnergyDisplayUnit[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }
    }

    private static final CopyOnWriteArrayList<EnergyUnitDefinition> REGISTERED_UNITS = new CopyOnWriteArrayList<>(
            List.of(
                    EnergyDisplayUnit.JKE.toDefinition(),
                    EnergyDisplayUnit.FE.toDefinition(),
                    EnergyDisplayUnit.RF.toDefinition()
            )
    );

    private static volatile EnergyUnitDefinition activeUnit = REGISTERED_UNITS.get(0);

    private static final DecimalFormat COMPACT_FMT =
            new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US));

    private JkeUnits() {}

    /**
     * Registers a new display energy unit (or replaces an existing one with the same {@code id}).
     * Thread-safe and immediately visible in {@link #cycleDisplayUnit()} and unit-switcher overlays.
     */
    public static void registerDisplayUnit(EnergyUnitDefinition unit) {
        if (unit == null) return;
        for (int i = 0; i < REGISTERED_UNITS.size(); i++) {
            if (REGISTERED_UNITS.get(i).id().equalsIgnoreCase(unit.id())) {
                REGISTERED_UNITS.set(i, unit);
                if (activeUnit.id().equalsIgnoreCase(unit.id())) {
                    activeUnit = unit;
                }
                return;
            }
        }
        REGISTERED_UNITS.add(unit);
    }

    /** Returns an unmodifiable snapshot of all registered display energy units in cycle order. */
    public static List<EnergyUnitDefinition> getRegisteredDisplayUnits() {
        return Collections.unmodifiableList(new ArrayList<>(REGISTERED_UNITS));
    }

    /** Returns the currently active {@link EnergyUnitDefinition}. */
    public static EnergyUnitDefinition getActiveUnitDefinition() {
        return activeUnit;
    }

    /**
     * Returns the built-in {@link EnergyDisplayUnit} if it matches the active unit,
     * otherwise falls back to {@link EnergyDisplayUnit#JKE}.
     */
    public static EnergyDisplayUnit getDisplayUnit() {
        for (EnergyDisplayUnit u : EnergyDisplayUnit.values()) {
            if (u.id.equalsIgnoreCase(activeUnit.id())) return u;
        }
        return EnergyDisplayUnit.JKE;
    }

    /** Sets the active display unit by built-in enum. */
    public static void setDisplayUnit(EnergyDisplayUnit unit) {
        setDisplayUnitById(unit == null ? EnergyDisplayUnit.JKE.id : unit.id);
    }

    /** Sets the active display unit by registered ID (case-insensitive). */
    public static boolean setDisplayUnitById(String id) {
        if (id == null) return false;
        for (EnergyUnitDefinition def : REGISTERED_UNITS) {
            if (def.id().equalsIgnoreCase(id)) {
                activeUnit = def;
                return true;
            }
        }
        return false;
    }

    /** Advances to the next registered display unit (wraps around). */
    public static EnergyUnitDefinition cycleDisplayUnit() {
        List<EnergyUnitDefinition> units = REGISTERED_UNITS;
        if (units.isEmpty()) return activeUnit;
        int idx = 0;
        for (int i = 0; i < units.size(); i++) {
            if (units.get(i).id().equalsIgnoreCase(activeUnit.id())) {
                idx = i;
                break;
            }
        }
        activeUnit = units.get((idx + 1) % units.size());
        return activeUnit;
    }

    public static double feToJke(long fe) {
        return fe / (double) FE_PER_JKE;
    }

    public static long jkeToFe(double jke) {
        return Math.round(jke * FE_PER_JKE);
    }

    public static String format(long fe, EnergyDisplayUnit unit) {
        return format(fe, unit == null ? EnergyDisplayUnit.JKE.toDefinition() : unit.toDefinition());
    }

    public static String format(long fe, EnergyUnitDefinition unit) {
        EnergyUnitDefinition u = unit == null ? REGISTERED_UNITS.get(0) : unit;
        double value = fe / u.fePerUnit();
        double abs = Math.abs(value);
        if (abs >= 1_000_000_000.0) {
            return COMPACT_FMT.format(value / 1_000_000_000.0) + "G " + u.symbol();
        }
        if (abs >= 1_000_000.0) {
            return COMPACT_FMT.format(value / 1_000_000.0) + "M " + u.symbol();
        }
        if (abs >= 1_000.0) {
            return COMPACT_FMT.format(value / 1_000.0) + "k " + u.symbol();
        }
        return COMPACT_FMT.format(value) + " " + u.symbol();
    }

    public static String formatJke(long fe) {
        return format(fe, activeUnit);
    }

    public static String formatJkeRate(long fePerTick) {
        return format(fePerTick, activeUnit) + "/t";
    }
}
