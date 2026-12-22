package io.github.rowena151.endoverhaul.mount;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MountMathTest {
    @Test
    void wrapsIntoAHalfTurnEitherWay() {
        assertEquals(-170.0F, MountMath.wrap(190.0F), 1.0E-4);
        assertEquals(170.0F, MountMath.wrap(-190.0F), 1.0E-4);
        assertEquals(0.0F, MountMath.wrap(720.0F), 1.0E-4);
    }

    @Test
    void aLongTurnRunsAtTheTurnRateAndTheShortWayRound() {
        assertEquals(12.0F, MountMath.turn(0.0F, 90.0F, 12.0F, 0.35F), 1.0E-4);
        // 350 -> 10 is 20 degrees clockwise, not 340 back.
        assertEquals(357.0F, MountMath.turn(350.0F, 10.0F, 12.0F, 0.35F), 1.0E-4);
    }

    @Test
    void theEndOfATurnEasesOutAndArrives() {
        float yaw = 0.0F, last = Float.MAX_VALUE;
        for (int t = 0; t < 60; t++) {
            float before = yaw;
            yaw = MountMath.turn(yaw, 40.0F, 12.0F, 0.35F);
            float step = yaw - before;
            if (t > 2 && step > 0.01F) assertTrue(step <= last + 1.0E-4, "the turn sped up again at tick " + t); // the last hundredth snaps on
            last = step;
        }
        assertEquals(40.0F, yaw, 1.0E-3);
    }

    @Test
    void easesPart() {
        assertEquals(5.0F, MountMath.ease(0.0F, 10.0F, 0.5F), 1.0E-4);
    }

    @Test
    void shareRunsFromNothingToAll() {
        assertEquals(0.0, MountMath.share(0.2, 0.5, 1.5));
        assertEquals(0.5, MountMath.share(1.0, 0.5, 1.5), 1.0E-9);
        assertEquals(1.0, MountMath.share(3.0, 0.5, 1.5));
        assertEquals(1.0, MountMath.share(1.0, 1.0, 1.0));
    }
}
