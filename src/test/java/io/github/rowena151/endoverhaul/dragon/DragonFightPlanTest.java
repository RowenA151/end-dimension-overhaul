package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.*;

import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Attack;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Phase;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class DragonFightPlanTest {
    @Test
    void aGliderCannotOutrunItsChain() {
        assertEquals(1.4, DragonFightPlan.chainSpeed(1.4, 0.2, 0.5, 4), 1e-9);
        assertEquals(2.2, DragonFightPlan.chainSpeed(1.4, 1.7, 0.5, 4), 1e-9);
        assertEquals(4, DragonFightPlan.chainSpeed(1.4, 90, 0.5, 4), 1e-9, "never faster than its top");
    }

    @Test
    void phasesFollowCrystalsThenHealthWithNoFloor() {
        assertEquals(Phase.TOWER_WATCH, DragonFightPlan.phase(3, 0.9, 0.35));
        assertEquals(Phase.HUNT, DragonFightPlan.phase(0, 0.9, 0.35));
        assertEquals(Phase.HUNT, DragonFightPlan.phase(0, 0.36, 0.35));
        assertEquals(Phase.UNBOUND, DragonFightPlan.phase(0, 0.35, 0.35));
        // no health floor: burst damage past the towers goes straight to phase 3
        assertEquals(Phase.UNBOUND, DragonFightPlan.phase(5, 0.2, 0.35));
    }

    @Test
    void fourteenAttacksFiveOrFourAPhase() {
        assertEquals(14, Attack.values().length);
        for (Phase p : Phase.values()) {
            long n = java.util.Arrays.stream(Attack.values()).filter(a -> a.phase == p).count();
            assertTrue(n >= 4 && n <= 5, p + " has " + n);
        }
    }

    @Test
    void poolsPickOnlyTheirPhaseAndCarryTheVanillaAttacks() {
        List<Attack> p1 = DragonFightPlan.pool(Phase.TOWER_WATCH, false, false);
        assertEquals(EnumSet.of(Attack.BREATH_STRAFE, Attack.STORM_CALL, Attack.TOWER_SWEEP), EnumSet.copyOf(p1));
        List<Attack> p3 = DragonFightPlan.pool(Phase.UNBOUND, false, false);
        assertTrue(p3.containsAll(List.of(Attack.STARFALL_DIVE, Attack.ABYSS_BARRAGE, Attack.SPIRAL_BREATH, Attack.LAST_BREATH, Attack.BREATH_STRAFE, Attack.LANE_CHARGE)));
        assertFalse(p3.contains(Attack.ANCHOR_THRASH), "the punish is never picked");
        assertFalse(p3.contains(Attack.TALON_RAKE));
    }

    @Test
    void wildDragonsUseTheirSubset() {
        assertEquals(EnumSet.of(Attack.BREATH_STRAFE, Attack.LANE_CHARGE, Attack.TALON_RAKE, Attack.GROUNDING_CHAIN),
                EnumSet.copyOf(DragonFightPlan.pool(Phase.HUNT, true, false)));
        assertEquals(EnumSet.of(Attack.BREATH_STRAFE, Attack.LANE_CHARGE, Attack.TALON_RAKE, Attack.GROUNDING_CHAIN, Attack.STARFALL_DIVE, Attack.BREATH_SWEEP),
                EnumSet.copyOf(DragonFightPlan.pool(Phase.HUNT, true, true)));
    }

    @Test
    void pickAvoidsRepeatsAndTargetsRotate() {
        List<Attack> pool = List.of(Attack.STORM_CALL, Attack.TOWER_SWEEP);
        for (double r = 0; r < 1; r += 0.1) assertEquals(Attack.TOWER_SWEEP, DragonFightPlan.pick(pool, a -> true, Attack.STORM_CALL, r));
        assertEquals(Attack.STORM_CALL, DragonFightPlan.pick(pool, a -> a == Attack.STORM_CALL, Attack.STORM_CALL, 0.5), "a repeat beats nothing");
        assertNull(DragonFightPlan.pick(pool, a -> false, null, 0.5));
        for (double r = 0; r < 1; r += 0.05) assertNotEquals(1, DragonFightPlan.target(3, 1, true, r));
        assertEquals(0, DragonFightPlan.target(1, 0, true, 0.7));
        assertEquals(-1, DragonFightPlan.target(0, -1, true, 0.2));
    }

    @Test
    void stringsFlowAndEndOnAnOpening() {
        List<Attack> hunt = DragonFightPlan.pool(Phase.HUNT, false, false), unbound = DragonFightPlan.pool(Phase.UNBOUND, false, false);
        for (double r = 0; r < 1; r += 0.02) {
            Attack first = DragonFightPlan.compose(hunt, a -> true, null, 0, 2, r);
            assertFalse(DragonFightPlan.closes(first), "a string of two opened with " + first);
            assertEquals(Attack.DOWNDRAFT, DragonFightPlan.compose(hunt, a -> true, Attack.TALON_RAKE, 1, 2, r));
            assertEquals(Attack.STARFALL_DIVE, DragonFightPlan.compose(unbound, a -> true, Attack.ABYSS_BARRAGE, 2, 3, r), "the barrage ends in the dive");
            // what would follow is on cooldown: anything else that is ready, never the same attack twice
            Attack other = DragonFightPlan.compose(hunt, a -> a == Attack.LANE_CHARGE || a == Attack.TALON_RAKE, Attack.TALON_RAKE, 1, 2, r);
            assertEquals(Attack.LANE_CHARGE, other);
        }
        assertNull(DragonFightPlan.compose(hunt, a -> false, null, 0, 2, 0.3));
        assertTrue(DragonFightPlan.stringOver(Attack.DOWNDRAFT, 0, 3), "an attack that leaves it low must rest");
        assertFalse(DragonFightPlan.stringOver(Attack.TALON_RAKE, 0, 2));
        assertTrue(DragonFightPlan.stringOver(Attack.TALON_RAKE, 1, 2));
    }

    @Test
    void eachPhaseOpensWithItsOwnAttack() {
        assertNull(DragonFightPlan.opener(0, false));
        for (Phase p : List.of(Phase.HUNT, Phase.UNBOUND)) {
            Attack a = DragonFightPlan.opener(DragonFightPlan.rank(p, false, false), false);
            assertEquals(p, a.phase);
            assertTrue(DragonFightPlan.pool(p, false, false).contains(a));
        }
        assertEquals(0, DragonFightPlan.rank(Phase.HUNT, true, false));
        Attack cornered = DragonFightPlan.opener(DragonFightPlan.rank(Phase.HUNT, true, true), true);
        assertTrue(DragonFightPlan.pool(Phase.HUNT, true, true).contains(cornered));
    }

    @Test
    void theShockCatchesOnlyThoseOnTheGroundAsItPasses() {
        assertTrue(DragonFightPlan.onWave(8.0, 7.0, 7.5, 0.0));
        assertFalse(DragonFightPlan.onWave(8.0, 7.0, 7.5, 1.0), "jumped");
        assertFalse(DragonFightPlan.onWave(8.0, 5.0, 6.0, 0.0), "not there yet");
        assertTrue(DragonFightPlan.onWave(8.0, 4.0, 20.0, 0.0), "a fast shock skips nobody");
    }

    @Test
    void telegraphsScaleWithAgeAndKeepTheirFloor() {
        assertEquals(40, DragonFightPlan.telegraph(40, 1.0, true, 20));
        assertEquals(47, DragonFightPlan.telegraph(40, 0.85, true, 20));
        assertEquals(20, DragonFightPlan.telegraph(20, 1.15, true, 20));
        assertEquals(40, DragonFightPlan.telegraph(40, 0.5, false, 20));
        assertEquals(8, DragonFightPlan.count(6, 2, 2));
    }

    @Test
    void shapes() {
        assertTrue(DragonFightPlan.inLane(5, 1.4, 0, 0, 10, 0, 3));
        assertFalse(DragonFightPlan.inLane(5, 1.6, 0, 0, 10, 0, 3));
        // the rake: safe in the 4-wide gap and beside the strips, hit in a strip
        assertFalse(DragonFightPlan.inRake(10, 1.0, 0, 0, 20, 0, 4, 2.5));
        assertTrue(DragonFightPlan.inRake(10, 3.0, 0, 0, 20, 0, 4, 2.5));
        assertTrue(DragonFightPlan.inRake(10, -3.0, 0, 0, 20, 0, 4, 2.5));
        assertFalse(DragonFightPlan.inRake(10, 5.0, 0, 0, 20, 0, 4, 2.5));
        assertEquals(9.0, DragonFightPlan.ring(12, 6, 0.5), 1e-9);
        // a stream along yaw 0 runs +z; the blind cone under its chest is clear
        assertTrue(DragonFightPlan.inStream(0.5, 10, 0, 0, 0, 3, 22, 4));
        assertFalse(DragonFightPlan.inStream(0, 2, 0, 0, 0, 3, 22, 4));
        assertFalse(DragonFightPlan.inStream(0, -10, 0, 0, 0, 3, 22, 4));
        assertEquals(0.0, DragonFightPlan.yaw(0, 0, 0, 5), 1e-9);
        assertTrue(DragonFightPlan.inStream(-10, 0, 0, 0, DragonFightPlan.yaw(0, 0, -10, 0), 3, 22, 4));
        // two arms 180 apart, the centre clear
        assertTrue(DragonFightPlan.onArm(0, -10, 0, 0, 0, 2, 2.5, 3, 27));
        assertFalse(DragonFightPlan.onArm(10, 0, 0, 0, 0, 2, 2.5, 3, 27));
        assertFalse(DragonFightPlan.onArm(0, 2, 0, 0, 0, 2, 2.5, 3, 27));
        assertEquals(30.0, DragonFightPlan.sweepAngle(-30, 120, 30, 60), 1e-9);
    }

    @Test
    void barrageFallsOnEveryTargetFirstThenNear() {
        List<double[]> s = DragonFightPlan.barrage(List.of(new double[] {0, 0}, new double[] {50, 50}), 8, 10, 7L);
        assertEquals(8, s.size());
        assertArrayEquals(new double[] {0, 0}, s.get(0), 1e-9);
        assertArrayEquals(new double[] {50, 50}, s.get(1), 1e-9);
        for (int i = 2; i < s.size(); i++) {
            double[] t = i % 2 == 0 ? new double[] {0, 0} : new double[] {50, 50};
            assertTrue(Math.hypot(s.get(i)[0] - t[0], s.get(i)[1] - t[1]) <= 10.0001);
        }
        assertEquals(0.6, DragonFightPlan.downdraftPush(3, true, 0.2), 1e-9);
        assertTrue(DragonFightPlan.exposed(1, 2));
        assertFalse(DragonFightPlan.exposed(2, 2));
    }
}
