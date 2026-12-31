package com.julihyro.jke.common.ui;

import com.julihyro.jke.api.energy.JkeFace;
import com.julihyro.jke.api.energy.RelativeFace;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RelativeFaceTest {
    @Test
    void roundTripsAllFourHorizontalFacings() {
        for (JkeFace facing : JkeFace.HORIZONTALS) {
            for (RelativeFace rel : RelativeFace.values()) {
                JkeFace world = rel.toWorldFace(facing);
                assertEquals(rel, RelativeFace.fromWorldFace(world, facing),
                        "Mismatch for facing=" + facing + " rel=" + rel + " world=" + world);
            }
        }
    }

    @Test
    void mapsLeftAndRightFromPlayerPerspective() {
        // Player standing in front of a NORTH-facing machine looks SOUTH toward it:
        // Front = NORTH, Back = SOUTH, Viewer's LEFT = EAST, Viewer's RIGHT = WEST
        assertEquals(JkeFace.NORTH, RelativeFace.FRONT.toWorldFace(JkeFace.NORTH));
        assertEquals(JkeFace.SOUTH, RelativeFace.BACK.toWorldFace(JkeFace.NORTH));
        assertEquals(JkeFace.EAST, RelativeFace.LEFT.toWorldFace(JkeFace.NORTH));
        assertEquals(JkeFace.WEST, RelativeFace.RIGHT.toWorldFace(JkeFace.NORTH));
        assertEquals(JkeFace.UP, RelativeFace.TOP.toWorldFace(JkeFace.NORTH));
        assertEquals(JkeFace.DOWN, RelativeFace.BOTTOM.toWorldFace(JkeFace.NORTH));
    }
}
