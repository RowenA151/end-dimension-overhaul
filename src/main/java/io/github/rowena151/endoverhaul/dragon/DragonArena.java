package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Where a cluster's fight happens, in End blocks: the perch the dragon lands on (south of the Eyrie center, clear of the
 * arrival room and its ring of Rift Gate halves) and the ring of crystal pillars around it. Pure, so it unit tests.
 */
public final class DragonArena {
    private DragonArena() {}

    /** One pillar: offset from the perch, radius, height of its top above the perch floor, and whether it is caged. */
    public record Pillar(int dx, int dz, int radius, int height, boolean caged) {}

    /** End x, z of the perch of cluster {@code c}. */
    public static int[] perch(Cluster c, int endScale, int offset) {
        return new int[] {c.centerX() * endScale, c.centerZ() * endScale + offset};
    }

    /** The cluster's pillars, fixed per world seed and cell. Heights run 22 to 22 + 3 × (count − 1), shuffled. */
    public static List<Pillar> pillars(long seed, CellPos cell, int count, int ring) {
        return pillars(seed, cell, count, ring, 0.0);
    }

    /**
     * The pillars on an exact ring, leaving an arc of {@code gapDegrees} open toward the Eyrie centre (north of the
     * perch, -z), where the Eyrie Spire stands and its broken bridge points at the perch. With no gap the ring starts at
     * a random angle.
     */
    public static List<Pillar> pillars(long seed, CellPos cell, int count, int ring, double gapDegrees) {
        return pillars(seed, cell, count, ring, ring, gapDegrees, (dx, dz, radius) -> true);
    }

    /** Whether a pillar of {@code radius} may stand at (dx, dz) from the perch: on land, off every other structure. */
    @FunctionalInterface
    public interface Site {
        boolean ok(int dx, int dz, int radius);
    }

    /** Tries per pillar to find a site near its own spot before it searches the whole span. */
    private static final int TRIES = 24;

    /**
     * The pillars scattered loosely round the perch (Rowen, 2026-12-17: "way more random and up to at most 5x further"):
     * each its own distance in {@code [ringMin, ringMax]} (nearer ones likelier), its angle jittered off an even share of
     * the ring (outside the {@code gapDegrees} arc toward the Eyrie centre), its height one of 22 to 22 + 3 × (count − 1).
     * A pillar whose spot {@code site} refuses (void, another structure) is walked inward and sideways until one is
     * accepted, then searched for across the whole span; one with no site anywhere is left out. No two pillars touch.
     * Fixed per seed and cell (and the site test). With {@code ringMin == ringMax}
     * and an always-true site the pillars keep to that ring.
     */
    public static List<Pillar> pillars(long seed, CellPos cell, int count, int ringMin, int ringMax, double gapDegrees, Site site) {
        Random r = new Random(seed ^ (cell.key() * 0x9E3779B97F4A7C15L) ^ 0x5DEECE66DL);
        List<Integer> heights = new ArrayList<>();
        for (int i = 0; i < count; i++) heights.add(22 + 3 * i);
        java.util.Collections.shuffle(heights, r);
        double gap = Math.toRadians(Math.max(0.0, Math.min(180.0, gapDegrees)));
        double start = r.nextDouble() * Math.PI * 2;
        double span = Math.PI * 2;
        if (gap > 0) {
            span = Math.PI * 2 - gap;
            start = -Math.PI / 2 + gap / 2; // -z is angle -pi/2 (cos -> x, sin -> z)
        }
        int lo = Math.max(1, Math.min(ringMin, ringMax)), hi = Math.max(ringMin, ringMax);
        double share = span / Math.max(1, count);
        List<Pillar> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int h = heights.get(i);
            int radius = 2 + (h - 22) / 9; // taller pillars are thicker, like vanilla's
            // The pillar's own draws come first, whatever its tries need, so one refusal never reshuffles the rest.
            double jitter = (r.nextDouble() - 0.5) * 0.6, reach = Math.pow(r.nextDouble(), 1.6), wobble = r.nextDouble();
            double a0 = gap > 0 ? start + share * (i + 0.5 + jitter) : start + share * (i + jitter);
            double d0 = lo + (hi - lo) * reach;
            Pillar chosen = null;
            for (int t = 0; t < TRIES && chosen == null; t++) {
                // Walk in toward the near edge of the ring, swinging a little either side, a step at a time.
                double d = d0 - (d0 - lo) * t / (TRIES - 1.0);
                double swing = t == 0 ? 0 : (t % 2 == 0 ? 1 : -1) * ((t + 1) / 2) * share * 0.06 * (0.5 + wobble);
                double a = clampAngle(a0 + swing, start, span, gap > 0, share);
                Pillar p = new Pillar((int) Math.round(Math.cos(a) * d), (int) Math.round(Math.sin(a) * d), radius, h, h <= 25);
                if (apart(p, out) && site.ok(p.dx(), p.dz(), radius)) chosen = p;
            }
            // Nowhere near its own spot: search the whole open span, near to far, before giving the pillar up.
            for (int k = 0; chosen == null && k < 8; k++) {
                double d = lo + (hi - lo) * k / 7.0;
                for (int j = 0; chosen == null && j < 36; j++) {
                    double a = clampAngle(start + span * (j + 0.5) / 36, start, span, gap > 0, share);
                    Pillar p = new Pillar((int) Math.round(Math.cos(a) * d), (int) Math.round(Math.sin(a) * d), radius, h, h <= 25);
                    if (apart(p, out) && site.ok(p.dx(), p.dz(), radius)) chosen = p;
                }
            }
            // A pillar with no site at all is left out (never set over the void or on another structure).
            if (chosen != null) out.add(chosen);
        }
        return out;
    }

    /** Keeps an angle inside the ring's open span (half a share in from a gap's edges). */
    private static double clampAngle(double a, double start, double span, boolean gapped, double share) {
        if (!gapped) return a;
        double margin = Math.min(share * 0.25, span / 2);
        return Math.max(start + margin, Math.min(start + span - margin, a));
    }

    /** Whether {@code p} stands clear of every pillar already placed (room for its gravity lift between, see CrystalTowers.LIFT_OUT). */
    private static boolean apart(Pillar p, List<Pillar> placed) {
        for (Pillar q : placed)
            if (Math.hypot(p.dx() - q.dx(), p.dz() - q.dz()) <= p.radius() + q.radius() + 9) return false;
        return true;
    }

    /**
     * Ticks between storm strikes over the Roost: {@code calm} while every crystal stands, {@code wild} once all have
     * fallen, sliding between the two as they fall.
     */
    public static int stormInterval(int crystals, int count, int calm, int wild) {
        if (count <= 0) return wild;
        double t = Math.max(0, Math.min(count, crystals)) / (double) count;
        return (int) Math.round(wild + (calm - wild) * t);
    }

    /** Whether End block (x, z) is within {@code radius} of the perch at (px, pz). */
    public static boolean inRoost(double x, double z, int px, int pz, int radius) {
        double dx = x - px, dz = z - pz;
        return dx * dx + dz * dz <= (double) radius * radius;
    }
}
