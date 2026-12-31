package com.julihyro.jke.neoforge.block;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Shared bounding boxes, dynamic {@link VoxelShape} assembly, and exact per-part raycasting
 * for JKE cables so clicking arm A never accidentally configures arm B.
 */
public final class CableShapes {
    public static final double CORE_MIN = 5.0 / 16.0;
    public static final double CORE_MAX = 11.0 / 16.0;

    public static final AABB CORE_BOX = new AABB(CORE_MIN, CORE_MIN, CORE_MIN, CORE_MAX, CORE_MAX, CORE_MAX);
    public static final VoxelShape CORE_SHAPE = Shapes.create(CORE_BOX);

    private static final Map<Direction, AABB> ARM_BOXES = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> ARM_SHAPES = new EnumMap<>(Direction.class);

    static {
        ARM_BOXES.put(Direction.NORTH, new AABB(CORE_MIN, CORE_MIN, 0.0, CORE_MAX, CORE_MAX, CORE_MIN));
        ARM_BOXES.put(Direction.SOUTH, new AABB(CORE_MIN, CORE_MIN, CORE_MAX, CORE_MAX, CORE_MAX, 1.0));
        ARM_BOXES.put(Direction.WEST, new AABB(0.0, CORE_MIN, CORE_MIN, CORE_MIN, CORE_MAX, CORE_MAX));
        ARM_BOXES.put(Direction.EAST, new AABB(CORE_MAX, CORE_MIN, CORE_MIN, 1.0, CORE_MAX, CORE_MAX));
        ARM_BOXES.put(Direction.DOWN, new AABB(CORE_MIN, 0.0, CORE_MIN, CORE_MAX, CORE_MIN, CORE_MAX));
        ARM_BOXES.put(Direction.UP, new AABB(CORE_MIN, CORE_MAX, CORE_MIN, CORE_MAX, 1.0, CORE_MAX));
        for (Direction d : Direction.values()) {
            ARM_SHAPES.put(d, Shapes.create(ARM_BOXES.get(d)));
        }
    }

    private CableShapes() {}

    public static AABB getArmBox(Direction dir) {
        return ARM_BOXES.get(dir);
    }

    public static VoxelShape buildShape(boolean[] visibleArms) {
        VoxelShape shape = CORE_SHAPE;
        for (Direction d : Direction.values()) {
            if (visibleArms[d.ordinal()]) {
                shape = Shapes.or(shape, ARM_SHAPES.get(d));
            }
        }
        return shape;
    }

    /**
     * Result of a per-part cable raycast.
     * {@code part == null} means the player hit the center core; {@code face} is the side facing them.
     */
    public record HitPart(@Nullable Direction arm, Direction face, AABB localBox) {}

    /**
     * Performs an exact per-part raycast against the center core and each visible arm box
     * using local block coordinates.
     */
    public static HitPart raycastPart(Vec3 localStart, Vec3 localEnd, boolean[] visibleArms, Direction fallbackFace) {
        double bestDistSq = Double.MAX_VALUE;
        @Nullable Direction bestArm = null;
        AABB bestBox = CORE_BOX;

        Optional<Vec3> coreHit = CORE_BOX.clip(localStart, localEnd);
        if (coreHit.isPresent()) {
            bestDistSq = coreHit.get().distanceToSqr(localStart);
            bestArm = null;
            bestBox = CORE_BOX;
        }

        for (Direction d : Direction.values()) {
            if (!visibleArms[d.ordinal()]) {
                continue;
            }
            AABB box = ARM_BOXES.get(d);
            Optional<Vec3> hit = box.clip(localStart, localEnd);
            if (hit.isPresent()) {
                double distSq = hit.get().distanceToSqr(localStart);
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    bestArm = d;
                    bestBox = box;
                }
            }
        }

        Direction targetFace = (bestArm != null) ? bestArm : fallbackFace;
        return new HitPart(bestArm, targetFace, bestBox);
    }
}
