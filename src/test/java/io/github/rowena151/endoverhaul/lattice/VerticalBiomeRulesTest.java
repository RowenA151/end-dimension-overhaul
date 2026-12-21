package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class VerticalBiomeRulesTest {
    private static final ClusterLattice L = new ClusterLattice(20261214L, LatticeSettings.DEFAULT);
    private static final Set<String> ALL = Set.of("a", "b", "c");

    @Test
    void emptyRegistryPicksNothing() {
        assertNull(new VerticalBiomeRules().pick(L, EndZones.Zone.WASTES, 0, 20, 0, ALL::contains));
    }

    @Test
    void bandHostAndPresenceGateTheRule() {
        var r = new VerticalBiomeRules();
        r.register(VerticalBiomeRule.of("a", EnumSet.of(EndZones.Zone.WASTES, EndZones.Zone.FEN), 10, 40, (l, x, y, z) -> true));
        assertEquals("a", r.pick(L, EndZones.Zone.WASTES, 5, 10, 5, ALL::contains));
        assertEquals("a", r.pick(L, EndZones.Zone.FEN, 5, 40, 5, ALL::contains));
        assertNull(r.pick(L, EndZones.Zone.WASTES, 5, 9, 5, ALL::contains), "below the band");
        assertNull(r.pick(L, EndZones.Zone.WASTES, 5, 41, 5, ALL::contains), "above the band");
        assertNull(r.pick(L, EndZones.Zone.GROVE, 5, 20, 5, ALL::contains), "not a host");
        assertNull(r.pick(L, EndZones.Zone.WASTES, 5, 20, 5, id -> false), "no biome paired with it in this world");
    }

    @Test
    void predicateDecidesAndFirstRegisteredWins() {
        var r = new VerticalBiomeRules();
        r.register(VerticalBiomeRule.of("a", EnumSet.allOf(EndZones.Zone.class), 0, 100, (l, x, y, z) -> x > 0));
        r.register(VerticalBiomeRule.of("b", EnumSet.allOf(EndZones.Zone.class), 0, 100, (l, x, y, z) -> true));
        assertEquals("a", r.pick(L, EndZones.Zone.DEEP, 1, 50, 0, ALL::contains));
        assertEquals("b", r.pick(L, EndZones.Zone.DEEP, -1, 50, 0, ALL::contains));
        assertEquals("b", r.pick(L, EndZones.Zone.DEEP, 1, 50, 0, id -> !id.equals("a")), "a skipped where absent");
    }

    @Test
    void pickInOrderFollowsTheListNotRegistration() {
        var r = new VerticalBiomeRules();
        r.register(VerticalBiomeRule.of("deep", EnumSet.allOf(EndZones.Zone.class), -60, -8, (l, x, y, z) -> true));
        r.register(VerticalBiomeRule.of("shelf", EnumSet.of(EndZones.Zone.WASTES), -14, 160, (l, x, y, z) -> true));
        var order = java.util.List.of("cave", "shelf", "deep");
        assertEquals("shelf", r.pickInOrder(L, EndZones.Zone.WASTES, 0, -10, 0, order), "the Shelf wins the overlap above -14");
        assertEquals("deep", r.pickInOrder(L, EndZones.Zone.WASTES, 0, -20, 0, order), "below the Shelf's band");
        assertEquals("deep", r.pickInOrder(L, EndZones.Zone.GROVE, 0, -10, 0, order), "not a Shelf host");
        assertEquals("deep", r.pick(L, EndZones.Zone.WASTES, 0, -10, 0, ALL_IDS::contains), "pick keeps registration order");
        assertNull(r.pickInOrder(L, EndZones.Zone.WASTES, 0, -10, 0, java.util.List.of("cave")), "unlisted rules never claim");
    }

    @Test
    void pickInOrderSeesLaterRulesAndOtherOrders() {
        var r = new VerticalBiomeRules();
        var all = EnumSet.allOf(EndZones.Zone.class);
        var ab = java.util.List.of("a", "b");
        var ba = java.util.List.of("b", "a");
        r.register(VerticalBiomeRule.of("b", all, 0, 100, (l, x, y, z) -> true));
        assertEquals("b", r.pickInOrder(L, EndZones.Zone.WASTES, 0, 0, 0, ab));
        r.register(VerticalBiomeRule.of("a", all, 0, 100, (l, x, y, z) -> true));
        assertEquals("a", r.pickInOrder(L, EndZones.Zone.WASTES, 0, 0, 0, ab), "a rule registered after the first look-up counts");
        assertEquals("b", r.pickInOrder(L, EndZones.Zone.WASTES, 0, 0, 0, ba), "another order is not answered from the last one");
        r.unregister("a");
        assertEquals("b", r.pickInOrder(L, EndZones.Zone.WASTES, 0, 0, 0, ab), "an unregistered rule no longer claims");
    }

    private static final Set<String> ALL_IDS = Set.of("cave", "shelf", "deep");

    @Test
    void reRegisteringReplacesInPlaceAndUnregisterRemoves() {
        var r = new VerticalBiomeRules();
        r.register(VerticalBiomeRule.of("a", EnumSet.allOf(EndZones.Zone.class), 0, 100, (l, x, y, z) -> false));
        r.register(VerticalBiomeRule.of("b", EnumSet.allOf(EndZones.Zone.class), 0, 100, (l, x, y, z) -> true));
        r.register(VerticalBiomeRule.of("a", EnumSet.allOf(EndZones.Zone.class), 0, 100, (l, x, y, z) -> true));
        assertEquals(2, r.rules().size());
        assertEquals("a", r.pick(L, EndZones.Zone.WASTES, 0, 0, 0, ALL::contains));
        r.unregister("a");
        assertEquals("b", r.pick(L, EndZones.Zone.WASTES, 0, 0, 0, ALL::contains));
    }

    @Test
    void sameAnswerOnEveryThread() throws Exception {
        var r = new VerticalBiomeRules();
        r.register(VerticalBiomeRule.of("a", EnumSet.allOf(EndZones.Zone.class), -64, 128,
                (l, x, y, z) -> ((l.seed() ^ x * 31L ^ y * 17L ^ z) & 3) == 0));
        long expect = 0;
        for (int x = 0; x < 64; x++) if (r.pick(L, EndZones.Zone.WASTES, x, x - 32, -x, ALL::contains) != null) expect++;
        final long want = expect;
        var pool = java.util.concurrent.Executors.newFixedThreadPool(4);
        try {
            var futures = new java.util.ArrayList<java.util.concurrent.Future<Long>>();
            for (int t = 0; t < 8; t++)
                futures.add(pool.submit(() -> {
                    long n = 0;
                    for (int x = 0; x < 64; x++) if (r.pick(L, EndZones.Zone.WASTES, x, x - 32, -x, ALL::contains) != null) n++;
                    return n;
                }));
            for (var f : futures) assertEquals(want, f.get());
        } finally {
            pool.shutdown();
        }
    }
}
