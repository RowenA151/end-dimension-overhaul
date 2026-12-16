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
     * The pillars, leaving an arc of {@code gapDegrees} open toward the Eyrie centre (north of the perch, -z), where the
     * Eyrie Spire stands and its broken bridge points at the perch. With no gap the ring starts at a random angle.
     */
    public static List<Pillar> pillars(long seed, CellPos cell, int count, int ring, double gapDegrees) {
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
        List<Pillar> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double a = gap > 0 ? start + span * (i + 0.5) / count : start + span * i / count;
            int h = heights.get(i);
            int radius = 2 + (h - 22) / 9; // taller pillars are thicker, like vanilla's
            out.add(new Pillar((int) Math.round(Math.cos(a) * ring), (int) Math.round(Math.sin(a) * ring), radius, h, h <= 25));
        }
        return out;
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
