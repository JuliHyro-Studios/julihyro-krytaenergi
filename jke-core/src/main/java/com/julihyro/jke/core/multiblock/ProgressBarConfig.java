package com.julihyro.jke.core.multiblock;

import com.julihyro.jke.api.energy.JkeFace;

/**
 * Toggle flags for horizontal Progress Bar rendering (North, South, East, West).
 */
public final class ProgressBarConfig {
    private boolean north;
    private boolean south;
    private boolean east;
    private boolean west;

    public ProgressBarConfig(boolean north, boolean south, boolean east, boolean west) {
        this.north = north;
        this.south = south;
        this.east = east;
        this.west = west;
    }

    public static ProgressBarConfig allEnabled() {
        return new ProgressBarConfig(true, true, true, true);
    }

    public static ProgressBarConfig singleFacingOnly(JkeFace facing) {
        return new ProgressBarConfig(
                facing == JkeFace.NORTH,
                facing == JkeFace.SOUTH,
                facing == JkeFace.EAST,
                facing == JkeFace.WEST
        );
    }

    public boolean isEnabled(JkeFace face) {
        return switch (face) {
            case NORTH -> north;
            case SOUTH -> south;
            case EAST -> east;
            case WEST -> west;
            default -> false;
        };
    }

    public void setEnabled(JkeFace face, boolean enabled) {
        switch (face) {
            case NORTH -> this.north = enabled;
            case SOUTH -> this.south = enabled;
            case EAST -> this.east = enabled;
            case WEST -> this.west = enabled;
            default -> {}
        }
    }

    public ProgressBarConfig copy() {
        return new ProgressBarConfig(north, south, east, west);
    }

    public void copyFrom(ProgressBarConfig other) {
        this.north = other.north;
        this.south = other.south;
        this.east = other.east;
        this.west = other.west;
    }
}
