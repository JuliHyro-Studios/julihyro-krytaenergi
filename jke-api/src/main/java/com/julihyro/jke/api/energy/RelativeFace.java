package com.julihyro.jke.api.energy;

/**
 * Player-facing relative face of a horizontal block (Front, Back, Left, Right, Top, Bottom).
 * Converts deterministically to/from world {@link JkeFace} based on the block's horizontal facing,
 * guaranteeing that Side Config UI tiles, world 4-corner port overlays, and block capabilities
 * always stay 100% synchronized.
 */
public enum RelativeFace {
    FRONT("Front", "F"),
    BACK("Back", "B"),
    LEFT("Left", "L"),
    RIGHT("Right", "R"),
    TOP("Top", "T"),
    BOTTOM("Bottom", "D");

    private final String displayName;
    private final String shortLabel;

    RelativeFace(String displayName, String shortLabel) {
        this.displayName = displayName;
        this.shortLabel = shortLabel;
    }

    public String getDisplayName() { return displayName; }
    public String getShortLabel() { return shortLabel; }

    /**
     * Converts this relative face into a world {@link JkeFace} for a block whose front faces {@code blockFacing}.
     * Note: LEFT and RIGHT are from the perspective of a player standing in front of the machine looking at its front face.
     */
    public JkeFace toWorldFace(JkeFace blockFacing) {
        if (this == TOP) return JkeFace.UP;
        if (this == BOTTOM) return JkeFace.DOWN;

        JkeFace front = (blockFacing != null && blockFacing.isHorizontal()) ? blockFacing : JkeFace.NORTH;
        return switch (this) {
            case FRONT -> front;
            case BACK -> front.opposite();
            // Facing the block's front: viewer's LEFT is clockwise from the block's outward front normal
            case LEFT -> rotateClockwise(front);
            case RIGHT -> rotateCounterClockwise(front);
            default -> front;
        };
    }

    /**
     * Converts a world {@link JkeFace} back into a {@link RelativeFace} for a block facing {@code blockFacing}.
     */
    public static RelativeFace fromWorldFace(JkeFace worldFace, JkeFace blockFacing) {
        if (worldFace == JkeFace.UP) return TOP;
        if (worldFace == JkeFace.DOWN) return BOTTOM;

        for (RelativeFace rel : values()) {
            if (rel != TOP && rel != BOTTOM && rel.toWorldFace(blockFacing) == worldFace) {
                return rel;
            }
        }
        return FRONT;
    }

    private static JkeFace rotateClockwise(JkeFace horizontal) {
        return switch (horizontal) {
            case NORTH -> JkeFace.EAST;
            case EAST -> JkeFace.SOUTH;
            case SOUTH -> JkeFace.WEST;
            case WEST -> JkeFace.NORTH;
            default -> JkeFace.EAST;
        };
    }

    private static JkeFace rotateCounterClockwise(JkeFace horizontal) {
        return switch (horizontal) {
            case NORTH -> JkeFace.WEST;
            case WEST -> JkeFace.SOUTH;
            case SOUTH -> JkeFace.EAST;
            case EAST -> JkeFace.NORTH;
            default -> JkeFace.WEST;
        };
    }
}
