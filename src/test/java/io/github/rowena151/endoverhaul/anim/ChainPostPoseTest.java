package io.github.rowena151.endoverhaul.anim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChainPostPoseTest {
    private static float[][][] pose(float t, float sway, float stir, float strain, float tx, float ty, float tz) {
        float[][][] out = new float[ChainPostPose.CHAINS][ChainPostPose.SEGMENTS + 1][3];
        ChainPostPose.pose(t, 1.3F, sway, stir, strain, tx, ty, tz, out);
        return out;
    }

    @Test
    void segmentsKeepTheirLengthAndChainsStartAtTheBosses() {
        float[][][] p = pose(7.3F, 1F, 0.5F, 0.3F, 6F, 4F, -3F);
        for (float[][] chain : p) {
            assertEquals(ChainPostPose.BASE_Y, chain[0][1], 1e-6);
            assertEquals(ChainPostPose.BASE_OFFSET, Math.abs(chain[0][0] - 0.5F), 1e-6);
            for (int i = 0; i < ChainPostPose.SEGMENTS; i++) {
                float dx = chain[i + 1][0] - chain[i][0], dy = chain[i + 1][1] - chain[i][1], dz = chain[i + 1][2] - chain[i][2];
                assertEquals(ChainPostPose.SEGMENT, Math.sqrt(dx * dx + dy * dy + dz * dz), 1e-5);
            }
        }
    }

    @Test
    void atRestTheChainsRiseAndLeanOutLikeAClaw() {
        float[][][] p = pose(0F, 0F, 0F, 0F, 0F, 0F, 0F);
        for (float[][] chain : p) {
            float[] base = chain[0], tip = chain[ChainPostPose.SEGMENTS];
            assertTrue(tip[1] > base[1] + 1.0F, "tip well above the base");
            // outward: same side of the centre as the base, and further out
            assertTrue(Math.abs(tip[0] - 0.5F) > Math.abs(base[0] - 0.5F) && Math.signum(tip[0] - 0.5F) == Math.signum(base[0] - 0.5F));
            assertTrue(Math.abs(tip[2] - 0.5F) > Math.abs(base[2] - 0.5F) && Math.signum(tip[2] - 0.5F) == Math.signum(base[2] - 0.5F));
        }
    }

    @Test
    void swayMovesTheTipsButStaysSmall() {
        float[][][] a = pose(0F, 1F, 0F, 0F, 0F, 0F, 0F), b = pose(1.4F, 1F, 0F, 0F, 0F, 0F, 0F);
        float moved = 0;
        for (int c = 0; c < ChainPostPose.CHAINS; c++) {
            float[] ta = a[c][ChainPostPose.SEGMENTS], tb = b[c][ChainPostPose.SEGMENTS];
            float d = (float) Math.sqrt(Math.pow(ta[0] - tb[0], 2) + Math.pow(ta[1] - tb[1], 2) + Math.pow(ta[2] - tb[2], 2));
            assertTrue(d < 0.35F, "a lazy sway, not a flail: " + d);
            moved += d;
        }
        assertTrue(moved > 0.02F, "the chains do move");
    }

    @Test
    void strainingChainsReachForTheFlier() {
        float tx = 30F, ty = 12F, tz = 0.5F; // a flier off to +x, above
        float[][][] rest = pose(2F, 1F, 0F, 0F, tx, ty, tz), strained = pose(2F, 1F, 1F, 1F, tx, ty, tz);
        for (int c = 0; c < ChainPostPose.CHAINS; c++) {
            float[] r = rest[c][ChainPostPose.SEGMENTS], s = strained[c][ChainPostPose.SEGMENTS];
            assertTrue(s[0] > r[0], "every tip moves toward the flier (chain " + c + ")");
        }
    }

    @Test
    void glowAndHeartStayInRange() {
        for (float t = 0; t < 20; t += 0.37F) {
            for (int c = 0; c < ChainPostPose.CHAINS; c++)
                for (float j = 0; j <= ChainPostPose.SEGMENTS; j += 0.5F) {
                    float g = ChainPostPose.glow(t, 2F, c, j, 0.4F, 0F);
                    assertTrue(g >= 0F && g <= 1F);
                }
            float h = ChainPostPose.heart(t, 2F, 0F, 0F);
            assertTrue(h >= 0.55F - 1e-6 && h <= 1F + 1e-6);
        }
        assertEquals(1F, ChainPostPose.glow(3F, 0F, 0, 2F, 0F, 1F), 1e-6, "straining lights every link");
    }

    @Test
    void aFlierStraightBelowNeverCollapsesASegment() {
        for (float ty = -40F; ty <= 0F; ty += 0.5F) {
            float[][][] p = pose(3.1F, 1F, 1F, 1F, 0.5F, ty, 0.5F);
            for (float[][] chain : p)
                for (int i = 0; i < ChainPostPose.SEGMENTS; i++) {
                    float dx = chain[i + 1][0] - chain[i][0], dy = chain[i + 1][1] - chain[i][1], dz = chain[i + 1][2] - chain[i][2];
                    assertEquals(ChainPostPose.SEGMENT, Math.sqrt(dx * dx + dy * dy + dz * dz), 1e-4);
                }
        }
    }
}
