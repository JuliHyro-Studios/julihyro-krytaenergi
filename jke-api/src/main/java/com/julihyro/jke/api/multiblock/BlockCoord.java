package com.julihyro.jke.api.multiblock;

import com.julihyro.jke.api.energy.JkeFace;

/**
 * Immutable 3D integer coordinate independent of Minecraft BlockPos.
 */
public record BlockCoord(int x, int y, int z) implements Comparable<BlockCoord> {
    public BlockCoord offset(JkeFace face) {
        return new BlockCoord(x + face.dx(), y + face.dy(), z + face.dz());
    }

    public BlockCoord offset(int dx, int dy, int dz) {
        return new BlockCoord(x + dx, y + dy, z + dz);
    }

    @Override
    public int compareTo(BlockCoord o) {
        int cy = Integer.compare(this.y, o.y);
        if (cy != 0) return cy;
        int cx = Integer.compare(this.x, o.x);
        if (cx != 0) return cx;
        return Integer.compare(this.z, o.z);
    }
}
