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
            assertTrue(max / min >= 1.6, "key " + key + ": footprint " + min + " to " + max + " is too round");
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
        var flat = new NestMassif.Params(0, 0, 1, 1, 1, 0, 1, 0, 0, 17, 1, 0, 6, 25, 0, 0, 3, 0, 0, 0, 0, 0.7, 3);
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
        var big = new NestMassif.Params(0.6, 0.5, 0.3, 0.3, 6.0, 1.5, 2.0, 1.5, 12.0, 12.0, 0.5, 4, 1.0, 14.0, 12, 8.0, 8.0, 0, 0.0, 8.0, 0.0, 0.2, 3);
        for (var p : new NestMassif.Params[] {P, big})
            for (long key = 0; key < 40; key++) {
                var m = NestMassif.layout(key * 0x9E3779B97F4A7C15L + 3, p);
                for (int x = -60; x <= 60; x++)
                    for (int z = -60; z <= 60; z++)
                        assertTrue(h(m, x, z) <= NestMassif.maxHeight(p) + 1e-9, "key " + key + " stands over its cap at " + x + "," + z);
            }
    }
}
