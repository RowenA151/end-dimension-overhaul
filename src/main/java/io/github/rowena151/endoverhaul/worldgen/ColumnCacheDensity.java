package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * {@code endoverhaul:column_cache}: a 2D density function (one that never reads y, such as a noise with
 * {@code y_scale} 0) worked out once per block column of a chunk and thread, where vanilla's {@code cache_2d} holds
 * only the last column. Outside {@code interpolated} the final density is filled a cell at a time, its blocks visited
 * column after column, so {@code cache_2d} missed on every block: the End's floor noise under {@code final_density}
 * was sampled for all 176 blocks of every column and took about half of the End's chunk generation (weak spots
 * 2026-12-18, w3-perf). Values are exactly the argument's.
 *
 * <p>Thread safe: the cache is per thread (C2ME generates chunks in parallel) and touches no level. Its owner is held
 * weakly, so a worker thread that outlives a world (the integrated server's pool) does not keep that world's noise.
 */
public record ColumnCacheDensity(DensityFunction argument) implements DensityFunction {
    public static final MapCodec<ColumnCacheDensity> MAP_CODEC = DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument")
            .xmap(ColumnCacheDensity::new, ColumnCacheDensity::argument);
    public static final KeyDispatchDataCodec<ColumnCacheDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    /** One chunk's columns for one function: NaN where not yet worked out. */
    private static final class Columns {
        java.lang.ref.WeakReference<ColumnCacheDensity> owner = new java.lang.ref.WeakReference<>(null);
        int chunkX, chunkZ;
        final double[] v = new double[256];
    }

    private static final ThreadLocal<Columns> CACHE = ThreadLocal.withInitial(Columns::new);

    @Override
    public double compute(FunctionContext ctx) {
        int x = ctx.blockX(), z = ctx.blockZ(), i = index(x, z);
        double[] c = chunk(x, z);
        double v = c[i];
        if (Double.isNaN(v)) c[i] = v = argument.compute(ctx);
        return v;
    }

    /** This thread's values for the chunk that holds column (x, z), by {@link #index}: NaN where not yet worked out. Good until another chunk is asked for. */
    double[] chunk(int x, int z) {
        Columns c = CACHE.get();
        boolean own = c.owner.get() == this;
        if (!own || c.chunkX != x >> 4 || c.chunkZ != z >> 4) {
            if (!own) c.owner = new java.lang.ref.WeakReference<>(this);
            c.chunkX = x >> 4;
            c.chunkZ = z >> 4;
            Arrays.fill(c.v, Double.NaN);
        }
        return c.v;
    }

    /** Where column (x, z) lies in {@link #chunk}; the next z is the next place. */
    static int index(int x, int z) {
        return (x & 15) << 4 | z & 15;
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        provider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new ColumnCacheDensity(argument.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return argument.minValue();
    }

    @Override
    public double maxValue() {
        return argument.maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
