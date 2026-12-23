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
        assertEquals(6, ThemeTable.grown(4, 1.5));
        assertEquals(3, ThemeTable.grown(3, 1.0));
        assertEquals(3, ThemeTable.squadSize(new ThemeTable.Spawn("a:b", 2, ThemeTable.From.RING, 0, false), 1.4, 1.0));
        assertEquals(1, ThemeTable.squadSize(new ThemeTable.Spawn("a:b", 1, ThemeTable.From.BACK, 0, true), 1.4, 1.5), "a leader comes alone");
        var one = new ThemeTable.Spawn("a:b", 1, ThemeTable.From.BACK, 0, false, true);
        assertEquals(1, ThemeTable.squadSize(one, 1.4, 1.0), "a fixed squad keeps its count");
        assertEquals(2, ThemeTable.squadSize(one, 1.4, 1.5), "a key still adds to a fixed squad");
        assertEquals(3, ThemeTable.partySize(one, 3, 1, 0.5, 4), "one player gets the squad as it is");
        assertEquals(6, ThemeTable.partySize(one, 3, 3, 0.5, 4));
        assertEquals(ThemeTable.partySize(one, 3, 4, 0.5, 4), ThemeTable.partySize(one, 3, 9, 0.5, 4), "a wave grows for four at most");
        assertEquals(1, ThemeTable.partySize(new ThemeTable.Spawn("a:b", 1, ThemeTable.From.BACK, 0, true), 1, 3, 0.5, 4), "a leader comes alone to a group too");
        assertEquals(1, ThemeTable.partySize(one, 1, 2, 0.5, 4), "a fixed single stays one for two");
        assertEquals(2, ThemeTable.partySize(one, 1, 3, 0.5, 4));
        assertEquals(3, ThemeTable.partySize(new ThemeTable.Spawn("a:b", 2, ThemeTable.From.RING, 0, false), 2, 2, 0.5, 4));
        int[] many = {9, 1, 8, 2}, few = {3, 4}, ones = {1, 1, 1};
        ThemeTable.fit(many, 16);
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[] {6, 1, 7, 2}, many, "the biggest squads give way, none is lost");
        ThemeTable.fit(few, 16);
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[] {3, 4}, few);
        ThemeTable.fit(ones, 2);
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[] {1, 1, 1}, ones);
    }

    @Test
    void caveThemesComeFromTheCavesRoundTheIslandForTheirShareOfRuns() {
        var w = List.of(List.of(new ThemeTable.Spawn("minecraft:endermite", 2)));
        var wastes = new ThemeTable.Theme("t:spire", List.of("x:wastes"), ThemeTable.Life.ANY, 10, w, "l");
        var any = new ThemeTable.Theme("t:any", List.of(), ThemeTable.Life.ANY, 10, w, "l");
        var warren = new ThemeTable.Theme("t:warren", List.of("x:crystal_hollow"), ThemeTable.Life.ANY, 10, w, "l");
        var cryptAlive = new ThemeTable.Theme("t:crypt_alive", List.of("x:lantern_hollow"), ThemeTable.Life.ALIVE, 10, w, "l");
        var cryptQuiet = new ThemeTable.Theme("t:crypt_quiet", List.of("x:lantern_hollow"), ThemeTable.Life.QUIET, 10, w, "l");
        var all = List.of(wastes, any, warren, cryptAlive, cryptQuiet);
        // No cave near: never a cave theme (the old behaviour).
        for (double u = 0; u < 1; u += 0.01) assertEquals(wastes, ThemeTable.pick(all, "x:wastes", List.of(), true, 0.6, u));
        // A Crystal Hollow under the island: about 60% of runs are the Chime Warren, the rest the biome's own.
        int warrens = 0, n = 0;
        for (double u = 0; u < 1; u += 0.001, n++) {
            var t = ThemeTable.pick(all, "x:wastes", List.of("x:crystal_hollow"), true, 0.6, u);
            assertTrue(t == warren || t == wastes, "picked " + t.id());
            if (t == warren) warrens++;
        }
        assertEquals(0.6, warrens / (double) n, 0.01);
        // Cave themes follow life like any other, and fallbacks never count as cave themes.
        assertEquals(List.of(cryptQuiet), ThemeTable.caveCandidates(all, List.of("x:lantern_hollow"), false));
        assertEquals(List.of(cryptAlive), ThemeTable.caveCandidates(all, List.of("x:lantern_hollow"), true));
        assertEquals(List.of(), ThemeTable.caveCandidates(all, List.of("x:unknown"), true));
        // A share of 0 turns them off; a share of 1 makes every run the cave's.
        assertEquals(wastes, ThemeTable.pick(all, "x:wastes", List.of("x:crystal_hollow"), true, 0.0, 0.1));
        assertEquals(warren, ThemeTable.pick(all, "x:wastes", List.of("x:crystal_hollow"), true, 1.0, 0.9));
    }

    @Test
    void theCaveSearchFindsUndergroundBiomesNearestFirstAndOnlyThose() {
        var under = Set.of("x:crystal_hollow", "x:lantern_hollow");
        // A Lantern Hollow 40 below the core's column, a Crystal Hollow 60 out to the side and 20 below; wastes elsewhere.
        DungeonCaves.Sampler at = (dx, y, dz) -> {
            if (Math.abs(dx) <= 12 && Math.abs(dz) <= 12 && y <= 20 && y >= 0) return "x:lantern_hollow";
            if (dx >= 54 && dx <= 66 && Math.abs(dz) <= 12 && y <= 40 && y >= 30) return "x:crystal_hollow";
            return y > 55 ? "x:wastes" : "x:deep";
        };
        assertEquals(List.of("x:lantern_hollow", "x:crystal_hollow"), DungeonCaves.near(under, 96, 12, 60, -8, at));
        assertEquals(List.of("x:lantern_hollow"), DungeonCaves.near(under, 40, 12, 60, -8, at), "a cave past the reach was found");
        assertEquals(List.of(), DungeonCaves.near(under, 96, 12, 60, 25, at).stream().filter(s -> s.equals("x:lantern_hollow")).toList(),
                "a cave below the depth was found");
    }

    @Test
    void aPushingBeamSweepsThoseOnItsLineAlongWithIt() {
        // A beam blowing from (-10, 2) to (10, 2): whoever stands on its line goes +x, on either side of its middle.
        for (double z : new double[] {2.5, 1.5}) {
            double[] p = DungeonHazards.push(-10, 2, 10, 2, 3, z, 1.25);
            assertTrue(p != null && p[0] > 0.99 && Math.abs(p[1]) < 1e-9, "pushed " + java.util.Arrays.toString(p));
        }
        // the other way round it blows the other way
        double[] back = DungeonHazards.push(10, 2, -10, 2, 3, 2, 1.25);
        assertTrue(back != null && back[0] < -0.99, "pushed " + java.util.Arrays.toString(back));
        assertTrue(DungeonHazards.push(-10, 2, 10, 2, 3, 5, 1.25) == null, "a player off the line was caught");
        assertTrue(DungeonHazards.push(-10, 2, 10, 2, 12, 2, 1.25) == null, "a player past the beam's end was caught");
    }

    @Test
    void squadsComeFromWhereTheThemePutsThem() {
        double gate = 0.7;
        for (ThemeTable.From from : ThemeTable.From.values())
            for (int n = 1; n <= 9; n++)
                for (int i = 0; i < n; i++)
                    for (double u : new double[] {0, 0.5, 0.99}) {
                        double[] s = from.spot(i, n, gate, u, u, 4, 9);
                        assertTrue(s[1] >= 4 && s[1] <= 9, from + " lands " + s[1] + " out");
                        double toGate = Math.cos(s[0] - gate);
                        if (from == ThemeTable.From.GATE) assertTrue(toGate > 0.4, "a gate squad off the gate: " + toGate);
                        if (from == ThemeTable.From.BACK) assertTrue(toGate < -0.4, "a back squad off the back: " + toGate);
                    }
        double left = Math.sin(ThemeTable.From.FLANKS.spot(0, 4, gate, 0.5, 0.5, 4, 9)[0] - gate), right = Math.sin(ThemeTable.From.FLANKS.spot(1, 4, gate, 0.5, 0.5, 4, 9)[0] - gate);
        assertTrue(left * right < 0, "both halves of a flanking squad come from one side");
    }

    /** Three Peeled at the very start killed a player in iron four times over, dodging or not (played 2026-12-22): a first wave asks for one at most, which {@code dungeon.mobFactor} (1.4, rounded up) makes two unless the squad is fixed. */
    @Test
    void noTrialOpensOnAPackOfPeeled() throws Exception {
        try (var files = java.nio.file.Files.list(java.nio.file.Path.of(TrialRunTest.class.getResource("/data/endoverhaul/dungeon_themes").toURI()))) {
            for (var f : files.toList()) {
                var first = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject().getAsJsonArray("waves").get(0).getAsJsonArray();
                int peeled = 0;
                for (var s : first) if (s.getAsJsonObject().get("entity").getAsString().equals("endoverhaul:peeled")) peeled += s.getAsJsonObject().get("count").getAsInt();
                org.junit.jupiter.api.Assertions.assertTrue(peeled <= 1, f + " opens with " + peeled + " Peeled");
            }
        }
    }
}
