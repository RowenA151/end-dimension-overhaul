package io.github.rowena151.endoverhaul.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SkyBanksTest {
    private static final SkyBanks.Params P = SkyBanks.Params.DEFAULT;

    @Test
    void banksHangAtEveryHeightOfTheLayer() {
        int[] thirds = new int[3];
        for (int t = 0; t < 400_000; t += 20_000)
            for (SkyBanks.Bank b : SkyBanks.near(5000, -3000, 1500, t, P)) {
                assertTrue(b.y() >= P.bottom() && b.y() <= P.top(), "out of the layer: " + b.y());
                assertTrue(b.weight() > 0 && b.weight() <= 1);
                assertTrue(b.lobes() >= P.lobesMin() && b.lobes() <= P.lobesMax());
                thirds[(int) Math.min(2, (b.y() - P.bottom()) / (P.top() - P.bottom()) * 3)]++;
            }
        int all = thirds[0] + thirds[1] + thirds[2];
        for (int n : thirds) assertTrue(n > all / 5, "banks crowd at one height: " + java.util.Arrays.toString(thirds));
    }

    @Test
    void aBankGlidesAndNeverJumpsOrPops() {
        Map<Long, SkyBanks.Bank> last = new HashMap<>();
        int kept = 0;
        for (double t = 1.0E6; t < 1.0E6 + 60_000; t += 20) {
            Map<Long, SkyBanks.Bank> now = new HashMap<>();
            for (SkyBanks.Bank b : SkyBanks.near(0, 0, 900, t, P)) {
                assertNull(now.put(b.shape(), b), "two banks share a shape");
                SkyBanks.Bank was = last.get(b.shape());
                if (was != null) {
                    kept++;
                    double moved = Math.hypot(b.x() - was.x(), b.z() - was.z());
                    assertTrue(moved > 0 && moved <= P.speed() * 1.3 * 20 + 1e-6, "moved " + moved);
                    assertTrue(Math.abs(b.y() - was.y()) < 1, "climbed " + (b.y() - was.y()));
                    assertTrue(Math.abs(b.weight() - was.weight()) < 0.02, "popped");
                } else if (!last.isEmpty() && Math.hypot(b.x(), b.z()) < 890) assertTrue(b.weight() < 0.02, "a bank popped up at " + b.weight());
            }
            last = now;
        }
        assertTrue(kept > 1000);
    }

    @Test
    void theSameSkyForEveryone() {
        assertEquals(SkyBanks.near(100, 200, 800, 1234.5, P), SkyBanks.near(100, 200, 800, 1234.5, P));
        // Whoever looks from elsewhere sees the same bank in the same place.
        SkyBanks.Bank b = SkyBanks.near(100, 200, 800, 1234.5, P).get(0);
        assertTrue(SkyBanks.near(b.x() + 50, b.z(), 800, 1234.5, P).stream()
                .anyMatch(o -> o.shape() == b.shape() && Math.abs(o.x() - b.x()) < 1e-6 && Math.abs(o.y() - b.y()) < 1e-6));
    }

    @Test
    void breathIsThickInABankAndClearOutsideIt() {
        SkyBanks.Bank full = SkyBanks.near(0, 0, 3000, 50_000, P).stream().max(java.util.Comparator.comparingDouble(SkyBanks.Bank::weight)).orElseThrow();
        SkyBanks.Lobe l = SkyBanks.lobes(full).get(0);
        double x = full.x() + l.x(), y = full.y() + (l.y() + 5) * P.tall(), z = full.z() + l.z();
        assertTrue(SkyBanks.density(x, y, z, 50_000, P) > 0.8);
        assertEquals(0, SkyBanks.density(full, x, y + 125, z, P.tall()));
        assertEquals(0, SkyBanks.density(x, 100, z, 50_000, P));
        assertEquals(0, SkyBanks.density(full, full.x() + SkyBanks.reach(P), full.y(), full.z(), P.tall()));
    }

    @Test
    void noChanceNoBanks() {
        SkyBanks.Params none = new SkyBanks.Params(420, 0, 3, 0.07, 308, 412, 24000, 36000, 2, 7, 0.7, 1.7);
        assertEquals(List.of(), SkyBanks.near(0, 0, 2000, 0, none));
    }

    @Test
    void noTwoBanksNearTheMiddleAreTheSame() {
        for (SkyBanks.Params p : List.of(P, SkyBanks.Params.SEA))
            for (double t = 0; t < 100_000; t += 9_000) {
                List<SkyBanks.Bank> all = SkyBanks.near(300, 225, 1500, t, p);
                assertEquals(all.size(), all.stream().map(SkyBanks.Bank::shape).distinct().count());
            }
    }

    /** The storm sea lies under the islands and covers most of the sky's floor, with rents left in it. */
    @Test
    void theSeaCoversMostOfTheSkysFloor() {
        SkyBanks.Params sea = SkyBanks.Params.SEA;
        int in = 0, all = 0;
        for (double t : new double[] {0, 300_000, 1.0E6})
            for (int x = -600; x <= 600; x += 40)
                for (int z = -600; z <= 600; z += 40, all++) if (SkyBanks.density(x, 308, z, t, sea) > 0.15) in++;
        assertTrue(in > all * 0.55 && in < all * 0.97, "it covers " + 100 * in / all + "%");
        for (SkyBanks.Bank b : SkyBanks.near(0, 0, 900, 5.0E5, sea)) assertTrue(b.y() >= sea.bottom() && b.y() <= sea.top());
        assertTrue(SkyBanks.near(0, 0, 900, 0, sea).stream().noneMatch(b -> SkyBanks.near(0, 0, 900, 0, P).stream().anyMatch(o -> o.shape() == b.shape())), "a bank of the sea shares its shape with a drifting one");
    }
}
