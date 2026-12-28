package io.github.rowena151.endoverhaul.anim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ChainPostMotionTest {
    private static final float FRAME = 1F / 60F;

    private static ChainPostMotion after(float seconds, float near, float strain, boolean shot, boolean hauling) {
        ChainPostMotion m = new ChainPostMotion(1.3F);
        for (float t = 0; t < seconds; t += FRAME) m.advance(FRAME, 1F, near, strain, shot, hauling, 0.4F);
        return m;
    }

    @Test
    void nothingJumpsAsAPlayerWalksUpHoweverLongThePostHasStood() {
        ChainPostMotion m = new ChainPostMotion(2F);
        for (int i = 0; i < 60 * 60 * 30; i++) m.advance(FRAME, 1F, 0F, 0F, false, false, 0F); // half an hour
        float[] a = m.lower.clone(), b = m.upper.clone();
        float heart = m.heart;
        for (int f = 0; f < 60 * 5; f++) {
            m.advance(FRAME, 1F, Math.min(1F, f / 180F), 0F, false, false, 1F);
            for (int i = 0; i < ChainPostMotion.JAWS; i++) {
                assertTrue(Math.abs(m.lower[i] - a[i]) < 0.05F && Math.abs(m.upper[i] - b[i]) < 0.1F, "jaw " + i + " jumped at frame " + f);
                a[i] = m.lower[i];
                b[i] = m.upper[i];
            }
            assertTrue(Math.abs(m.heart - heart) < 0.3F, "the crystal jumped at frame " + f);
            heart = m.heart;
        }
    }

    @Test
    void theJawsAreShutAtRestPartForAPlayerAndFlyOpenForAFlier() {
        ChainPostMotion rest = after(4, 0, 0, false, false), near = after(4, 1, 0, false, false), flier = after(4, 0, 1, false, false);
        for (int i = 0; i < ChainPostMotion.JAWS; i++) {
            assertTrue(rest.lower[i] < 0.35F && rest.upper[i] < -0.7F, "shut");
            assertTrue(near.lower[i] > rest.lower[i] + 0.15F && near.upper[i] > rest.upper[i] + 0.2F, "parted");
            assertTrue(flier.lower[i] > near.lower[i] + 0.3F && flier.upper[i] > near.upper[i] + 0.3F, "wide open");
        }
        assertEquals(ChainPostMotion.HEART_UP, flier.heart, 1F);
        assertTrue(flier.gold > 0.9F && rest.gold == 0F, "gold only for a flier");
    }

    @Test
    void itClenchesOnAChainThatHoldsSomebody() {
        ChainPostMotion m = after(3, 0, 1, false, false);
        for (int f = 0; f < 60; f++) m.advance(FRAME, 1F, 0F, 1F, true, true, 0.4F);
        for (int i = 0; i < ChainPostMotion.JAWS; i++) assertTrue(m.lower[i] < 0.45F && m.upper[i] < -0.4F, "shut on the chain");
        assertEquals(ChainPostMotion.HEART_REST, m.heart, 1.5F);
    }

    @Test
    void itTurnsTheShortWayRoundToWhoeverItMinds() {
        ChainPostMotion m = new ChainPostMotion(6.2F);
        float turned = 0, last = m.yaw;
        for (int f = 0; f < 180; f++) {
            m.advance(FRAME, 1F, 1F, 0F, false, false, 0.3F);
            float d = m.yaw - last;
            turned += Math.abs(d - Math.round(d / 6.2831855F) * 6.2831855F);
            last = m.yaw;
        }
        assertEquals(0.3F, m.yaw, 0.02F);
        assertTrue(turned < 0.6F, "not all the way round: " + turned);
    }

    @Test
    void nothingThatTurnsSnapsWhenTheFlierComesOrIsGone() {
        ChainPostMotion m = new ChainPostMotion(3F);
        float yaw = m.yaw, spin = m.spin, glass = m.glass;
        for (int f = 0; f < 60 * 60; f++) {
            boolean flier = f / 300 % 2 == 1; // five seconds each, long enough for every angle to come round
            m.advance(FRAME, 1F, 0F, flier ? 1F : 0F, false, false, flier ? 3.4F : Float.NaN);
            assertTrue(apart(m.spin, spin) < 0.12F && apart(m.glass, glass) < 0.12F, "the crystal snapped at frame " + f);
            assertTrue(apart(m.yaw, yaw) < (flier ? 0.05F : 0.001F), "the crown swung at frame " + f);
            yaw = m.yaw;
            spin = m.spin;
            glass = m.glass;
        }
    }

    private static float apart(float a, float b) {
        float d = a - b;
        return Math.abs(d - Math.round(d / 6.2831855F) * 6.2831855F);
    }

    @Test
    void itStaysSoundAtAnyFrameRateAndOverALongGap() {
        for (float dt : new float[] {1F / 240F, 1F / 20F, 0.25F, 50F}) {
            ChainPostMotion m = new ChainPostMotion(0F);
            for (int i = 0; i < 200; i++) m.advance(dt, 1F, i % 40 < 20 ? 1F : 0F, i % 70 < 30 ? 1F : 0F, i % 70 > 20 && i % 70 < 30, false, i);
            for (int i = 0; i < ChainPostMotion.JAWS; i++) assertTrue(Math.abs(m.lower[i]) < 1.8F && Math.abs(m.upper[i]) < 1.8F, "dt " + dt);
            assertTrue(m.heart > 8F && m.heart < 32F, "dt " + dt + ": " + m.heart);
        }
        ChainPostMotion m = new ChainPostMotion(0F);
        m.advance(-1F, 1F, 1F, 1F, true, true, 1F); // the client's clock set back
        m.advance(Float.NaN, 1F, 1F, 1F, true, true, 1F);
        assertEquals(ChainPostMotion.HEART_REST, m.heart, 0F);
    }
}
