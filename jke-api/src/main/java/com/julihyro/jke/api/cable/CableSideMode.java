package com.julihyro.jke.api.cable;

/**
 * Per-side transfer configuration stored persistently on a cable node.
 *
 * <p>Unlike transient neighbor connectivity, a side's {@code CableSideMode} is retained
 * for the entire lifetime of the cable block—even when an adjacent block is broken or
 * rejects the cable's channel data.</p>
 */
public enum CableSideMode {
    /** Seamless connection participating in normal bidirectional flow. */
    NORMAL(0, "NORMAL"),
    /** Explicitly pulls data from the adjacent block into the cable network. */
    INPUT(1, "INPUT (PULL)"),
    /** Explicitly pushes data from the cable network into the adjacent block. */
    OUTPUT(2, "OUTPUT (PUSH)"),
    /** Disconnected manually; cable will not connect or transfer on this side. */
    DISABLED(3, "DISABLED");

    private final int id;
    private final String displayName;

    CableSideMode(int id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public int getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean allowsConnection() {
        return this != DISABLED;
    }

    public CableSideMode next() {
        return switch (this) {
            case NORMAL -> INPUT;
            case INPUT -> OUTPUT;
            case OUTPUT -> DISABLED;
            case DISABLED -> NORMAL;
        };
    }

    public static CableSideMode byId(int id) {
        return switch (id) {
            case 1 -> INPUT;
            case 2 -> OUTPUT;
            case 3 -> DISABLED;
            default -> NORMAL;
        };
    }
}
