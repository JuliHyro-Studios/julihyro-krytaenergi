package com.julihyro.jke.api.energy;

/**
 * Loader-agnostic 6-face direction enum.
 */
public enum JkeFace {
    DOWN(0, -1, 0, false),
    UP(0, 1, 0, false),
    NORTH(0, 0, -1, true),
    SOUTH(0, 0, 1, true),
    WEST(-1, 0, 0, true),
    EAST(1, 0, 0, true);

    private final int dx;
    private final int dy;
    private final int dz;
    private final boolean horizontal;

    JkeFace(int dx, int dy, int dz, boolean horizontal) {
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.horizontal = horizontal;
    }

    public int dx() { return dx; }
    public int dy() { return dy; }
    public int dz() { return dz; }
    public boolean isHorizontal() { return horizontal; }

    public JkeFace opposite() {
        return switch (this) {
            case DOWN -> UP;
            case UP -> DOWN;
            case NORTH -> SOUTH;
            case SOUTH -> NORTH;
            case WEST -> EAST;
            case EAST -> WEST;
        };
    }

    public static final JkeFace[] HORIZONTALS = {NORTH, SOUTH, WEST, EAST};
}
