package com.julihyro.jke.api.multiblock;

import com.julihyro.jke.api.energy.JkeFace;

/**
 * Axis-aligned bounding box of a formed multiblock structure.
 */
public record MultiblockBounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    public int width() { return maxX - minX + 1; }
    public int height() { return maxY - minY + 1; }
    public int depth() { return maxZ - minZ + 1; }
    public int volume() { return width() * height() * depth(); }

    public BlockCoord origin() {
        return new BlockCoord(minX, minY, minZ);
    }

    public boolean contains(BlockCoord coord) {
        return coord.x() >= minX && coord.x() <= maxX
                && coord.y() >= minY && coord.y() <= maxY
                && coord.z() >= minZ && coord.z() <= maxZ;
    }

    public int faceSpanWidth(JkeFace face) {
        return switch (face) {
            case NORTH, SOUTH -> width();
            case EAST, WEST -> depth();
            default -> width();
        };
    }

    public String dimensionsLabel() {
        return width() + "x" + depth() + "x" + height();
    }
}
