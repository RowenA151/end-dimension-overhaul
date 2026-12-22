package io.github.rowena151.endoverhaul.anim;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PoseFadeTest {
    private static float[] pose(float turn, float shift, float scale) {
        return new float[] {turn, 0, 0, 0, shift, 0, scale, 1, 1};
    }

    /** Runs a clip at {@code from} that drops to {@code to} at 1 s; returns each frame's first turn. */
    @Test
    void aDroppedClipDiesAwayInsteadOfJumping() {
        PoseFade f = new PoseFade();
        float before = 0.8F;
        for (int i = 0; i <= 60; i++) f.frame(pose(before, 4, 1.5F), i / 60F, false, 0.25F);
        assertFalse(f.fading());
        for (int i = 61; i < 90; i++) {
            float[] p = pose(0, 0, 1);
            f.frame(p, i / 60F, i == 61, 0.25F);
            assertTrue(p[0] <= before + 1e-5 && before - p[0] < 0.09, "it jumped by " + (before - p[0]) + " at frame " + i);
            before = p[0];
            if (i > 77) assertArrayEquals(pose(0, 0, 1), p, 1e-6F);
        }
        assertFalse(f.fading());
    }

    @Test
    void aWholeTurnRoundIsNoDifference() {
        PoseFade f = new PoseFade();
        f.frame(pose((float) (-Math.PI * 2), 0, 1), 0, false, 0.25F);
        float[] p = pose(0, 0, 1);
        f.frame(p, 0.016F, true, 0.25F);
        assertEquals(0, p[0], 1e-5);
    }

    @Test
    void aFarShiftAndAGapAreNotDraggedBack() {
        PoseFade f = new PoseFade();
        f.frame(pose(1, 40, 1), 0, false, 0.25F);
        float[] p = pose(0, 0, 1);
        f.frame(p, 0.016F, true, 0.25F);
        assertArrayEquals(pose(0, 0, 1), p);
        f.frame(pose(1, 0, 1), 0.03F, false, 0.25F);
        p = pose(0, 0, 1);
        f.frame(p, 3, true, 0.25F); // out of sight meanwhile
        assertArrayEquals(pose(0, 0, 1), p);
    }

    /** Drawn twice at the same moment (a shader's shadow pass) it shows the same. */
    @Test
    void theSameMomentTwiceIsTheSame() {
        PoseFade f = new PoseFade();
        f.frame(pose(1, 0, 1), 0, false, 0.25F);
        f.frame(pose(0, 0, 1), 0.02F, true, 0.25F);
        float[] a = pose(0, 0, 1), b = pose(0, 0, 1);
        f.frame(a, 0.1F, false, 0.25F);
        f.frame(b, 0.1F, false, 0.25F);
        assertArrayEquals(a, b);
    }
}
