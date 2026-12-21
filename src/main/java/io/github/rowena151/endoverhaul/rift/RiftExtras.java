package io.github.rowena151.endoverhaul.rift;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The extra Rift Gates a satellite sends out (V1-F): each satellite island may hold 1 to 4 lit gates besides its own
 * chained one, each a pair whose near half stands on a waystone just outside the satellite's arrival room and whose far
 * half stands at a small structure further out from the Eyrie (more than one node from the dragon): a shrine or a
 * short crypt, alternating, or, for the farthest now and then (even a lone one), the nearest of the
 * {@code #endoverhaul:rift_gate_targets} structures (the Keeper's dungeon), or, where the farthest is no Keeper's, now
 * and then the rim of a First well out past the domain's edge (a Well gate, w5: the way out of the domain). The first is
 * likeliest and each further one rarer and further out.
 *
 * <p>Everything is a pure function of the world seed, the lattice and a land test, so world generation (on any thread),
 * the sky and the registry all agree on where every gate is without saving anything. No Minecraft types.
 */
public final class RiftExtras {
    private RiftExtras() {}

    /** Most extra gates on one satellite. */
    public static final int MAX = 4;
    /** Directions round the satellite's room a waystone may stand at (each 45 degrees). */
    public static final int SECTORS = 8;

    public enum Kind {
        /** A small shrine on the surface. */
        SHRINE,
        /** A short crypt cut into the island. */
        CRYPT,
        /** No structure of its own: the far half is set at the nearest {@code rift_gate_targets} structure when first used. */
        TARGET,
        /**
         * No structure of its own: the far half is set on the rim of the standing First well nearest its planned far
         * point (out past the domain's edge) when first used.
         */
        WELL,
        /**
         * A repeatable dungeon island of its own far out (change plan, Dec 21: "every satellite portal offshoot takes you to
         * a dungeon", further away than the old shrines): an arena with a Trial Core, a Trial Vault and the gate home.
         */
        DUNGEON;

        /** Whether the far half has no structure of its own and is set when the gate is first used (a Keeper's or a well's). */
        public boolean setOnUse() {
            return this == TARGET || this == WELL;
        }
    }

    /**
     * The planner's numbers (config {@code riftExtras.*}).
     *
     * @param chances      chance of the 1st, 2nd, 3rd and 4th extra gate (each needs the one before it)
     * @param distance     End blocks from the satellite to the first gate's far half
     * @param step         End blocks further out for each gate after the first
     * @param spread       how far (radians, either way) a far half may stray from straight out from the Eyrie
     * @param targetChance chance a satellite's farthest gate (its only one included) leads to a {@code rift_gate_targets}
     *                     structure instead
     * @param ring         End blocks from the satellite's centre to its waystones
     * @param clearance    a far half keeps at least this far (End blocks) from any satellite's or Eyrie's point
     * @param tries        sites tried for each far half (for island ground; with none, it hangs over the void)
     * @param targetBeyond Overworld blocks past the domain's edge a target gate's search starts (the Keeper's dungeons lie out there)
     * @param wellChance   chance a satellite whose farthest gate is not a Keeper's makes that one a Well gate
     * @param wellBeyond   Overworld blocks past the domain's edge a Well gate's planned far point lies (its well is looked for round it)
     * @param dungeons     whether the gates that would lead to a shrine or crypt lead to a dungeon island instead
     */
    public record Settings(double[] chances, int distance, int step, double spread, double targetChance, int ring, int clearance, int tries, int targetBeyond,
            double wellChance, int wellBeyond, boolean dungeons) {
        public static final Settings DEFAULT = new Settings(new double[] {1.0, 0.55, 0.3, 0.15}, 1000, 160, 0.8, 0.35, 15, 96, 24, 96, 0.5, 40, true);

        /** The shrine-and-crypt planner (before the dungeons): no dungeon islands. */
        public Settings(double[] chances, int distance, int step, double spread, double targetChance, int ring, int clearance, int tries) {
            this(chances, distance, step, spread, targetChance, ring, clearance, tries, 96, 0.5, 40, false);
        }

        public Settings(double[] chances, int distance, int step, double spread, double targetChance, int ring, int clearance, int tries, int targetBeyond,
                double wellChance, int wellBeyond) {
            this(chances, distance, step, spread, targetChance, ring, clearance, tries, targetBeyond, wellChance, wellBeyond, false);
        }
    }

    /** Whether there is island ground (thick enough to build on) at End block (x, z). */
    @FunctionalInterface
    public interface Land {
        boolean at(int x, int z);
    }

    /** Whether End block (x, z) is clear of other world structures a far half must not land on (First wells). */
    @FunctionalInterface
    public interface Clear {
        boolean at(int x, int z);
    }

    /**
     * One extra gate: satellite {@code sat}'s {@code n}th (1-based), its kind, its waystone's End x, z (near half, side 0)
     * and its far half's End x, z (side 1; for a {@link Kind#TARGET}, where the search for its structure starts; for a
     * {@link Kind#WELL}, the point whose nearest standing well it goes to).
     */
    public record Extra(Satellite sat, int n, Kind kind, int nearX, int nearZ, int farX, int farZ) {
        public String ref() {
            return RiftExtras.ref(sat, n);
        }

        public UUID pair(long seed) {
            return pairId(seed, sat, n);
        }

        /** End x, z of the half on {@code side}. */
        public int[] half(int side) {
            return side == 0 ? new int[] {nearX, nearZ} : new int[] {farX, farZ};
        }
    }

    public static UUID pairId(long seed, Satellite s, int n) {
        return UUID.nameUUIDFromBytes(("endoverhaul:extra:" + seed + ":" + s.cell().i() + ":" + s.cell().j() + ":" + s.index() + ":" + n)
                .getBytes(StandardCharsets.UTF_8));
    }

    /** "i,j,k,n": the satellite's cell and index and the gate's number. */
    public static String ref(Satellite s, int n) {
        return s.cell().i() + "," + s.cell().j() + "," + s.index() + "," + n;
    }

    /** The satellite a ref names, or null if it does not parse or names none. */
    public static Satellite satellite(ClusterLattice l, String ref) {
        try {
            String[] p = ref.split(",");
            Cluster c = l.cluster(Integer.parseInt(p[0]), Integer.parseInt(p[1]));
            int k = Integer.parseInt(p[2]);
            return k >= 0 && k < c.satellites().size() ? c.satellites().get(k) : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** The gate number in a ref, or -1. */
    public static int number(String ref) {
        try {
            return Integer.parseInt(ref.split(",")[3]);
        } catch (RuntimeException e) {
            return -1;
        }
    }

    /** The extra gate a ref names, or null if it does not parse or the plan has no such gate. */
    public static Extra fromRef(ClusterLattice l, String ref, Settings st, Land land, Clear clear) {
        Satellite s = satellite(l, ref);
        int n = number(ref);
        if (s == null) return null;
        for (Extra x : plan(l, s, st, land, clear)) if (x.n() == n) return x;
        return null;
    }

    /**
     * Satellite {@code s}'s extra gates, nearest first; none where {@code land} finds no ground at the satellite's own
     * point. The count is rolled first (each further gate needs the one
     * before it and its own chance); a gate whose far half finds no ground in {@code tries} sites is left out, and the
     * ones after it keep their numbers.
     */
    public static List<Extra> plan(ClusterLattice l, Satellite s, Settings st, Land land, Clear clear) {
        List<Extra> out = new ArrayList<>();
        long seed = mix(mix(l.seed() ^ 0x5EED_E47A_6A7EL, s.cell().key()), s.index());
        int count = 0;
        for (int i = 0; i < Math.min(MAX, st.chances().length); i++) {
            if (unit(seed, 100 + i) >= st.chances()[i]) break;
            count++;
        }
        if (count == 0) return out;
        int e = l.settings().endScale();
        Cluster c = l.cluster(s.cell());
        double sx = (double) s.x() * e, sz = (double) s.z() * e;
        // No ground at the satellite's own point: its arrival room (and so every waystone) may not generate, so it sends
        // out no gates at all (never a far half with no waystone, nor a star for one).
        if (!land.at(s.x() * e, s.z() * e)) return out;
        double out0 = Math.atan2(s.z() - c.centerZ(), s.x() - c.centerX());
        boolean crypt = unit(seed, 7) < 0.5; // which of the two the first one is; they alternate from there
        // The farthest gate, a lone one included, may lead to a Keeper (gates-say-what-they-are, 2026-12-19: about a third of
        // satellites, so the Trial Key's route is common enough to find).
        boolean target = unit(seed, 8) < st.targetChance();
        // Else, now and then, the farthest leads out to a First well past the domain's edge (w5: the way out of the domain).
        boolean well = !target && unit(seed, 9) < st.wellChance();
        boolean[] used = new boolean[SECTORS];
        for (int n = 1; n <= count; n++) {
            Kind kind = n == count && target ? Kind.TARGET : n == count && well ? Kind.WELL
                    : st.dungeons() ? Kind.DUNGEON : ((n % 2 == 1) == crypt ? Kind.CRYPT : Kind.SHRINE);
            int fx = 0, fz = 0;
            if (kind.setOnUse()) {
                // Only where its search starts (it needs no ground of its own): out past the domain's edge, where the
                // Keeper's dungeons and the First's wells lie, along the satellite's bearing.
                double a = out0 + (unit(mix(seed, n * 1000L), 1) * 2 - 1) * st.spread() * 0.5;
                double d = (c.domainRadius() + (kind == Kind.TARGET ? st.targetBeyond() : st.wellBeyond())) * (double) e;
                fx = (int) Math.floor(c.centerX() * (double) e + Math.cos(a) * d);
                fz = (int) Math.floor(c.centerZ() * (double) e + Math.sin(a) * d);
            } else {
                // The first site with island ground; with none, the first clear one (its shrine hangs over the void).
                boolean found = false, fallback = false;
                int bx = 0, bz = 0;
                for (int t = 0; t < Math.max(1, st.tries()) && !found; t++) {
                    long h = mix(seed, n * 1000L + t);
                    double a = out0 + (unit(h, 1) * 2 - 1) * st.spread();
                    double d = st.distance() + (n - 1) * (double) st.step() + (unit(h, 2) - 0.5) * st.step() * 0.5;
                    fx = (int) Math.floor(sx + Math.cos(a) * d);
                    fz = (int) Math.floor(sz + Math.sin(a) * d);
                    if (!clear.at(fx, fz) || !clearOfPoints(l, fx, fz, st.clearance())) continue;
                    if (!fallback) {
                        fallback = true;
                        bx = fx;
                        bz = fz;
                    }
                    found = land.at(fx, fz);
                }
                if (!found && !fallback) continue;
                if (!found) {
                    fx = bx;
                    fz = bz;
                }
            }
            // The waystone stands on the side of the room facing where it leads, in a free sector.
            double toFar = Math.atan2(fz - sz, fx - sx);
            int want = Math.floorMod((int) Math.round(toFar / (Math.PI * 2 / SECTORS)), SECTORS), sector = want;
            for (int k = 0; k < SECTORS; k++) {
                int cand = Math.floorMod(want + ((k + 1) / 2) * (k % 2 == 1 ? 1 : -1), SECTORS);
                if (!used[cand]) {
                    sector = cand;
                    break;
                }
            }
            used[sector] = true;
            double na = sector * Math.PI * 2 / SECTORS;
            int nx = (int) Math.floor(sx + Math.round(Math.cos(na) * st.ring())), nz = (int) Math.floor(sz + Math.round(Math.sin(na) * st.ring()));
            out.add(new Extra(s, n, kind, nx, nz, fx, fz));
        }
        return out;
    }

    /** Whether End (x, z) keeps {@code clearance} blocks from every lattice point (Eyries and satellites) near it. */
    static boolean clearOfPoints(ClusterLattice l, int x, int z, int clearance) {
        int e = l.settings().endScale();
        Satellite near = l.nearestSatellite(x / (double) e, z / (double) e);
        if (near != null && Math.hypot(near.x() * (double) e - x, near.z() * (double) e - z) < clearance) return false;
        Cluster c = l.nearestCluster(x / (double) e, z / (double) e);
        return Math.hypot(c.centerX() * (double) e - x, c.centerZ() * (double) e - z) >= clearance * 3;
    }

    static long mix(long a, long b) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ (h >>> 29);
    }

    static double unit(long seed, int k) {
        long h = seed + k * 0x94D049BB133111EBL;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }
}
