package com.julihyro.jke.api.energy;

/**
 * Face port configuration for energy I/O.
 * Default is DISABLED on all six faces.
 */
public enum PortMode {
    DISABLED(0),
    INPUT(1),
    OUTPUT(2);

    private final int id;

    PortMode(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public PortMode next() {
        return switch (this) {
            case DISABLED -> INPUT;
            case INPUT -> OUTPUT;
            case OUTPUT -> DISABLED;
        };
    }

    public static PortMode byId(int id) {
        return switch (id) {
            case 1 -> INPUT;
            case 2 -> OUTPUT;
            default -> DISABLED;
        };
    }
}
