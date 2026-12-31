package com.julihyro.jke.api.multiblock;

/**
 * Horizontal footprint (width x depth). Matches either orientation (e.g. 4x3 and 3x4).
 */
public record Footprint(int width, int depth) {
    public Footprint {
        if (width < 1 || depth < 1) {
            throw new IllegalArgumentException("Footprint dimensions must be >= 1");
        }
    }

    public boolean matches(int w, int d) {
        return (width == w && depth == d) || (width == d && depth == w);
    }

    @Override
    public String toString() {
        return width + "x" + depth;
    }
}
