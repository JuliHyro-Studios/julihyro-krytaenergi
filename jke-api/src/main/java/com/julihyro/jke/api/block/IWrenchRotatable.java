package com.julihyro.jke.api.block;

import com.julihyro.jke.api.energy.JkeFace;

/**
 * Opt-in contract for blocks (JKE or addon) that may be rotated using the JKE Wrench
 * in its built-in {@code Rotate} mode.
 *
 * <p>Blocks that do not implement this interface are safely ignored by wrench rotation.</p>
 */
public interface IWrenchRotatable {
    /**
     * Returns {@code true} if the block at the target position is currently allowed to rotate.
     * Formed multiblock nodes should return {@code false} to avoid breaking the structure.
     */
    default boolean canWrenchRotate() {
        return true;
    }

    /**
     * Optional user-facing denial reason when {@link #canWrenchRotate()} returns {@code false}.
     */
    default String getRotateDeniedReason() {
        return "Cannot rotate this block right now.";
    }

    /**
     * Computes the next horizontal facing after rotating clockwise.
     */
    static JkeFace rotateClockwise(JkeFace current) {
        if (current == null) {
            return JkeFace.NORTH;
        }
        return switch (current) {
            case NORTH -> JkeFace.EAST;
            case EAST -> JkeFace.SOUTH;
            case SOUTH -> JkeFace.WEST;
            case WEST -> JkeFace.NORTH;
            default -> JkeFace.NORTH;
        };
    }
}
