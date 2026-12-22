package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;

/**
 * {@code endoverhaul:terrain_stack}: the End's shapes laid over its islands one after another, each by {@code max} (rock
 * added) or {@code min} (rock cut away). The same values as vanilla's nested {@code max} and {@code min}, but a chunk's
 * noise cell is handed to each {@link CellFold} whole, so a shape far from the cell costs one test and not 256 calls.
 *
 * <p>C2ME's compiled density functions ask for one block after another instead: from the second column asked for in a cell on,
 * the shapes that go by place alone are laid out for that whole cell and looked up ({@link Laid}).
 *
 * <p>Thread safe: the scratch cells are per thread; touches no level.
 */
public record TerrainStackDensity(DensityFunction base, List<Step> steps) implements DensityFunction {
    /** One shape and how it is laid over what is under it. */
    public record Step(boolean max, DensityFunction with) {
        static final Codec<Step> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.comapFlatMap(s -> switch (s) {
                    case "max" -> DataResult.success(true);
                    case "min" -> DataResult.success(false);
                    default -> DataResult.error(() -> "Not max or min: " + s);
                }, m -> m ? "max" : "min").fieldOf("op").forGetter(Step::max),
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
        int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
        Laid laid = LAID.get();
        if (laid.holds(this, x, y, z)) return laid.over(v, ctx, steps);
        for (int i = 0; i < steps.size(); i++) v = steps.get(i).over(v, ctx);
        return v;
    }

    private static final ThreadLocal<Laid> LAID = ThreadLocal.withInitial(Laid::new);

    /**
     * The noise cell a thread is asking for block by block. Laying a run of {@code max} and {@code min} steps over a value
     * is the same as holding it between two bounds, whatever the value is, so each run of shapes that go by place alone is
     * worked out once for the cell as its bounds at every block, and the rest are asked block by block between them.
     */
    private static final class Laid {
        private static final int W = 8, H = 4, SIZE = W * W * H;
        private final CellFold.Cell cell = new CellFold.Cell();
        /** Whose cell it is (weakly: an idle thread never keeps a closed world's noise). */
        private WeakReference<TerrainStackDensity> of = new WeakReference<>(null);
        /** The first block asked for in it: one column alone (a height look-up) is not worth a whole cell. */
        private int x, z;
        private boolean ready;
        /** By the first step of each run: its bounds and the step after it. */
        private double[][] low = {}, high = {};
        private int[] next = {};
        private final double[] one = new double[SIZE];

        /** Whether the cell of block (x, y, z) is laid out for {@code s}, doing it if this is the second column asked for. */
        boolean holds(TerrainStackDensity s, int x, int y, int z) {
            if ((x & -W) != cell.x0 || (y & -H) != cell.y0 || (z & -W) != cell.z0 || of.get() != s) {
                cell.around(x, y, z, W, H);
                if (of.get() != s) of = new WeakReference<>(s);
                this.x = x;
                this.z = z;
                ready = false;
                return false;
            }
            if (!ready && (x != this.x || z != this.z)) {
                lay(s.steps);
                ready = true;
            }
            return ready;
        }

        private static boolean byPlace(Step s) {
            return s.with() instanceof CellFold f && f.foldsMax() == s.max() && f.byPlace();
        }

        private void lay(List<Step> steps) {
            int n = steps.size();
            if (next.length < n) {
                low = new double[n][];
                high = new double[n][];
                next = new int[n];
            }
            for (int s = 0; s < n; s = next[s]) {
                next[s] = s + 1;
                if (!byPlace(steps.get(s))) {
                    low[s] = null;
                    continue;
                }
                double[] lo = new double[SIZE], hi = new double[SIZE];
                Arrays.fill(lo, Double.NEGATIVE_INFINITY);
                Arrays.fill(hi, Double.POSITIVE_INFINITY);
                int e = s;
                for (; e < n && byPlace(steps.get(e)); e++) {
                    boolean max = steps.get(e).max();
                    Arrays.fill(one, max ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY);
                    ((CellFold) steps.get(e).with()).fold(one, cell);
                    for (int i = 0; i < SIZE; i++) {
                        lo[i] = max ? Math.max(lo[i], one[i]) : Math.min(lo[i], one[i]);
                        hi[i] = max ? Math.max(hi[i], one[i]) : Math.min(hi[i], one[i]);
                    }
                }
                low[s] = lo;
                high[s] = hi;
                next[s] = e;
            }
        }

        double over(double v, FunctionContext ctx, List<Step> steps) {
            int at = cell.index(ctx.blockX() - cell.x0, ctx.blockY() - cell.y0, ctx.blockZ() - cell.z0);
            for (int s = 0; s < steps.size(); s = next[s]) {
                if (low[s] == null) v = steps.get(s).over(v, ctx);
                else v = Math.min(Math.max(v, low[s][at]), high[s][at]);
            }
            return v;
        }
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
        if (cell != null) cell.provider = null; // never keep a closed world's noise on an idle thread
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
            if (!Arrays.equals(each, under)) moved[s]++;
            under = each;
        }
        // and block by block, as C2ME asks for them: from the second column on this looks its cell up
        for (int i = 0; i < under.length; i++) {
            double v = compute(blocks.forIndex(i));
            if (v != under[i]) return "laid out by place at " + blocks.forIndex(i).blockX() + " " + blocks.forIndex(i).blockY() + " " + blocks.forIndex(i).blockZ() + ": " + v + ", " + under[i] + " by block";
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
