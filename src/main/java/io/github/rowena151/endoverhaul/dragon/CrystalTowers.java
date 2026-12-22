package io.github.rowena151.endoverhaul.dragon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * The crystal towers (Rowen, Dec 20: "give the crystals ladders and make them tiny structures"; picks 22:39Z: all three
 * variants, climbed by ladder or stair rather than scaffold). Each pillar is one of three small climbable towers; this is
 * the pure layout (no Minecraft types) the pillar piece builds from:
 * <ul>
 * <li>{@link Kind#CAGED_LADDER} A, the standard: a gravity crystal's beam and a ladder up the face toward the perch, the
 * crystal in a cage with one doorway, so it has to be climbed to (not shot from the ground).</li>
 * <li>{@link Kind#RUINED_STAIR} B: rune-banded and broken at the top, a stair spiralling round it with two steps
 * missing, the crystal open on its ledge (the easy one: it can still be shot).</li>
 * <li>{@link Kind#WATCHTOWER} C, the keystone: a beam and ladder to a guarded balcony halfway, a second pair on the far
 * side from there, a cage at the top.</li>
 * </ul>
 * Every kind has a gravity crystal at its foot whose beam carries you up (Rowen, 2026-12-22); ladder or stair is the
 * slow way, for when a crystal is mined or a rider would rather climb.
 */
public final class CrystalTowers {
    private CrystalTowers() {}

    public enum Kind {
        CAGED_LADDER, RUINED_STAIR, WATCHTOWER;

        public static Kind byId(int id) {
            Kind[] all = values();
            return id >= 0 && id < all.length ? all[id] : CAGED_LADDER;
        }
    }

    /**
     * Each pillar's tower: the {@code keystones} tallest are watchtowers, then about {@code ruinedShare} of the rest are
     * ruined stair pillars, the others caged ladder spires. Fixed per seed and cell.
     */
    public static List<Kind> kinds(long seed, long cellKey, int[] heights, int keystones, double ruinedShare) {
        int n = heights.length;
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;
        java.util.Arrays.sort(order, Comparator.comparingInt((Integer i) -> -heights[i]).thenComparingInt(i -> i));
        Kind[] out = new Kind[n];
        for (int k = 0; k < n; k++) out[order[k]] = k < keystones ? Kind.WATCHTOWER : null;
        java.util.SplittableRandom r = new java.util.SplittableRandom(seed * 0x9E3779B97F4A7C15L ^ cellKey * 0x2545F4914F6CDD1DL ^ 0x7A3C5L);
        for (int i = 0; i < n; i++) {
            double roll = r.nextDouble();
            if (out[i] == null) out[i] = roll < ruinedShare ? Kind.RUINED_STAIR : Kind.CAGED_LADDER;
        }
        return List.of(out);
    }

    /**
     * The face of a pillar at offset (dx, dz) from the perch that looks back toward it, as a unit step {x, z} along the
     * stronger axis: its ladder goes there, so climbers face the fight.
     */
    public static int[] faceTowardPerch(int dx, int dz) {
        if (dx == 0 && dz == 0) return new int[] {1, 0};
        if (Math.abs(dx) >= Math.abs(dz)) return new int[] {dx > 0 ? -1 : 1, 0};
        return new int[] {0, dz > 0 ? -1 : 1};
    }

    /** Whether column (x, z) off the axis is in a shaft of radius r (as the pillar piece builds it). */
    public static boolean inShaft(int x, int z, int r) {
        return x * x + z * z <= r * r + 1;
    }

    /**
     * The ring of columns just outside a shaft of radius r (where its collar and a spiral stair stand), in turning order
     * (counter-clockwise seen from above, +x toward +z) starting from the column on {@code face}.
     */
    public static List<int[]> ring(int r, int[] face) {
        List<int[]> cells = new ArrayList<>();
        for (int x = -r - 1; x <= r + 1; x++)
            for (int z = -r - 1; z <= r + 1; z++) {
                int d2 = x * x + z * z;
                if (d2 > r * r + 1 && d2 <= (r + 1) * (r + 1) + 1) cells.add(new int[] {x, z});
            }
        double start = Math.atan2(face[1], face[0]);
        cells.sort(Comparator.comparingDouble(c -> Math.floorMod((long) Math.round((Math.atan2(c[1], c[0]) - start) * 1.0E6),
                (long) Math.round(2 * Math.PI * 1.0E6))));
        return cells;
    }

    /**
     * A ruined pillar's spiral stair: steps round the ring from the column on {@code face}, rising one block a step from
     * {@code fromY} until a step stands at {@code topY} (the shaft's top block, so the last step leads onto the ledge).
     * Up to two steps (picked by {@code seed}, never the first three or last three) are missing: the stair does not rise
     * across a gap, so each is a one-block hop, and never at a corner of the shaft, which would be in the hop's way. Each step is {x, y, z, dirX, dirZ}: dir is the way the stair climbs.
     */
    public static List<int[]> spiral(int r, int[] face, int fromY, int topY, long seed) {
        List<int[]> ring = ring(r, face);
        int n = ring.size();
        int rise = topY - fromY + 1;
        List<int[]> out = new ArrayList<>();
        if (rise <= 0 || n == 0) return out;
        int total = rise + 2;
        java.util.Set<Integer> gaps = new java.util.HashSet<>();
        Random rnd = new Random(seed);
        if (total > 8) {
            List<Integer> open = new ArrayList<>();
            for (int g = 3; g < total - 3; g++) if (hops(ring.get((g - 1) % n), ring.get((g + 1) % n), r)) open.add(g);
            java.util.Collections.shuffle(open, rnd);
            for (int g : open) if (gaps.size() < 2 && !gaps.contains(g - 1) && !gaps.contains(g + 1)) gaps.add(g);
        }
        int y = fromY;
        for (int k = 0; k < total && y <= topY; k++) {
            int[] c = ring.get(k % n), next = ring.get((k + 1) % n);
            if (gaps.contains(k)) continue; // missing: no step, and no rise
            int dx = Integer.signum(next[0] - c[0]), dz = Integer.signum(next[1] - c[1]);
            if (dx != 0 && dz != 0) {
                // a diagonal step climbs toward whichever way the ring turns most here
                if (Math.abs(next[0] - c[0]) >= Math.abs(next[1] - c[1])) dz = 0;
                else dx = 0;
            }
            out.add(new int[] {c[0], y, c[1], dx, dz});
            y++;
        }
        return out;
    }

    /** Whether a player hops straight from the middle of column {@code a} to that of {@code b} without touching the shaft. */
    static boolean hops(int[] a, int[] b, int r) {
        for (double t = 0; t <= 1; t += 0.05)
            for (int k = 0; k < 4; k++)
                if (inShaft((int) Math.floor(a[0] + 0.5 + (b[0] - a[0]) * t + (k < 2 ? 0.3 : -0.3)), (int) Math.floor(a[1] + 0.5 + (b[1] - a[1]) * t + (k % 2 == 0 ? 0.3 : -0.3)), r)) return false;
        return true;
    }

    /** The two balcony guard spots (columns on the walkway at the watchtower's sides, square to its ladder face). */
    public static int[][] guardSpots(int r, int[] face) {
        int px = -face[1], pz = face[0];
        return new int[][] {{px * (r + 1), pz * (r + 1)}, {-px * (r + 1), -pz * (r + 1)}};
    }

    /** How far out from the shaft's rim a tower's gravity crystal stands: its beam then clears the collar and the landing. */
    public static final int LIFT_OUT = 5;
    /** The landing reaches this far out from the shaft's rim, just short of the beam. */
    public static final int LANDING_OUT = 2;

    /**
     * How long a beam must be, in steps of {@code step} blocks, to carry a rider from a crystal at {@code crystalY} to a
     * landing they stand on at {@code feetY}: the longest that ends no more than a block over it (the rider coasts on a few
     * blocks past the end, then drifts down). 0 when there is nothing to climb, or when {@code maxSteps} falls more than
     * {@code coast} blocks short.
     */
    public static int beamSteps(int crystalY, int feetY, int step, int maxSteps, int coast) {
        int rise = feetY + 1 - crystalY;
        if (rise < step) return 0;
        int n = Math.min(maxSteps, rise / step);
        return feetY - (crystalY + n * step) > coast ? 0 : n;
    }
}
