package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * {@code endoverhaul:sea_floor}: the rolling floor under the tear sea, a clamped slope in y plus a 2D noise
 * ({@code noise}, scaled by {@code scale}, never reading y). Exactly vanilla's {@code add(y_clamped_gradient, mul(scale, noise))},
 * laid over a cell a row at a time ({@link CellFold}). Thread safe as {@link ColumnCacheDensity} is.
 */
public record SeaFloorDensity(int fromY, int toY, double fromValue, double toValue, double scale, ColumnCacheDensity noise) implements CellFold {
    public static final MapCodec<SeaFloorDensity> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("from_y").forGetter(SeaFloorDensity::fromY),
            Codec.INT.fieldOf("to_y").forGetter(SeaFloorDensity::toY),
            Codec.DOUBLE.fieldOf("from_value").forGetter(SeaFloorDensity::fromValue),
            Codec.DOUBLE.fieldOf("to_value").forGetter(SeaFloorDensity::toValue),
            Codec.DOUBLE.fieldOf("scale").forGetter(SeaFloorDensity::scale),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("noise").xmap(ColumnCacheDensity::new, ColumnCacheDensity::argument).forGetter(SeaFloorDensity::noise))
            .apply(i, SeaFloorDensity::new));
    public static final KeyDispatchDataCodec<SeaFloorDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private double slope(int y) {
        return Mth.clampedMap((double) y, (double) fromY, (double) toY, fromValue, toValue);
    }

    @Override
    public double compute(FunctionContext ctx) {
        return slope(ctx.blockY()) + scale * noise.compute(ctx);
    }

    @Override
    public boolean foldsMax() {
        return true;
    }

    @Override
    public void fold(double[] a, Cell c) {
        double[] n = noise.chunk(c.x0, c.z0);
        for (int dx = 0; dx < c.w; dx++)
            for (int dz = 0; dz < c.w; dz++) {
                int i = ColumnCacheDensity.index(c.x0 + dx, c.z0 + dz);
                if (Double.isNaN(n[i])) n[i] = noise.argument().compute(new SinglePointContext(c.x0 + dx, c.y0, c.z0 + dz));
            }
        int at = 0;
        for (int y = c.yTop(); y >= c.y0; y--) {
            double g = slope(y);
            for (int dx = 0; dx < c.w; dx++) {
                int row = ColumnCacheDensity.index(c.x0 + dx, c.z0);
                for (int dz = 0; dz < c.w; dz++, at++) a[at] = Math.max(a[at], g + scale * n[row + dz]);
            }
        }
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        provider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new SeaFloorDensity(fromY, toY, fromValue, toValue, scale, new ColumnCacheDensity(noise.argument().mapAll(visitor))));
    }

    @Override
    public double minValue() {
        return Math.min(fromValue, toValue) + Math.min(scale * noise.minValue(), scale * noise.maxValue());
    }

    @Override
    public double maxValue() {
        return Math.max(fromValue, toValue) + Math.max(scale * noise.minValue(), scale * noise.maxValue());
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
