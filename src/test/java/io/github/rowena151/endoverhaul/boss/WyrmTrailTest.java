package io.github.rowena151.endoverhaul.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WyrmTrailTest {
    private static WyrmTrail.Spot at(WyrmTrail t, double behind, double ago) {
        return t.at(behind, ago, new WyrmTrail.Spot());
    }

    @Test
    void liesStraightBehindItsHead() {
        WyrmTrail t = new WyrmTrail(WyrmRules.LENGTH);
        t.lay(10, 50, 10, 1, 0);
        WyrmTrail.Spot s = at(t, 30, 0);
        assertEquals(-20, s.x, 1e-6);
        assertEquals(50, s.y, 1e-6);
        assertEquals(1, s.fx, 1e-6);
        assertEquals(1, s.uy, 1e-6);
        assertEquals(1, s.rz(), 1e-6, "going east its right is south");
    }

    @Test
    void theBodyGoesWhereTheHeadWent() {
        WyrmTrail t = new WyrmTrail(WyrmRules.LENGTH);
        t.lay(20, 0, 0, 0, 1);
        double speed = 0.8, r = 20;
        for (int i = 1; i <= 2000; i++) {
            double a = i * speed / r;
            t.push(r * Math.cos(a), 0, r * Math.sin(a));
        }
        for (double b = 0; b <= WyrmRules.LENGTH; b += 1.7) {
            WyrmTrail.Spot s = at(t, b, 0.4);
            assertEquals(r, Math.hypot(s.x, s.z), 0.03, "off its way " + b + " behind");
            assertEquals(0, s.fx * s.x + s.fz * s.z, 0.35, "not along it");
            double a = Math.atan2(s.z, s.x), want = 2000 * speed / r - 0.4 * speed / r - b / r;
            assertEquals(0, Math.sin((a - want) / 2), 0.002, "not " + b + " behind");
        }
    }

    @Test
    void framesFlowIntoTicks() {
        WyrmTrail t = new WyrmTrail(WyrmRules.LENGTH);
        t.lay(0, 0, 0, 0, 1);
        for (int i = 1; i < 300; i++) t.push(Math.sin(i * 0.05) * 9, Math.cos(i * 0.03) * 5, i * 0.6);
        WyrmTrail.Spot before = at(t, 25, 0);
        t.push(Math.sin(300 * 0.05) * 9, Math.cos(300 * 0.03) * 5, 300 * 0.6);
        WyrmTrail.Spot same = at(t, 25, 1);
        assertEquals(before.x, same.x, 1e-6);
        assertEquals(before.z, same.z, 1e-6);
    }

    @Test
    void aLoopTheLoopEndsTheRightWayUp() {
        WyrmTrail t = new WyrmTrail(WyrmRules.LENGTH);
        t.lay(0, 0, 0, 1, 0);
        double r = 12, x = 0;
        boolean over = false;
        for (int i = 1; i <= 75; i++) {
            double a = i / 75.0 * Math.PI * 2;
            t.push(r * Math.sin(a), r - r * Math.cos(a), 0);
            WyrmTrail.Spot s = at(t, 0, 0);
            assertEquals(1, Math.sqrt(s.ux * s.ux + s.uy * s.uy + s.uz * s.uz), 1e-6);
            assertEquals(0, s.ux * s.fx + s.uy * s.fy + s.uz * s.fz, 1e-6);
            over |= s.uy < 0;
        }
        assertTrue(over, "it goes over on its back");
        for (int i = 1; i < 60; i++) t.push(x += 1, 0, 0);
        assertTrue(at(t, 0, 0).uy > 0.99);
    }

    @Test
    void standingStillKeepsItsShape() {
        WyrmTrail t = new WyrmTrail(WyrmRules.LENGTH);
        t.lay(0, 0, 0, 0, 1);
        for (int i = 1; i < 100; i++) t.push(0, 0, i);
        for (int i = 0; i < 500; i++) t.push(0, 0, 99);
        assertEquals(1, at(t, 0, 0.5).fz, 1e-6);
        assertEquals(99 - 40, at(t, 40, 0.5).z, 1e-6);
    }

    @Test
    void aNewcomerSeesTheSameBody() {
        WyrmTrail t = new WyrmTrail(WyrmRules.LENGTH), u = new WyrmTrail(WyrmRules.LENGTH);
        t.lay(0, 100, 0, 0, 1);
        for (int i = 1; i < 400; i++) t.push(1000 + Math.sin(i * 0.04) * 15, 100, i * 0.7);
        u.load(t.save(1000, 100, 0, 3), 1000, 100, 0);
        for (double b = 0; b < WyrmRules.LENGTH - 2; b += 5) assertEquals(at(t, b, 0).x, at(u, b, 0).x, 0.1);
    }

    @Test
    void measures() {
        assertTrue(WyrmRules.width(WyrmRules.middle(9)) > 4 && WyrmRules.width(WyrmRules.LENGTH) < 1.1);
        for (int s : WyrmRules.STARS) for (int i : WyrmRules.ISLETS) assertTrue(Math.abs(s - i) > 2, "a star stands in a piece of ground");
        assertEquals(0, WyrmRules.roll(5, 0));
        assertEquals(180, WyrmRules.roll(0, WyrmRules.ROLL / 2), 1e-6);
        assertEquals(0, WyrmRules.roll(WyrmRules.LINKS - 1, WyrmRules.rollEnds()));
        assertTrue(WyrmRules.roll(20, 25) < WyrmRules.roll(2, 25));
        assertEquals(1, WyrmRules.share(false, true, false, 0, 1.5, 0.5, 0.25, 0.6));
        assertEquals(0.75, WyrmRules.share(true, true, false, 2, 1.5, 0.5, 0.25, 0.6));
        assertEquals(0.25, WyrmRules.share(false, false, false, 1, 1.5, 0.5, 0.25, 0.6));
    }
}
