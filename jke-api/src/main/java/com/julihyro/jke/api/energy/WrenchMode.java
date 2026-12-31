package com.julihyro.jke.api.energy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Extensible mode descriptor for the JKE Wrench.
 *
 * <p>Configurator modes are generated dynamically from {@link PortType#getRootTypes()} so
 * any added root port channel automatically appears as {@code Configurator (<Name>)}.
 * Built-in modes ({@link #ROTATE} and {@link #EMPTY}) live outside port configuration.</p>
 */
public final class WrenchMode {
    public static final String ROTATE_ID = "rotate";
    public static final String EMPTY_ID = "empty";

    public static final WrenchMode ROTATE = new WrenchMode(ROTATE_ID, "Rotate", null, 0xFFF59E0B, true);
    public static final WrenchMode EMPTY = new WrenchMode(EMPTY_ID, "Empty", null, 0xFF94A3B8, true);

    private final String id;
    private final String displayName;
    private final PortType portType;
    private final int accentColorArgb;
    private final boolean builtIn;

    private WrenchMode(String id, String displayName, PortType portType, int accentColorArgb, boolean builtIn) {
        this.id = Objects.requireNonNull(id, "id");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.portType = portType;
        this.accentColorArgb = accentColorArgb;
        this.builtIn = builtIn;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public PortType getPortType() {
        return portType;
    }

    public int getAccentColorArgb() {
        return accentColorArgb;
    }

    public boolean isConfigurator() {
        return portType != null;
    }

    public boolean isBuiltIn() {
        return builtIn;
    }

    public boolean isRotate() {
        return ROTATE_ID.equals(id);
    }

    public boolean isEmpty() {
        return EMPTY_ID.equals(id);
    }

    public static WrenchMode forPortType(PortType type) {
        PortType root = (type == null) ? PortType.ENERGY : (type.isChild() ? type.getParent() : type);
        return new WrenchMode(
                "config:" + root.getId(),
                "Configurator (" + root.getDisplayName() + ")",
                root,
                root.getAccentColorArgb(),
                false
        );
    }

    /**
     * Dynamically builds the ordered wrench mode list: all root {@link PortType} configurator modes
     * followed by the built-in {@link #ROTATE} and {@link #EMPTY} modes.
     */
    public static List<WrenchMode> getAllModes() {
        List<WrenchMode> modes = new ArrayList<>();
        for (PortType root : PortType.getRootTypes()) {
            modes.add(forPortType(root));
        }
        modes.add(ROTATE);
        modes.add(EMPTY);
        return modes;
    }

    public static WrenchMode byId(String id) {
        if (id == null || id.isBlank()) {
            return forPortType(PortType.ENERGY);
        }
        if (ROTATE_ID.equalsIgnoreCase(id)) {
            return ROTATE;
        }
        if (EMPTY_ID.equalsIgnoreCase(id)) {
            return EMPTY;
        }
        String raw = id.startsWith("config:") ? id.substring("config:".length()) : id;
        return forPortType(PortType.byId(raw));
    }

    public WrenchMode next() {
        List<WrenchMode> all = getAllModes();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id.equalsIgnoreCase(this.id)) {
                return all.get((i + 1) % all.size());
            }
        }
        return all.get(0);
    }

    @Override
    public boolean equals(Object o) {
        return (o instanceof WrenchMode other) && this.id.equalsIgnoreCase(other.id);
    }

    @Override
    public int hashCode() {
        return id.toLowerCase().hashCode();
    }
}
