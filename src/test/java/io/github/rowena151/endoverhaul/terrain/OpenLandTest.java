package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The open biomes' shapes (Dec 22): wind stacks, ribbon curls, cracks and gusts. */
class OpenLandTest {
    @Test
    void aStackStandsUnbrokenAndFitsItsChunk() {
        for (int i = 0; i < 400; i++) {
            int h = 4 + i % 24;
            WindStack s = new WindStack(i * 7919L, h, i * 0.1);
            assertTrue(s.reach() < 15, "reach " + s.reach());
            assertFalse(s.rock(0, h, 0));
            int reach = (int) Math.ceil(s.reach());
            for (int k = 0; k < h; k++) {
                boolean joined = false;
                for (int x = -reach - 2; x <= reach + 2; x++)
                    for (int z = -reach - 2; z <= reach + 2; z++) {
                        if (!s.rock(x, k, z)) continue;
                        assertTrue(Math.hypot(x, z) <= s.reach() + 0.5, "past its reach at " + x + "," + z);
                        if (k == 0 || s.rock(x, k - 1, z)) joined = true;
                    }
                assertTrue(joined, "layer " + k + " of " + h + " hangs loose, stack " + i);
            }
        }
    }

    @Test
    void aStacksCapIsWiderThanItsWaistAndLeansDownwind() {
        WindStack s = new WindStack(42, 16, 0); // the wind blows along +x
        double waist = 99;
        for (int k = 0; k < 13; k++) waist = Math.min(waist, s.radius(k));
        assertTrue(waist < s.radius(14) - 0.8);
        int down = 0, up = 0;
        for (int i = 0; i < 200; i++) {
            WindStack t = new WindStack(i, 16, 0);
            for (int x = 1; x < 9; x++) {
                if (t.rock(x, 14, 0)) down++;
                if (t.rock(-x, 14, 0)) up++;
            }
        }
        assertTrue(down > up * 1.3, down + " downwind, " + up + " upwind");
    }

    @Test
    void curlsStandOnlyOnTheWindwardEdge() {
        RibbonCurl c = new RibbonCurl(5, 8, 55, 0.5);
        int some = 0, n = 0;
        for (int x = 0; x < 4000; x += 3) {
            assertEquals(0, c.height(x, 70, -0.5, 12));
            assertEquals(0, c.height(x, 70, 0, 12));
            double h = c.height(x, 70, 1, 12);
            assertTrue(h >= 0 && h <= 8);
            n++;
            if (h > 0) some++;
        }
        assertTrue(some > n * 0.25 && some < n * 0.8, some + " of " + n);
    }

    @Test
    void theWalkSweepsUpIntoACurl() {
        for (double h = 1; h <= 14; h += 0.5) {
            assertEquals(h, RibbonCurl.rise(h, 0), 1e-9);
            assertEquals(0, RibbonCurl.rise(h, RibbonCurl.reach(h)), 1e-9);
            for (double in = 0; in < 20; in += 0.5) assertTrue(RibbonCurl.rise(h, in) >= RibbonCurl.rise(h, in + 0.5));
            assertTrue(RibbonCurl.rise(h, RibbonCurl.reach(h) - 1) < 1, "a step at its foot");
        }
    }

    @Test
    void cracksAreThinAndEverywhere() {
        Cracks c = new Cracks(9, 24, 1.3);
        int hit = 0;
        for (int x = 0; x < 400; x++)
            for (int z = 0; z < 400; z++) if (c.at(x, z)) hit++;
        double share = hit / 160000.0;
        assertTrue(share > 0.02 && share < 0.16, "share " + share);
    }

    @Test
    void gustsComeAndGo() {
        double lo = 1, hi = 0;
        for (int t = 0; t < 12000; t += 20) {
            double g = Gusts.strength(1000, -400, t, 0.4, 1.1, 420), next = Gusts.strength(1000, -400, t + 1, 0.4, 1.1, 420);
            assertTrue(g >= 0 && g <= 1 && Math.abs(g - next) < 0.05, "jumps from " + g + " to " + next);
            lo = Math.min(lo, g);
            hi = Math.max(hi, g);
        }
        assertTrue(lo < 0.05 && hi > 0.8, lo + ".." + hi);
    }

    @Test
    void aWindFinIsOnePieceAndSweepsDownwind() {
        for (int i = 0; i < 300; i++) {
            WindFin f = new WindFin(i * 104729L, 4 + i % 15, i * 0.2);
            int reach = (int) Math.ceil(f.reach()) + 2;
            for (int k = 0; k < f.height; k++) {
                boolean joined = false;
                for (int x = -reach; x <= reach; x++)
                    for (int z = -reach; z <= reach; z++) {
                        if (!f.rock(x, k, z)) continue;
                        assertTrue(Math.hypot(x, z) <= f.reach() + 1e-6 && f.reach() <= WindFin.MAX_REACH, "past its reach");
                        if (k == 0 || f.rock(x, k - 1, z)) joined = true;
                    }
                assertTrue(joined, "layer " + k + " hangs loose, fin " + i);
            }
        }
        WindFin f = new WindFin(3, 8, 0); // the wind blows along +x
        double foot = 0, tip = 0;
        int a = 0, b = 0;
        for (int x = -12; x <= 12; x++) {
            if (f.rock(x, 0, 0)) { foot += x; a++; }
            if (f.rock(x, 7, 0)) { tip += x; b++; }
        }
        assertTrue(tip / b > foot / a + 1, "not swept: " + foot / a + " to " + tip / b);
    }

    @Test
    void aBurstIsletIsTwoHalvesWithGlassBetweenThem() {
        for (int i = 0; i < 200; i++) {
            SplitStone s = new SplitStone(i * 7919L, io.github.rowena151.endoverhaul.config.OpenLandConfig.isletSplit(), io.github.rowena151.endoverhaul.config.OpenLandConfig.isletSplitGap());
            int reach = (int) Math.ceil(s.reach());
            assertTrue(reach <= 15, "reach " + s.reach());
            java.util.Map<java.util.List<Integer>, SplitStone.Part> rock = new java.util.HashMap<>();
            int heart = 0;
            for (int x = -reach - 2; x <= reach + 2; x++)
                for (int z = -reach - 2; z <= reach + 2; z++)
                    for (int y = s.bottom() - 2; y <= s.top() + 2; y++) {
                        SplitStone.Part p = s.at(x, y, z);
                        if (p == SplitStone.Part.AIR) continue;
                        assertTrue(Math.max(Math.abs(x), Math.abs(z)) <= reach && y >= s.bottom() && y <= s.top(), "past its bounds at " + x + "," + y + "," + z);
                        rock.put(java.util.List.of(x, y, z), p);
                        if (p == SplitStone.Part.HEART) heart++;
                    }
            assertTrue(heart > 10, "heart " + heart + " of stone " + i);
            // the two biggest pieces are its halves; crumbs broken off the faces are few
            java.util.List<Integer> pieces = new java.util.ArrayList<>();
            java.util.Set<java.util.List<Integer>> left = new java.util.HashSet<>(rock.keySet());
            while (!left.isEmpty()) {
                java.util.ArrayDeque<java.util.List<Integer>> q = new java.util.ArrayDeque<>();
                var first = left.iterator().next();
                left.remove(first);
                q.add(first);
                int n = 0;
                while (!q.isEmpty()) {
                    var b = q.poll();
                    n++;
                    for (int d = 0; d < 6; d++) {
                        int w = d % 2 * 2 - 1;
                        var to = java.util.List.of(b.get(0) + (d / 2 == 0 ? w : 0), b.get(1) + (d / 2 == 1 ? w : 0), b.get(2) + (d / 2 == 2 ? w : 0));
                        if (left.remove(to)) q.add(to);
                    }
                }
                pieces.add(n);
            }
            pieces.sort(java.util.Comparator.reverseOrder());
            assertTrue(pieces.size() >= 2 && pieces.get(1) > rock.size() * 0.15, "stone " + i + " is not in two halves: " + pieces);
            assertTrue(pieces.get(0) + pieces.get(1) > rock.size() * 0.97, "stone " + i + " crumbles: " + pieces);
        }
    }

    @Test
    void aSplinterTrailStaysInReachAndAJumpApart() {
        for (int i = 0; i < 300; i++) {
            var trail = SplitStone.trail(i, i * 0.37, -4, 14, 4);
            assertTrue(trail.size() >= 3, "only " + trail.size() + " splinters in trail " + i);
            SplitStone.Splinter last = null;
            for (var s : trail) {
                assertTrue(Math.hypot(s.x(), s.z()) + s.half() < 15);
                if (last != null) {
                    assertTrue(Math.hypot(s.x() - last.x(), s.z() - last.z()) - s.half() - last.half() < 3.6, "a gap too wide in trail " + i);
                    assertTrue(s.y() - last.y() <= 2, "a step too high in trail " + i);
                }
                last = s;
            }
        }
    }

    @Test
    void anIsletsEdgeLiesWhereItsRockEnds() {
        for (int i = 0; i < 300; i++) {
            Rubble.Lump l = new Rubble.Lump();
            Rubble.make(i * 7919L, 0, 0, 0, 0, 0, io.github.rowena151.endoverhaul.config.OpenLandConfig.islet(), l);
            double a = i * 0.37, ux = Math.cos(a), uz = Math.sin(a), edge = l.edge(ux, uz);
            assertTrue(edge > 1 && edge <= Math.ceil(l.extent), "edge " + edge + " of " + l.extent);
            boolean rock = false;
            for (int k = 0; k < l.n; k++) rock |= Rubble.span(l, k, (int) Math.round(ux * edge), (int) Math.round(uz * edge), new double[3]);
            assertTrue(rock, "no rock at the edge of islet " + i);
        }
    }
}
