package io.github.rowena151.endoverhaul.dragon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NestMassifTest {
    private static final NestMassif.Params P = NestMassif.Params.DEFAULT;
    /** The hill's numbers as the nest builds it: the lip's foot ten blocks out, sixteen blocks of rise, 48 of reach. */
    private static final double LIP = 10, REACH = 48;
    private static final int RISE = 16;

    private static double h(NestMassif.Layout m, double x, double z) {
        return NestMassif.height(m, x, z, Math.hypot(x, z) - LIP, REACH);
    }

    /** How far out toward bearing {@code a} the hill's foot lies (where the flank drops past the rise). */
    private static double foot(NestMassif.Layout m, double a) {
        for (double d = LIP; d < 120; d += 0.5)
            if (h(m, Math.cos(a) * d, Math.sin(a) * d) < -RISE - 1) return d;
        return 120;
    }

    /** Blocks out from the lip toward bearing {@code a} before the flank has dropped half the rise. */
    private static double halfway(NestMassif.Layout m, double a) {
        for (double d = LIP; d < 120; d += 0.5)
            if (h(m, Math.cos(a) * d, Math.sin(a) * d) < -RISE / 2.0) return d - LIP;
        return 120;
    }

    @Test
    void sameKeySameMassif() {
        var a = NestMassif.layout(42, P);
        var b = NestMassif.layout(42, P);
        for (int x = -40; x <= 40; x += 7)
            for (int z = -40; z <= 40; z += 7) assertEquals(h(a, x, z), h(b, x, z));
    }

    @Test
    void footprintIsStretchedAndLobed() {
        for (long key = 1; key <= 40; key++) {
            var m = NestMassif.layout(key * 7919, P);
            double min = Double.MAX_VALUE, max = 0;
            for (int i = 0; i < 72; i++) {
                double f = foot(m, i * Math.PI / 36);
                min = Math.min(min, f);
                max = Math.max(max, f);
            }
            // (1.6 before ticket "nest2"; its knoll and the sub-peak's horn fill out the hill across its long axis a little.)
            assertTrue(max / min >= 1.45, "key " + key + ": footprint " + min + " to " + max + " is too round");
            assertTrue(max <= REACH + 8, "key " + key + ": the foot runs out to " + max);
        }
    }

    @Test
    void oneSideIsACliffAndTheOtherAGentleSkirt() {
        for (long key = 1; key <= 40; key++) {
            var m = NestMassif.layout(key * 7919, P);
            double gentle = 0;
            for (double b = -0.4; b <= 0.4; b += 0.1) gentle = Math.max(gentle, foot(m, m.skirt() + b));
            double steep = foot(m, m.cliff());
            // The skirt runs out long and low (a gentle slope well under a block down per block out).
            assertTrue(gentle - LIP >= 1.25 * (RISE + 1), "key " + key + ": the gentle skirt ends only " + gentle + " out");
            // Somewhere down the cliff side the flank drops sheer: seven blocks or more in four.
            double sheer = 0;
            for (double b = -0.3; b <= 0.3; b += 0.1)
                for (double d = LIP; d < steep; d += 0.5) {
                    double c = Math.cos(m.cliff() + b), s = Math.sin(m.cliff() + b);
                    sheer = Math.max(sheer, h(m, c * d, s * d) - h(m, c * (d + 4), s * (d + 4)));
                }
            assertTrue(sheer >= 7, "key " + key + ": the cliff side drops at most " + sheer + " in four blocks");
        }
    }

    @Test
    void theSubPeakStandsOffCentreOverTheRim() {
        for (long key = 1; key <= 40; key++) {
            var m = NestMassif.layout(key * 7919, P);
            double best = Double.NEGATIVE_INFINITY, bx = 0, bz = 0;
            for (int x = -40; x <= 40; x++)
                for (int z = -40; z <= 40; z++) {
                    if (Math.hypot(x, z) < LIP) continue;
                    double v = h(m, x, z);
                    if (v > best) {
                        best = v;
                        bx = x;
                        bz = z;
                    }
                }
            assertTrue(best >= 2, "key " + key + ": the highest flank point is only " + best + " over the top");
            // Off-centre: across the hollow from the summit the flank stands well lower.
            assertTrue(best - h(m, -bx, -bz) >= 4, "key " + key + ": the summit at " + bx + "," + bz + " is matched across the hollow");
        }
    }

    @Test
    void theOutlineChangesWithTheBearing() {
        // Seen from the ground the outline is the flank's height profile: it must differ round the hill, not just turn.
        for (long key = 1; key <= 40; key++) {
            var m = NestMassif.layout(key * 7919, P);
            double[] ring = new double[72];
            double mean = 0;
            for (int i = 0; i < 72; i++) {
                double a = i * Math.PI / 36;
                ring[i] = h(m, Math.cos(a) * 20, Math.sin(a) * 20);
                mean += ring[i] / 72;
            }
            double var = 0;
            for (double v : ring) var += (v - mean) * (v - mean) / 72;
            assertTrue(Math.sqrt(var) >= 3, "key " + key + ": the flank 20 out varies only " + Math.sqrt(var));
        }
    }

    @Test
    void theBreachStaysClear() {
        for (long key = 1; key <= 200; key++) {
            var m = NestMassif.layout(key * 104729, P);
            double clear = P.breachHalfWidth();
            assertTrue(NestMassif.angle(m.peak().bearing(), NestMassif.NORTH) >= clear, "key " + key + ": the sub-peak is in the breach");
            assertTrue(NestMassif.angle(m.cliff(), NestMassif.NORTH) >= clear, "key " + key + ": the cliff faces the breach");
            for (var s : m.shoulders()) assertTrue(NestMassif.angle(s.bearing(), NestMassif.NORTH) >= clear, "key " + key + ": a shoulder is in the breach");
            for (var r : m.buttresses()) assertTrue(NestMassif.angle(r.bearing(), NestMassif.NORTH) >= clear - 1e-9, "key " + key + ": a buttress runs down the breach");
        }
    }

    @Test
    void roundWhenEverythingIsOff() {
        var flat = new NestMassif.Params(0, 0, 1, 1, 1, 0, 1, 0, 0, 17, 1, 0, 6, 25, 0, 0, 3, 0, 0, 0, 0, 0.7, 3, NestMassif.Relief.NONE);
        var m = NestMassif.layout(5, flat);
        double first = foot(m, 0);
        for (int i = 1; i < 36; i++) assertEquals(first, foot(m, i * Math.PI / 18), 1.0);
    }

    @Test
    void shelvesStepOnlySomeSectors() {
        var m = NestMassif.layout(77, P);
        int stepped = 0, n = 0;
        for (int i = 0; i < 360; i++) {
            double a = i * Math.PI / 180, x = Math.cos(a) * 30, z = Math.sin(a) * 30;
            double v = -8.5;
            if (NestMassif.shelves(m, a, x, z, v) != v) stepped++;
            n++;
        }
        assertTrue(stepped > 0 && stepped < n * 0.7, stepped + " of " + n + " bearings are stepped");
    }

    @Test
    void neverStandsOverItsCap() {
        // The nest's box and its scans are sized from maxHeight: nothing may stand over it, even at the config's top end.
        var bigRelief = new NestMassif.Relief(10, 4, 8, 40, 4, 3, 2, 0, 14, 6, 0, 10, 0, 30);
        var big = new NestMassif.Params(0.6, 0.5, 0.3, 0.3, 6.0, 1.5, 2.0, 1.5, 12.0, 12.0, 0.5, 4, 1.0, 14.0, 12, 8.0, 8.0, 0, 0.0, 8.0, 0.0, 0.2, 3, bigRelief);
        for (var p : new NestMassif.Params[] {P, big})
            for (long key = 0; key < 40; key++) {
                var m = NestMassif.layout(key * 0x9E3779B97F4A7C15L + 3, p);
                for (int x = -60; x <= 60; x++)
                    for (int z = -60; z <= 60; z++)
                        assertTrue(h(m, x, z) <= NestMassif.maxHeight(p) + 1e-9, "key " + key + " stands over its cap at " + x + "," + z);
            }
    }

    // ---- ticket "nest2": never a lopsided pyramid ----

    /** The keys the pyramid metrics probe: two hundred nests. */
    private static NestMassif.Layout probe(int k) {
        return NestMassif.layout((k + 1) * 0x9E3779B97F4A7C15L + 17, P);
    }

    /** The hill as it stands on its ground: nothing below the foot. */
    private static double g(NestMassif.Layout m, double x, double z) {
        return Math.max(-RISE - 1, h(m, x, z));
    }

    /**
     * Share of the flank (8 by 8 windows, stepped 6 apart, wholly on the hill past the lip, off the breach) that one plane
     * fits within 0.3 blocks RMS: a hill of planar faces scores high. The massif of ticket "nest" scored up to 0.32.
     */
    private static double planarShare(NestMassif.Layout m) {
        int windows = 0, planar = 0;
        for (int x0 = -54; x0 < 54; x0 += 6)
            for (int z0 = -54; z0 < 54; z0 += 6) {
                // Not down the breach: the nest lays its scree spur, the way up, over that slope.
                if (NestMassif.angle(Math.atan2(z0 + 4, x0 + 4), NestMassif.NORTH) < P.breachHalfWidth()) continue;
                double[][] a = new double[3][4];
                int n = 0;
                double[] v = new double[64];
                boolean on = true;
                for (int x = x0; x < x0 + 8 && on; x++)
                    for (int z = z0; z < z0 + 8; z++) {
                        double y = g(m, x, z);
                        if (Math.hypot(x, z) < LIP + 2 || y <= -RISE + 0.5) {
                            on = false;
                            break;
                        }
                        double[] f = {1, x, z};
                        for (int i = 0; i < 3; i++) {
                            for (int j = 0; j < 3; j++) a[i][j] += f[i] * f[j];
                            a[i][3] += f[i] * y;
                        }
                        v[n++] = y;
                    }
                if (!on) continue;
                double[] c = solve(a);
                double sse = 0;
                int i = 0;
                for (int x = x0; x < x0 + 8; x++)
                    for (int z = z0; z < z0 + 8; z++) {
                        double e = v[i++] - (c[0] + c[1] * x + c[2] * z);
                        sse += e * e;
                    }
                windows++;
                if (Math.sqrt(sse / 64) < 0.3) planar++;
            }
        return windows == 0 ? 0 : planar / (double) windows;
    }

    private static double[] solve(double[][] a) {
        for (int i = 0; i < 3; i++) {
            int piv = i;
            for (int r = i + 1; r < 3; r++)
                if (Math.abs(a[r][i]) > Math.abs(a[piv][i])) piv = r;
            double[] t = a[i];
            a[i] = a[piv];
            a[piv] = t;
            for (int r = 0; r < 3; r++)
                if (r != i) {
                    double f = a[r][i] / a[i][i];
                    for (int c = i; c < 4; c++) a[r][c] -= f * a[i][c];
                }
        }
        return new double[] {a[0][3] / a[0][0], a[1][3] / a[1][1], a[2][3] / a[2][2]};
    }

    /** RMS residual of the best fit of two straight pieces to points (d, y): low for a straight slope with one knee. */
    private static double twoPieces(double[] d, double[] y, int n) {
        double best = sse(d, y, 0, n);
        for (int k = 3; k <= n - 3; k++) best = Math.min(best, sse(d, y, 0, k) + sse(d, y, k, n));
        return Math.sqrt(best / n);
    }

    private static double sse(double[] d, double[] y, int a, int b) {
        int n = b - a;
        if (n < 3) return 0;
        double mx = 0, my = 0;
        for (int i = a; i < b; i++) {
            mx += d[i] / n;
            my += y[i] / n;
        }
        double sxx = 0, sxy = 0;
        for (int i = a; i < b; i++) {
            sxx += (d[i] - mx) * (d[i] - mx);
            sxy += (d[i] - mx) * (y[i] - my);
        }
        double k = sxx == 0 ? 0 : sxy / sxx, r = 0;
        for (int i = a; i < b; i++) r += Math.pow(y[i] - (my + k * (d[i] - mx)), 2);
        return r;
    }

    /** Mean over 72 bearings of how far the slope from the lip to the foot strays from two straight pieces. */
    private static double radialBend(NestMassif.Layout m) {
        double sum = 0;
        int bearings = 0;
        for (int i = 0; i < 72; i++) {
            double a = i * Math.PI / 36, c = Math.cos(a), s = Math.sin(a);
            double[] d = new double[60], y = new double[60];
            int n = 0;
            for (double r = LIP + 1; r < 70 && n < 60; r++) {
                double v = g(m, c * r, s * r);
                if (v <= -RISE - 0.5) break;
                d[n] = r;
                y[n++] = v;
            }
            if (n < 5) continue;
            sum += twoPieces(d, y, n);
            bearings++;
        }
        return sum / bearings;
    }

    /**
     * The hill's outline ({@code grid}: its height on each column out to 60 blocks) seen from far off toward bearing
     * {@code t} (the highest point across each lateral block,
     * smoothed over five blocks): share of it, on the hill, that lies on a straight run (15 blocks a line fits within
     * half a block). A pyramid's outline is all straight runs.
     */
    private static double straightOutline(double[][] grid, double t) {
        int n = 121;
        double[] o = new double[n];
        java.util.Arrays.fill(o, -RISE - 1);
        double c = Math.cos(t), s = Math.sin(t);
        for (double v = -60; v <= 60; v += 0.5)
            for (int i = 0; i < n; i++) {
                double u = i - 60;
                int x = (int) Math.round(c * v - s * u), z = (int) Math.round(s * v + c * u);
                if (Math.abs(x) <= 60 && Math.abs(z) <= 60) o[i] = Math.max(o[i], grid[x + 60][z + 60]);
            }
        double[] sm = new double[n];
        for (int i = 0; i < n; i++) {
            double t2 = 0;
            int k = 0;
            for (int j = Math.max(0, i - 2); j <= Math.min(n - 1, i + 2); j++, k++) t2 += o[j];
            sm[i] = t2 / k;
        }
        int on = 0, straight = 0;
        double[] d = new double[15], y = new double[15];
        for (int i = 7; i < n - 7; i++) {
            if (sm[i] <= -RISE + 1) continue;
            on++;
            for (int j = 0; j < 15; j++) {
                d[j] = i - 7 + j;
                y[j] = sm[i - 7 + j];
            }
            double mx = i, my = 0, sxy = 0, sxx = 0;
            for (double w : y) my += w / 15;
            for (int j = 0; j < 15; j++) {
                sxx += (d[j] - mx) * (d[j] - mx);
                sxy += (d[j] - mx) * (y[j] - my);
            }
            double k = sxy / sxx, worst = 0;
            for (int j = 0; j < 15; j++) worst = Math.max(worst, Math.abs(y[j] - (my + k * (d[j] - mx))));
            if (worst < 0.5 && Math.abs(k) > 0.3) straight++;
        }
        return on == 0 ? 0 : straight / (double) on;
    }

    @Test
    void noFlankIsAPlane() {
        // Ticket "nest2": the flanks read as straight planar faces. The massif of ticket "nest" had up to a third of its
        // flank in planar windows (median 6%); with the relief the worst of 200 nests stays well under a tenth.
        double worst = 0, sum = 0;
        for (int k = 0; k < 200; k++) {
            double v = planarShare(probe(k));
            worst = Math.max(worst, v);
            sum += v / 200;
        }
        assertTrue(worst <= 0.12, "a nest's flank is " + worst + " planar windows");
        assertTrue(sum <= 0.03, "the nests' flanks are on average " + sum + " planar windows");
    }

    @Test
    void noSlopeIsStraightDownABearing() {
        // The slope from the lip to the foot strays from two straight pieces (a knee is allowed) by a block or so: the
        // massif of ticket "nest" kept within 0.52 to 0.81 blocks of them (straight slopes meeting at the crown's knee).
        for (int k = 0; k < 200; k++) {
            double v = radialBend(probe(k));
            assertTrue(v >= 0.72, "key " + k + ": its slopes stray only " + v + " blocks from straight");
        }
    }

    @Test
    void neverAPyramidFromAnyBearing() {
        // Walk round each of 200 nests (twelve bearings): from none of them may the outline be mostly straight runs. The
        // massif of ticket "nest" had up to 55% of its outline straight from its worst bearing (median 26%).
        double median;
        double[] worst = new double[200];
        for (int k = 0; k < 200; k++) {
            var m = probe(k);
            double[][] grid = new double[121][121];
            for (int x = -60; x <= 60; x++)
                for (int z = -60; z <= 60; z++) grid[x + 60][z + 60] = Math.hypot(x, z) < LIP ? -RISE - 1 : g(m, x, z);
            for (int b = 0; b < 12; b++) worst[k] = Math.max(worst[k], straightOutline(grid, b * Math.PI / 6 + 0.1));
            assertTrue(worst[k] <= 0.5, "key " + k + ": " + worst[k] + " of its outline is straight from one bearing");
        }
        java.util.Arrays.sort(worst);
        median = worst[100];
        assertTrue(median <= 0.22, "the median nest's worst outline is " + median + " straight");
    }

    @Test
    void aKnollStandsAcrossFromTheSubPeak() {
        var none = new NestMassif.Params(P.stretch(), P.lobes(), P.gentleSlope(), P.flankSlope(), P.cliffSlope(), P.cliffWidth(), P.skirtWidth(), P.skirtSkew(),
                P.peakHeight(), P.peakDistance(), P.peakSlope(), P.shoulders(), P.shoulderDrop(), P.shoulderDistance(), P.buttresses(), P.buttressHeight(),
                P.buttressWidth(), P.gullies(), P.gullyDepth(), P.tilt(), P.shelfShare(), P.breachHalfWidth(), P.shelfStep(),
                new NestMassif.Relief(4.0, 14, 3.5, 16, 1.8, 9, 0, 3.5, 22.0, 1.6, 0.45, 4.0, 2.5, 5.0));
        int raised = 0, n = 0;
        for (long key = 1; key <= 100; key++) {
            var m = NestMassif.layout(key * 7919, P);
            var bare = NestMassif.layout(key * 7919, none);
            assertEquals(P.relief().knolls(), m.knolls().length);
            for (var k : m.knolls()) {
                assertTrue(NestMassif.angle(k.bearing(), m.peak().bearing()) >= Math.PI / 2 - 0.3, "key " + key + ": the knoll stands beside the sub-peak");
                assertTrue(NestMassif.angle(k.bearing(), NestMassif.NORTH) >= P.breachHalfWidth(), "key " + key + ": the knoll is in the breach");
                // It stands out of the flank: the hill is higher there than it would be without it.
                n++;
                if (h(m, k.x(), k.z()) >= h(bare, k.x(), k.z()) + 1.5) raised++;
            }
        }
        assertTrue(raised >= n * 0.7, "only " + raised + " of " + n + " knolls stand out of their flank");
    }

    @Test
    void ledgesAreNeverLevelStripes() {
        // From the gentle side the shelves of ticket "nest" read as stripes: every ledge lay at a whole number of steps
        // below the top on every bearing. Find, on each shelved bearing round a circle 30 out, the level of the ledge
        // between 6 and 12 below the top (where the stepped height is flattest) and measure how far those levels spread
        // (modulo a step): zero for level stripes, half a block and more once the ledges wander.
        double step = P.shelfStep();
        for (long key = 1; key <= 40; key++) {
            var m = NestMassif.layout(key * 7919, P);
            double sc = 0, ss = 0;
            int n = 0;
            for (int i = 0; i < 360; i += 2) {
                double a = i * Math.PI / 180, x = Math.cos(a) * 30, z = Math.sin(a) * 30;
                if (NestMassif.shelves(m, a, x, z, -9.2) == -9.2) continue;
                double flattest = Double.MAX_VALUE, level = 0;
                for (double v = -6; v > -12; v -= 0.05) {
                    double o = NestMassif.shelves(m, a, x, z, v), d = Math.abs(o - NestMassif.shelves(m, a, x, z, v - 0.05));
                    if (d < flattest) {
                        flattest = d;
                        level = o;
                    }
                }
                sc += Math.cos(level / step * Math.PI * 2);
                ss += Math.sin(level / step * Math.PI * 2);
                n++;
            }
            if (n < 10) continue;
            double spread = Math.sqrt(-2 * Math.log(Math.max(1e-9, Math.hypot(sc, ss) / n))) * step / (2 * Math.PI);
            assertTrue(spread >= 0.25, "key " + key + ": its ledges lie level, spread only " + spread);
        }
    }
}
