package com.julihyro.jke.api.energy;

import java.util.ArrayList;
import java.util.List;

/**
 * Port channel categories configurable via JKE Wrench modes and block capability handlers.
 * Supports hierarchical parent-child channels: for example, {@link #EXTRA_1} and {@link #EXTRA_2}
 * are child sub-ports under {@link #ITEM}.
 *
 * <p>Root ports (where {@link #isChild()} is {@code false}) are shown as top-level tabs in Side Config
 * and Wrench modes. Child sub-ports are cycled within their parent port only on blocks that declare
 * support for them via {@link IPortConfigurable#supportsPortType(PortType)}.
 */
public enum PortType {
    ENERGY("energy", "Energy", "EN", null, 0xFF38BDF8),
    ITEM("item", "Item", "IT", null, 0xFFE2E8F0),
    EXTRA_1("extra_1", "Extra 1", "E1", ITEM, 0xFFFACC15),
    EXTRA_2("extra_2", "Extra 2", "E2", ITEM, 0xFFEAB308);

    private final String id;
    private final String displayName;
    private final String shortLabel;
    private final PortType parent;
    private final int accentColorArgb;

    PortType(String id, String displayName, String shortLabel, PortType parent, int accentColorArgb) {
        this.id = id;
        this.displayName = displayName;
        this.shortLabel = shortLabel;
        this.parent = parent;
        this.accentColorArgb = accentColorArgb;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Short compact label for Side Config face tiles (e.g. {@code "E1"}, {@code "E2"}). */
    public String getShortLabel() {
        return shortLabel;
    }

    /** Returns the parent channel if this is a child sub-port, otherwise {@code null}. */
    public PortType getParent() {
        return parent;
    }

    /** Returns {@code true} if this port is a child sub-port under another {@link PortType}. */
    public boolean isChild() {
        return parent != null;
    }

    /** Accent color (ARGB) used in Side Config indicators and GUI borders. */
    public int getAccentColorArgb() {
        return accentColorArgb;
    }

    /** Returns all root (non-child) port channels suitable for top-level Wrench / Side Config tabs. */
    public static List<PortType> getRootTypes() {
        List<PortType> out = new ArrayList<>();
        for (PortType t : values()) {
            if (!t.isChild()) {
                out.add(t);
            }
        }
        return out;
    }

    /** Returns all child sub-ports registered directly under {@code parent}. */
    public static List<PortType> getChildrenOf(PortType parent) {
        List<PortType> out = new ArrayList<>();
        if (parent == null) return out;
        for (PortType t : values()) {
            if (t.parent == parent) {
                out.add(t);
            }
        }
        return out;
    }

    /** Cycles forward through root (non-child) port types only. */
    public PortType nextRoot() {
        List<PortType> roots = getRootTypes();
        PortType base = this.isChild() ? this.parent : this;
        int idx = roots.indexOf(base);
        if (idx < 0) return ENERGY;
        return roots.get((idx + 1) % roots.size());
    }

    public PortType next() {
        PortType[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static PortType byId(String id) {
        if (id == null) return ENERGY;
        for (PortType t : values()) {
            if (t.id.equalsIgnoreCase(id)) {
                return t;
            }
        }
        return ENERGY;
    }
}
