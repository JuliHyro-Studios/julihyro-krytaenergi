package com.julihyro.jke.api.security;

/**
 * Multiplayer access control mode for JKE blocks implementing {@link ISecurable}.
 */
public enum SecurityMode {
    PUBLIC(0, "Public", 0xFF22C55E),
    PRIVATE(1, "Private", 0xFFEF4444),
    TRUSTED(2, "Trusted", 0xFFF59E0B);

    private final int id;
    private final String displayName;
    private final int accentColorArgb;

    SecurityMode(int id, String displayName, int accentColorArgb) {
        this.id = id;
        this.displayName = displayName;
        this.accentColorArgb = accentColorArgb;
    }

    public int getId() { return id; }
    public String getDisplayName() { return displayName; }
    public int getAccentColorArgb() { return accentColorArgb; }

    public SecurityMode next() {
        return switch (this) {
            case PUBLIC -> PRIVATE;
            case PRIVATE -> TRUSTED;
            case TRUSTED -> PUBLIC;
        };
    }

    public static SecurityMode byId(int id) {
        for (SecurityMode m : values()) {
            if (m.id == id) return m;
        }
        return PUBLIC;
    }
}
