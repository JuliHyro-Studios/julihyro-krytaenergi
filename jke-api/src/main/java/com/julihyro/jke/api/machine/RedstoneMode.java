package com.julihyro.jke.api.machine;

/**
 * Mekanism-style Redstone control mode for JKE Capacitors, Machines, and Addon blocks.
 */
public enum RedstoneMode {
    IGNORED(0, "Ignored", 0xFF94A3B8),
    HIGH(1, "High (Signal ON)", 0xFFEF4444),
    LOW(2, "Low (Signal OFF)", 0xFF38BDF8),
    DISABLED(3, "Disabled", 0xFF475569);

    private final int id;
    private final String displayName;
    private final int accentColorArgb;

    RedstoneMode(int id, String displayName, int accentColorArgb) {
        this.id = id;
        this.displayName = displayName;
        this.accentColorArgb = accentColorArgb;
    }

    public int getId() { return id; }
    public String getDisplayName() { return displayName; }
    public int getAccentColorArgb() { return accentColorArgb; }

    public RedstoneMode next() {
        return switch (this) {
            case IGNORED -> HIGH;
            case HIGH -> LOW;
            case LOW -> DISABLED;
            case DISABLED -> IGNORED;
        };
    }

    public boolean allowsOperation(boolean hasRedstoneSignal) {
        return switch (this) {
            case IGNORED -> true;
            case HIGH -> hasRedstoneSignal;
            case LOW -> !hasRedstoneSignal;
            case DISABLED -> false;
        };
    }

    public static RedstoneMode byId(int id) {
        for (RedstoneMode m : values()) {
            if (m.id == id) return m;
        }
        return IGNORED;
    }
}
