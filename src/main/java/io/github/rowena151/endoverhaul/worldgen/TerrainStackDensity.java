package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;

/**
 * {@code endoverhaul:terrain_stack}: the End's shapes laid over its islands one after another, each by {@code max} (rock
 * added) or {@code min} (rock cut away). The same values as vanilla's nested {@code max} and {@code min}, but a chunk's
 * noise cell is handed to each {@link CellFold} whole, so a shape far from the cell costs one test and not 256 calls.
 *
 * <p>Thread safe: the scratch cell is per thread; touches no level. Filled by anything but vanilla's cell order (C2ME's
 * compiled density functions, a single block) it works block by block.
 */
public record TerrainStackDensity(DensityFunction base, List<Step> steps) implements DensityFunction {
    /** One shape and how it is laid over what is under it. */
    public record Step(boolean max, DensityFunction with) {
        static final Codec<Step> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.xmap("max"::equals, m -> m ? "max" : "min").fieldOf("op").forGetter(Step::max),
                DensityFunction.HOLDER_HELPER_CODEC.fieldOf("with").forGetter(Step::with)).apply(i, Step::new));

        /** {@code v} with this shape at {@code ctx} laid over it (not asked where it can't change it). */
        double over(double v, FunctionContext ctx) {
            if (max) return v > with.maxValue() ? v : Math.max(v, with.compute(ctx));
            return v < with.minValue() ? v : Math.min(v, with.compute(ctx));
        }
    }

    public static final MapCodec<TerrainStackDensity> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("base").forGetter(TerrainStackDensity::base),
            Step.CODEC.listOf().fieldOf("steps").forGetter(TerrainStackDensity::steps)).apply(i, TerrainStackDensity::new));
    public static final KeyDispatchDataCodec<TerrainStackDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private static final ThreadLocal<CellFold.Cell> CELL = ThreadLocal.withInitial(CellFold.Cell::new);

    @Override
    public double compute(FunctionContext ctx) {
        double v = base.compute(ctx);
        for (int i = 0; i < steps.size(); i++) v = steps.get(i).over(v, ctx);
        return v;
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        base.fillArray(array, provider);
        CellFold.Cell cell = null;
        if (provider instanceof NoiseChunk && array.length > 0) {
            cell = CELL.get();
            if (!cell.set(provider, array.length)) cell = null;
        }
        for (int s = 0; s < steps.size(); s++) {
            Step step = steps.get(s);
            if (cell != null && step.with() instanceof CellFold f && f.foldsMax() == step.max()) f.fold(array, cell);
            else for (int i = 0; i < array.length; i++) array[i] = step.over(array[i], provider.forIndex(i));
        }
    }

    /**
     * Dev check: lays every {@link CellFold} step over one noise cell (8 x 4 x 8 blocks up from (x0, y0, z0)) both ways, whole and
     * block by block, and names the first that differs, or null. {@code moved} counts, by step, the cells each one changed.
     */
    public String foldMismatch(int x0, int y0, int z0, int[] moved) {
        ContextProvider blocks = new ContextProvider() {
            @Override
            public FunctionContext forIndex(int i) {
                return new SinglePointContext(x0 + i / 8 % 8, y0 + 3 - i / 64, z0 + i % 8);
            }

            @Override
            public void fillAllDirectly(double[] values, DensityFunction f) {
                for (int i = 0; i < values.length; i++) values[i] = f.compute(forIndex(i));
            }
        };
        double[] under = new double[256];
        base.fillArray(under, blocks);
        CellFold.Cell cell = new CellFold.Cell();
        if (!cell.set(blocks, under.length)) return "not a cell";
        for (int s = 0; s < steps.size(); s++) {
            Step step = steps.get(s);
            double[] whole = under.clone(), each = under.clone();
            for (int i = 0; i < each.length; i++) each[i] = step.over(each[i], blocks.forIndex(i));
            if (step.with() instanceof CellFold f && f.foldsMax() == step.max()) f.fold(whole, cell);
            else return "step " + s + " can't be laid over a whole cell";
            for (int i = 0; i < each.length; i++)
                if (each[i] != whole[i]) {
                    FunctionContext at = blocks.forIndex(i);
                    return step.with().getClass().getSimpleName() + " at " + at.blockX() + " " + at.blockY() + " " + at.blockZ() + ": " + whole[i] + " whole, " + each[i] + " by block";
                }
            if (!java.util.Arrays.equals(each, under)) moved[s]++;
            under = each;
        }
        return null;
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        List<Step> mapped = new ArrayList<>(steps.size());
        for (Step s : steps) mapped.add(new Step(s.max(), s.with().mapAll(visitor)));
        return visitor.apply(new TerrainStackDensity(base.mapAll(visitor), List.copyOf(mapped)));
    }

    @Override
    public double minValue() {
        double v = base.minValue();
        for (Step s : steps) v = s.max() ? Math.max(v, s.with().minValue()) : Math.min(v, s.with().minValue());
        return v;
    }

    @Override
    public double maxValue() {
        double v = base.maxValue();
        for (Step s : steps) v = s.max() ? Math.max(v, s.with().maxValue()) : Math.min(v, s.with().maxValue());
        return v;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
