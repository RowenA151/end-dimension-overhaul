package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.lang.ref.WeakReference;
import java.util.Arrays;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * {@code endoverhaul:worn_shore}, added to the End's island density inside its slides: every island's height lowered
 * a little by a noise that goes block by block. The islands are worked out on a grid of 8 blocks, so their shores came out in
 * straight runs and right angles; there this wears them back by some blocks. Inland the same way lets the ground of
 * the open islands roll by about a block, where it came out in even rings. {@link ClusterIslandsDensity#height} counts it
 * in, so whatever hangs under an island or is dug into it goes by the land as it lies.
 *
 * <p>Thread safe: one chunk's columns are kept per thread, the lattice held weakly; touches no level.
 */
public final class WornShoreDensity implements DensityFunction {
    public static final WornShoreDensity INSTANCE = new WornShoreDensity();
    public static final MapCodec<WornShoreDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<WornShoreDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);
    /** The most {@code openLand.shore.wear} and {@code openLand.relief.roll} can be set to. */
    public static final double MOST = 60;

    private static final class Columns {
        WeakReference<ClusterLattice> lattice = new WeakReference<>(null);
        int cx, cz;
        boolean none;
        final double[] v = new double[256];
        final double[] corner = new double[9], inner = new double[9], radius = new double[1];
    }

    private static final ThreadLocal<Columns> LAST = ThreadLocal.withInitial(Columns::new);

    private static final ThreadLocal<CellFold.Cell> CELL = ThreadLocal.withInitial(CellFold.Cell::new);

    private WornShoreDensity() {}

    /** This thread's columns for the chunk of (x, z), or null over open void and islands that keep their ground. */
    private static double[] chunk(int x, int z) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return null;
        Columns c = LAST.get();
        if (c.cx != x >> 4 || c.cz != z >> 4 || c.lattice.get() != l) {
            c.cx = x >> 4;
            c.cz = z >> 4;
            c.none = !lay(l, c);
            c.lattice = new WeakReference<>(l);
        }
        return c.none ? null : c.v;
    }

    private static boolean lay(ClusterLattice l, Columns c) {
        double wear = OpenLandConfig.shoreWear(), roll = OpenLandConfig.roll();
        int x0 = c.cx << 4, z0 = c.cz << 4;
        boolean any = false;
        for (int i = 0; i < 9; i++) {
            c.radius[0] = 0;
            float h = ClusterIslandsDensity.raw(l, x0 + i / 3 * 8, z0 + i % 3 * 8, c.radius, true);
            c.corner[i] = wear * shore(h, c.radius[0]);
            c.inner[i] = roll * inland(h, c.radius[0]);
            any |= c.corner[i] > 0 || c.inner[i] > 0;
        }
        if (!any) return false;
        SimplexNoise n = ClusterIslandsDensity.noise(l.seed());
        for (int dx = 0; dx < 16; dx++)
            for (int dz = 0; dz < 16; dz++) {
                int at = (dx >> 3) * 3 + (dz >> 3);
                double a = (dx & 7) / 8.0, b = (dz & 7) / 8.0;
                c.v[dx << 4 | dz] = -lower(n, x0 + dx, z0 + dz, between(c.corner, at, a, b), between(c.inner, at, a, b)) / 128;
            }
        return true;
    }

    /** {@code h}, the grid's height at (x, z) on an island of {@code radius}, with its shore worn and its ground rolling. */
    static float worn(ClusterLattice l, int x, int z, float h, double radius) {
        if (h <= 0) return h;
        double wear = OpenLandConfig.shoreWear() * shore(h, radius), roll = OpenLandConfig.roll() * inland(h, radius);
        return wear <= 0 && roll <= 0 ? h : (float) (h - lower(ClusterIslandsDensity.noise(l.seed()), x, z, wear, roll));
    }

    /** How much of the shore's wear a height takes: all at the shore and out over the void beside it, none on the high ground. */
    private static double shore(float h, double radius) {
        return h <= -90 || radius < OpenLandConfig.shoreMinRadius() ? 0 : Math.max(0, Math.min(1, 2 - 2 * h / OpenLandConfig.shoreInland()));
    }

    /** How much the ground rolls: only the open land's own. An Eyrie's, a satellite's and a wild nest's lies as it is. */
    private static double inland(float h, double radius) {
        return h <= 0 || radius < OpenLandConfig.reliefMinRadius() || radius == EndOverhaulConfig.eyrieRadius() || radius == EndOverhaulConfig.satelliteIslandRadius()
                || radius == EndOverhaulConfig.wildIslandRadius() ? 0 : Math.min(1, h / OpenLandConfig.shoreInland());
    }

    /** What the two noises take off the height at (x, z), at most {@code wear} and {@code roll}. */
    private static double lower(SimplexNoise n, double x, double z, double wear, double roll) {
        double v = 0;
        if (wear > 0) {
            double s = OpenLandConfig.shoreScale();
            v = wear * unit(0.75 * n.getValue(x / s + 311, z / s - 97) + 0.25 * n.getValue(x / s * 2.7 - 53, z / s * 2.7 + 211));
        }
        if (roll > 0) {
            double s = OpenLandConfig.rollScale();
            v += roll * unit(n.getValue(x / s - 401, z / s + 163));
        }
        return v;
    }

    private static double unit(double noise) {
        return Math.max(0, Math.min(1, 0.5 + 0.5 * noise));
    }

    private static double between(double[] c, int at, double a, double b) {
        return (c[at] * (1 - b) + c[at + 1] * b) * (1 - a) + (c[at + 3] * (1 - b) + c[at + 4] * b) * a;
    }

    @Override
    public double compute(FunctionContext ctx) {
        double[] v = chunk(ctx.blockX(), ctx.blockZ());
        return v == null ? 0 : v[(ctx.blockX() & 15) << 4 | ctx.blockZ() & 15] * slide(ctx.blockY());
    }

    /** The End's two slides, which weigh the island's height against y (the noise router's {@code y_clamped_gradient}s). */
    private static double slide(int y) {
        return Math.max(0, Math.min(1, (y - 4) / 28.0)) * (1 - Math.max(0, Math.min(1, (y - 56) / 256.0)));
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        if (array.length == 0) return;
        CellFold.Cell cell = CELL.get();
        boolean whole = cell.set(provider, array.length);
        cell.provider = null; // never keep a closed world's noise on an idle thread
        if (!whole) {
            provider.fillAllDirectly(array, this);
            return;
        }
        // many cells lie over open void, or above and below the slides
        double[] v = slide(cell.y0) == 0 && slide(cell.yTop()) == 0 ? null : chunk(cell.x0, cell.z0);
        if (v == null) {
            Arrays.fill(array, 0);
            return;
        }
        int i = 0;
        for (int y = cell.yTop(); y >= cell.y0; y--) {
            double slide = slide(y);
            for (int dx = 0; dx < cell.w; dx++) {
                int at = (cell.x0 + dx & 15) << 4 | cell.z0 & 15;
                for (int dz = 0; dz < cell.w; dz++) array[i++] = v[at + dz] * slide;
            }
        }
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(this);
    }

    @Override
    public double minValue() {
        return -2 * MOST / 128;
    }

    @Override
    public double maxValue() {
        return 0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
