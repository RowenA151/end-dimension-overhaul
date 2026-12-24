package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.KelpBellConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the Void Kelp Forest's Bells hang (Dec 21): at most one per {@code kelpBell.cell} square, under the square's
 * biggest Kelp Forest island of at least {@code kelpBell.minRadius}. The island is found from the island-height field:
 * the biggest radius it reports, and the middle of that island's plateau. Seed and lattice maths only (thread safe,
 * cached per square), so world gen and the Drifter spawner agree. Also says which columns are in the ring, in the
 * hollow, or in a deep-tendril patch, and draws each column's tendril from a hash of its own (order free).
 */
public final class KelpBells {
    private KelpBells() {}

    /** A Bell: its island's middle (End blocks) and radius. */
    public record Bell(double x, double z, double radius) {
        /** Distance from the middle as a share of the radius. */
        public double rel(double px, double pz) {
            double dx = px - x, dz = pz - z;
            return Math.sqrt(dx * dx + dz * dz) / radius;
        }
    }

    static final int STEP = 4;
    private static final long SALT = 0x3C6EF372FE94F82BL;

    private record Key(long seed, int ci, int cj, int cell, int minR) {}

    private static final ConcurrentHashMap<Key, Optional<Bell>> CACHE = new ConcurrentHashMap<>();

    /** Forgets what is cached ({@link WorldGenCaches}). */
    static void clearCaches() {
        CACHE.clear();
    }

    static long mix(long h) {
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        return h ^ h >>> 33;
    }

    /** A uniform 0..1 of the seed, column and salt. */
    static double unit(long seed, int x, int z, long salt) {
        return (mix(seed ^ salt ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL) >>> 11) * 0x1.0p-53;
    }

    /** The Bell of square (ci, cj), if it has one. */
    public static Optional<Bell> bell(ClusterLattice l, int ci, int cj) {
        int cell = KelpBellConfig.cell(), minR = KelpBellConfig.minRadius();
        if (CACHE.size() > 16384) CACHE.clear();
        return CACHE.computeIfAbsent(new Key(l.seed(), ci, cj, cell, minR), k -> find(l, ci, cj, cell, minR));
    }

    /** The Bells whose ring may reach End column (x, z) (its square and the squares round it). */
    public static List<Bell> near(ClusterLattice l, int x, int z) {
        int cell = KelpBellConfig.cell(), ci = Math.floorDiv(x, cell), cj = Math.floorDiv(z, cell);
        List<Bell> out = new ArrayList<>(2);
        for (int a = -1; a <= 1; a++)
            for (int b = -1; b <= 1; b++)
                bell(l, ci + a, cj + b).ifPresent(bl -> {
                    if (bl.rel(x, z) <= KelpBellConfig.ringOuter() + 0.3) out.add(bl);
                });
        return out;
    }

    /** The Bell whose hollow or ring holds column (x, z), if any, as its {@code rel}. */
    public static Optional<Bell> at(ClusterLattice l, int x, int z) {
        for (Bell b : near(l, x, z)) if (b.rel(x + 0.5, z + 0.5) <= KelpBellConfig.ringOuter()) return Optional.of(b);
        return Optional.empty();
    }

    private static Optional<Bell> find(ClusterLattice l, int ci, int cj, int cell, int minR) {
        int x0 = ci * cell, z0 = cj * cell;
        double[] r = new double[1];
        double best = 0;
        // first the biggest island in the square (by its reported radius), then the middle of its plateau
        List<int[]> plateau = new ArrayList<>();
        for (int x = x0 + STEP / 2; x < x0 + cell; x += STEP)
            for (int z = z0 + STEP / 2; z < z0 + cell; z += STEP) {
                r[0] = 0;
                float h = ClusterIslandsDensity.height(l, x, z, r);
                if (h < KelpBellConfig.minIslandHeight() || r[0] < minR || r[0] < best - 1e-6) continue;
                if (r[0] > best + 1e-6) {
                    if (EndBiomes.zone(l, x, z) != EndZones.Zone.DEEP) continue;
                    best = r[0];
                    plateau.clear();
                }
                plateau.add(new int[] {x, z});
            }
        if (plateau.isEmpty()) return Optional.empty();
        double sx = 0, sz = 0;
        for (int[] p : plateau) {
            sx += p[0];
            sz += p[1];
        }
        double mx = sx / plateau.size(), mz = sz / plateau.size();
        if (EndBiomes.zone(l, mx, mz) != EndZones.Zone.DEEP) return Optional.empty();
        return Optional.of(new Bell(mx, mz, best));
    }

    /**
     * The tendril a Bell hangs from column (x, z): its length (0: none) and whether it is a ring tendril (long) or a
     * short one in the hollow; -1 when the column is outside every Bell (the forest's ordinary curtain).
     */
    public static int length(long seed, Bell b, int x, int z) {
        double rel = b.rel(x + 0.5, z + 0.5);
        if (rel > KelpBellConfig.ringOuter()) return -1;
        double u = unit(seed, x, z, SALT), v = unit(seed, x, z, SALT + 1);
        if (rel >= KelpBellConfig.ringInner()) {
            if (u >= KelpBellConfig.ringShare()) return 0;
            return KelpBellConfig.ringMin() + (int) (v * (KelpBellConfig.ringMax() - KelpBellConfig.ringMin() + 1));
        }
        if (u >= KelpBellConfig.innerShare()) return 0;
        return KelpBellConfig.innerMin() + (int) (v * (KelpBellConfig.innerMax() - KelpBellConfig.innerMin() + 1));
    }

    /** Whether End column (x, z) lies in a deep-tendril patch, anywhere in the Kelp Forest (Dec 21: no distance from a domain). */
    public static boolean deepPatch(ClusterLattice l, int x, int z) {
        double cover = KelpBellConfig.deepCover();
        if (cover <= 0) return false;
        return io.github.rowena151.endoverhaul.ground.GroundMath.patchRank(l.seed() ^ SALT, x, z, 48) >= 1 - cover;
    }

    /** The length of a deep tendril at (x, z) in a deep patch (0: this column runs the usual length). */
    public static int deepLength(long seed, int x, int z) {
        if (unit(seed, x, z, SALT + 2) >= KelpBellConfig.deepChance()) return 0;
        return KelpBellConfig.deepMin() + (int) (unit(seed, x, z, SALT + 3) * (KelpBellConfig.deepMax() - KelpBellConfig.deepMin() + 1));
    }
}
