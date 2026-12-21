package io.github.rowena151.endoverhaul.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TrialRunTest {
    private static final TrialRun.Rules R = new TrialRun.Rules(1000, 5000, 20, 100);
    private static final UUID A = UUID.randomUUID(), B = UUID.randomUUID();

    @Test
    void threeWavesClearAndPayEachFighterOffCooldown() {
        TrialRun r = new TrialRun();
        assertTrue(r.start(A, 0, 3, false, R));
        r.join(B);
        Set<UUID> owed = new HashSet<>();
        assertEquals(TrialRun.Outcome.NEXT_WAVE, r.waveCleared(100, R, owed));
        assertEquals(TrialRun.Outcome.NEXT_WAVE, r.waveCleared(200, R, owed));
        assertTrue(owed.isEmpty());
        assertEquals(TrialRun.Outcome.CLEARED, r.waveCleared(300, R, owed));
        assertEquals(Set.of(A, B), owed);
        assertEquals(TrialRun.Phase.RESTING, r.phase());
        assertEquals(5000, r.cooldownLeft(A, 300));
    }

    @Test
    void theCooldownIsPerPlayer() {
        TrialRun r = new TrialRun();
        r.start(A, 0, 1, false, R);
        Set<UUID> owed = new HashSet<>();
        r.waveCleared(10, R, owed);
        assertFalse(r.canStart(A, 20), "started while resting");
        assertEquals(TrialRun.Outcome.READY, r.tick(30, R));
        assertFalse(r.canStart(A, 40), "A started again on cooldown");
        assertTrue(r.canStart(B, 40), "B is held by A's cooldown");
        // B starts it; A helps but is owed nothing and keeps the old cooldown.
        r.start(B, 40, 1, false, R);
        r.join(A);
        owed.clear();
        r.waveCleared(50, R, owed);
        assertEquals(Set.of(B), owed);
        assertEquals(5010, r.cooldowns().get(A));
        r.tick(80, R);
        assertTrue(r.canStart(A, 5010));
    }

    @Test
    void theClockFailsARunAndNobodyIsOwed() {
        TrialRun r = new TrialRun();
        r.start(A, 0, 3, true, R);
        assertTrue(r.keyed());
        assertEquals(400, r.timeLeft(600));
        assertEquals(TrialRun.Outcome.NOTHING, r.tick(999, R));
        assertEquals(TrialRun.Outcome.FAILED, r.tick(1000, R));
        assertEquals(TrialRun.Phase.RESTING, r.phase());
        assertFalse(r.onCooldown(A, 1000), "a failed run put its fighter on cooldown");
        Set<UUID> owed = new HashSet<>();
        assertEquals(TrialRun.Outcome.NOTHING, r.waveCleared(1001, R, owed));
        assertEquals(TrialRun.Outcome.READY, r.tick(1100, R));
        assertTrue(r.canStart(A, 1100));
    }

    @Test
    void themesFollowBiomeAndLifeWithFallbacksAndHooks() {
        var w = List.of(List.of(new ThemeTable.Spawn("minecraft:endermite", 2)));
        var alive = new ThemeTable.Theme("t:grove_alive", List.of("x:grove"), ThemeTable.Life.ALIVE, 10, w, "l");
        var quiet = new ThemeTable.Theme("t:grove_quiet", List.of("x:grove"), ThemeTable.Life.QUIET, 10, w, "l");
        var any = new ThemeTable.Theme("t:any", List.of(), ThemeTable.Life.ANY, 10, w, "l");
        var later = new ThemeTable.Theme("t:deep", List.of("x:not_yet"), ThemeTable.Life.ANY, 10, w, "l");
        var all = List.of(alive, quiet, any, later);
        assertEquals(alive, ThemeTable.pick(all, "x:grove", true, 0.5));
        assertEquals(quiet, ThemeTable.pick(all, "x:grove", false, 0.5));
        assertEquals(List.of(any), ThemeTable.candidates(all, "x:wastes", true));
        for (double u = 0; u < 1; u += 0.05) assertFalse(ThemeTable.pick(all, "x:wastes", false, u) == later, "a hook theme was picked");
        assertEquals(6, ThemeTable.keyedCount(4, 1.5));
        assertEquals(3, ThemeTable.keyedCount(3, 1.0));
    }
}
