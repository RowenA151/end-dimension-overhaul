package io.github.rowena151.endoverhaul.first;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WellAsksTest {
    private static final long DAY = 24000;
    private static final WellAsks.Ages AGES = new WellAsks.Ages(1.5, 2, 0.5);
    private static final List<TrinketGifts.Gift> TABLE = TrinketGifts.parse(List.of("a:scale*3=3", "a:husk*4=2", "a:gel*8=1", "a:pearl*4=2"));

    @Test
    void theAskIsTheSameForEveryoneAllDayAndTurnsOverAtTheWellsOwnHour() {
        long seed = 20261214L;
        long off = WellAsks.offset(seed, 100, -300, DAY);
        assertTrue(off >= 0 && off < DAY);
        long start = DAY * 10 - off; // the first tick of ask-day 10 at this well
        long d = WellAsks.dayIndex(seed, 100, -300, start, DAY);
        assertEquals(10, d);
        assertEquals(d, WellAsks.dayIndex(seed, 100, -300, start + DAY - 1, DAY));
        assertEquals(d + 1, WellAsks.dayIndex(seed, 100, -300, start + DAY, DAY));
        assertEquals(d - 1, WellAsks.dayIndex(seed, 100, -300, start - 1, DAY), "a clock set back gives an earlier day");
        assertEquals(WellAsks.ask(seed, 100, -300, d, TABLE, FirstWellSites.Age.COMMON, AGES),
                WellAsks.ask(seed, 100, -300, d, TABLE, FirstWellSites.Age.COMMON, AGES));
        // Wells turn over at different hours.
        int same = 0;
        for (int i = 0; i < 100; i++) if (WellAsks.offset(seed, i * 230, i * 17, DAY) == off) same++;
        assertTrue(same < 5);
    }

    @Test
    void theWeightsAreHonouredOverManyDays() {
        Map<String, Integer> n = new HashMap<>();
        int days = 10_000;
        for (long d = 0; d < days; d++) n.merge(WellAsks.pick(7L, 1200, 3400, d, TABLE).id(), 1, Integer::sum);
        int total = TrinketGifts.totalWeight(TABLE);
        for (TrinketGifts.Gift g : TABLE) {
            double want = 100.0 * g.weight() / total, got = 100.0 * n.getOrDefault(g.id(), 0) / days;
            assertTrue(Math.abs(want - got) <= 3, g.id() + ": " + got + "% against " + want + "%");
        }
    }

    @Test
    void oldWellsAskMoreAndRollTwiceBorderWellsAskLess() {
        assertEquals(3, WellAsks.count(3, FirstWellSites.Age.COMMON, AGES));
        assertEquals(5, WellAsks.count(3, FirstWellSites.Age.OLD, AGES), "1.5 x 3 rounds up");
        assertEquals(6, WellAsks.count(4, FirstWellSites.Age.OLD, AGES));
        assertEquals(2, WellAsks.count(3, FirstWellSites.Age.BORDER, AGES));
        assertEquals(1, WellAsks.count(1, FirstWellSites.Age.BORDER, AGES), "never less than one");
        assertEquals(2, WellAsks.rewardRolls(FirstWellSites.Age.OLD, AGES));
        assertEquals(1, WellAsks.rewardRolls(FirstWellSites.Age.COMMON, AGES));
        assertEquals(1, WellAsks.rewardRolls(FirstWellSites.Age.BORDER, AGES));
    }

    @Test
    void onlyWhatIsStillAskedIsTakenAndMalformedLinesAreSkipped() {
        assertEquals(3, WellAsks.taken(4, 1, 64));
        assertEquals(2, WellAsks.taken(4, 1, 2));
        assertEquals(0, WellAsks.taken(4, 4, 10));
        var t = TrinketGifts.parse(List.of("a:x*2=1", "broken", "a:y*0=3", "a:z=0", "a:w*q=2", "=4"));
        assertEquals(1, t.size());
        assertNull(WellAsks.pick(1, 2, 3, 4, List.of()));
        assertNotEquals(null, WellAsks.ask(1, 2, 3, 4, t, FirstWellSites.Age.COMMON, AGES));
    }
}
