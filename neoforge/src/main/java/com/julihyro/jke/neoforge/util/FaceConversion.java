package com.julihyro.jke.neoforge.util;

import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.multiblock.BlockCoord;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Thin conversion utility between Minecraft Direction/BlockPos and JKE core JkeFace/BlockCoord.
 */
public final class FaceConversion {
    private FaceConversion() {}

    public static JkeFace toJkeFace(Direction dir) {
        return switch (dir) {
            case DOWN -> JkeFace.DOWN;
            case UP -> JkeFace.UP;
            case NORTH -> JkeFace.NORTH;
            case SOUTH -> JkeFace.SOUTH;
            case WEST -> JkeFace.WEST;
            case EAST -> JkeFace.EAST;
        };
    }

    public static Direction toDirection(JkeFace face) {
        return switch (face) {
            case DOWN -> Direction.DOWN;
            case UP -> Direction.UP;
            case NORTH -> Direction.NORTH;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
            case EAST -> Direction.EAST;
        };
    }

    public static BlockCoord toCoord(BlockPos pos) {
        return new BlockCoord(pos.getX(), pos.getY(), pos.getZ());
    }

    public static BlockPos toBlockPos(BlockCoord coord) {
        return new BlockPos(coord.x(), coord.y(), coord.z());
    }
}
