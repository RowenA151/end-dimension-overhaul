package io.github.rowena151.endoverhaul.anim;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ClipHoldTest {
    private static final String WALK = "animation.x.walk", RUN = "animation.x.run", BITE = "animation.x.bite", FREEZE = "animation.x.freeze";
    private final ClipHold hold = new ClipHold();
    private String now = null;
    private int changes;

    private void ask(String clip, int tick) {
        if (!hold.change(now, clip, tick) || clip.equals(now)) return;
        now = clip;
        changes++;
    }

    @Test
    void aSpeedThatFlickersDoesNotChangeTheGait() {
        for (int t = 0; t < 200; t++) ask(t % 3 == 2 ? RUN : WALK, t);
        assertEquals(WALK, now);
        assertEquals(1, changes);
    }

    @Test
    void aSteadyChangeComesInAMoment() {
        ask(WALK, 0);
        for (int t = 1; t <= 1 + ClipHold.NEW; t++) ask(RUN, t);
        assertEquals(RUN, now);
    }

    @Test
    void goingStraightBackTakesLonger() {
        ask(WALK, 0);
        for (int t = 1; t <= 3; t++) ask(RUN, t);
        for (int t = 4; t < 4 + ClipHold.BACK; t++) ask(WALK, t);
        assertEquals(RUN, now);
        ask(WALK, 4 + ClipHold.BACK);
        assertEquals(WALK, now);
    }

    @Test
    void actionsAndAFreezeBeginAtOnce() {
        ask(WALK, 0);
        ask(BITE, 1);
        assertEquals(BITE, now);
        ask(WALK, 2);
        assertEquals(WALK, now);
        ask(FREEZE, 3);
        assertEquals(FREEZE, now);
    }

    @Test
    void movesOnAtOnceFromAFreezeAFallAndAPaddle() {
        for (String c : new String[] {FREEZE, "animation.x.fall", "animation.x.paddle"}) {
            now = null;
            ask(WALK, 100);
            for (int t = 101; t < 110; t++) ask(c, t);
            assertEquals(c, now);
            ask(WALK, 110);
            assertEquals(WALK, now);
        }
    }

    @Test
    void settingOffAgainDoesNotGlide() {
        String idle = "animation.x.idle";
        ask(WALK, 0);
        for (int t = 1; t <= 10; t++) ask(idle, t);
        assertEquals(idle, now);
        for (int t = 11; t <= 11 + ClipHold.NEW; t++) ask(WALK, t);
        assertEquals(WALK, now);
    }
}
