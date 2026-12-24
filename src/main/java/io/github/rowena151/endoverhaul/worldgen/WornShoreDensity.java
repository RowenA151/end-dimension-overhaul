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
 * {@code endoverhaul:worn_shore}, added to the End's island density: a little under 0 on every larger
 * island, by a noise that goes block by block. The islands are worked out on a grid of 8 blocks, so their shores
 * came out in straight runs and right angles; the rock is thinnest there, and this wears it back by up to a few blocks.
 * Inland the same way lets the ground of the open islands roll by about a block, where it came out in even rings.
 *
 * <p>Thread safe: one chunk's columns are kept per thread, the lattice held weakly; touches no level.
 */
public final class WornShoreDensity implements DensityFunction {
    public static final WornShoreDensity INSTANCE = new WornShoreDensity();
    public static final MapCodec<WornShoreDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<WornShoreDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);
    /** The most {@code openLand.shore.wear} and {@code openLand.relief.roll} can be set to. */
    public static final double MOST = 0.2;

    private static final class Columns {
        WeakReference<ClusterLattice> lattice = new WeakReference<>(null);
        int cx, cz;
        boolean none;
        final double[] v = new double[256];
        final double[] corner = new double[9], inner = new double[9], radius = new double[1];
    }

    private static final ThreadLocal<Columns> LAST = ThreadLocal.withInitial(Columns::new);

    private WornShoreDensity() {}

    /** This thread's columns for the chunk of (x, z), or null where no shore crosses it. */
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
        double least = OpenLandConfig.shoreMinRadius(), inland = OpenLandConfig.shoreInland(), wide = OpenLandConfig.reliefMinRadius();
        int x0 = c.cx << 4, z0 = c.cz << 4;
        boolean any = false;
        for (int i = 0; i < 9; i++) {
            c.radius[0] = 0;
            float h = ClusterIslandsDensity.height(l, x0 + i / 3 * 8, z0 + i % 3 * 8, c.radius);
            // full at the shore and out over the void beside it, none on the high ground
            c.corner[i] = h <= -90 || c.radius[0] < least ? 0 : Math.max(0, Math.min(1, 2 - 2 * h / inland));
            // the open land's own ground: an Eyrie's, a satellite's and a wild nest's lies as it is
            double r = c.radius[0];
            c.inner[i] = h <= 0 || r < wide || r == EndOverhaulConfig.eyrieRadius() || r == EndOverhaulConfig.satelliteIslandRadius() || r == EndOverhaulConfig.wildIslandRadius() ? 0 : Math.min(1, h / inland);
            any |= c.corner[i] * wear > 0 || c.inner[i] * roll > 0;
        }
        if (!any) return false;
        SimplexNoise n = ClusterIslandsDensity.noise(l.seed());
        double scale = OpenLandConfig.shoreScale(), broad = OpenLandConfig.rollScale();
        for (int dx = 0; dx < 16; dx++)
            for (int dz = 0; dz < 16; dz++) {
                int i = dx >> 3, j = dz >> 3, at = i * 3 + j;
                double a = (dx & 7) / 8.0, b = (dz & 7) / 8.0;
                double share = wear * between(c.corner, at, a, b), rolls = roll * between(c.inner, at, a, b), v = 0, x = x0 + dx, z = z0 + dz;
                if (share > 0) {
                    v = 0.5 + 0.5 * (0.75 * n.getValue(x / scale + 311, z / scale - 97) + 0.25 * n.getValue(x / scale * 2.7 - 53, z / scale * 2.7 + 211));
                    v = -share * Math.max(0, Math.min(1, v));
                }
                if (rolls > 0) v -= rolls * Math.max(0, Math.min(1, 0.5 + 0.5 * n.getValue(x / broad - 401, z / broad + 163)));
                c.v[dx << 4 | dz] = v;
            }
        return true;
    }

    private static double between(double[] c, int at, double a, double b) {
        return (c[at] * (1 - b) + c[at + 1] * b) * (1 - a) + (c[at + 3] * (1 - b) + c[at + 4] * b) * a;
    }

    @Override
    public double compute(FunctionContext ctx) {
        double[] v = chunk(ctx.blockX(), ctx.blockZ());
        return v == null ? 0 : v[(ctx.blockX() & 15) << 4 | ctx.blockZ() & 15];
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        if (array.length == 0) return;
        FunctionContext c = provider.forIndex(0);
        int x = c.blockX(), z = c.blockZ();
        c = provider.forIndex(array.length - 1);
        // most cells lie over open void or inland
        if (x >> 4 == c.blockX() >> 4 && z >> 4 == c.blockZ() >> 4 && chunk(x, z) == null) Arrays.fill(array, 0);
        else provider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(this);
    }

    @Override
    public double minValue() {
        return -2 * MOST;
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
