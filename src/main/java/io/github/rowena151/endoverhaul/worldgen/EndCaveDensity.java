package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * End caves, cut by the noise router (research/end-ecosystem-blocks-v2, "End caves"). The density functions:
 * <ul>
 * <li>{@code endoverhaul:cave_mask} (2D, under a flat_cache): the lowest island height value on a ring {@code edgeMargin}
 * blocks around a column. Only big islands keep it above {@code minIslandHeight}.</li>
 * <li>{@code endoverhaul:cave_gate} (2D, under a flat_cache): the noise that decides where fissures run.</li>
 * <li>{@code endoverhaul:cave_room} (under an interpolated): where a cave may be. Positive only if the island is big here
 * and the uncarved island is solid {@code roofThickness} blocks above and {@code floorThickness} below, so the surface
 * is never holed and the caves stay inside. One island sample per cell corner (a per-thread column cache).</li>
 * <li>{@code endoverhaul:cave_fissure} and {@code endoverhaul:cave_chamber} (each under an interpolated): the fissure
 * and chamber noises, sampled at cell corners only.</li>
 * <li>{@code endoverhaul:end_caves}: per block, only arithmetic on those plus one octave of wall roughness: tall
 * fissures and rounded chambers wherever the room allows them; negative is open. The router takes the min of it and
 * the island.</li>
 * </ul>
 * Thread safe: reads only the immutable lattice, startup config and seeded noise; never a level. The column cache is
 * per thread.
 */
public final class EndCaveDensity {
    private EndCaveDensity() {}

    private static final ConcurrentHashMap<Long, SimplexNoise[]> NOISE = new ConcurrentHashMap<>();

    /** The caves' noises for a seed: fissure, fissure gate, chamber, roughness (and the fissure warp). */
    private static SimplexNoise[] noise(long seed) {
        LastNoise last = lastNoise;
        if (last != null && last.seed == seed) return last.noise;
        SimplexNoise[] n = makeNoise(seed);
        lastNoise = new LastNoise(seed, n);
        return n;
    }

    /** The last seed's noises (perf pass 2026-12-21: one volatile read per block instead of a boxed map look-up). */
    private record LastNoise(long seed, SimplexNoise[] noise) {}

    private static volatile LastNoise lastNoise;

    private static SimplexNoise[] makeNoise(long seed) {
        return NOISE.computeIfAbsent(seed, s -> new SimplexNoise[] {
                new SimplexNoise(new LegacyRandomSource(s ^ 0x5CA1AB1E0C4FE5EDL)),
                new SimplexNoise(new LegacyRandomSource(s ^ 0x1D0C4A7E5EA3C0DEL)),
                new SimplexNoise(new LegacyRandomSource(s ^ 0x6E7D2B9A13C5F00DL)),
                new SimplexNoise(new LegacyRandomSource(s ^ 0x2F3A9C8B7D6E5F41L))});
    }

    /** The cave knobs, read once (startup config). */
    private record Knobs(boolean enabled, double minHeight, int edge, int roof, int floor, int minY, int maxY, double fissureScale,
            double fissureWidth, double fissureStretch, double fissureShare, double chamberScale, double chamberThreshold, double roughness,
            double softness) {
        static Knobs read() {
            return new Knobs(EndOverhaulConfig.cavesEnabled(), EndOverhaulConfig.cavesMinIslandHeight(), EndOverhaulConfig.cavesEdgeMargin(),
                    EndOverhaulConfig.cavesRoof(), EndOverhaulConfig.cavesFloor(), EndOverhaulConfig.cavesMinY(), EndOverhaulConfig.cavesMaxY(),
                    EndOverhaulConfig.cavesFissureScale(), EndOverhaulConfig.cavesFissureWidth(), EndOverhaulConfig.cavesFissureStretch(),
                    EndOverhaulConfig.cavesFissureShare(), EndOverhaulConfig.cavesChamberScale(), EndOverhaulConfig.cavesChamberThreshold(),
                    EndOverhaulConfig.cavesRoughness(), EndOverhaulConfig.cavesEdgeSoftness());
        }
    }

    private static volatile Knobs knobs;

    private static Knobs knobs() {
        Knobs k = knobs;
        if (k == null) knobs = k = Knobs.read();
        return k;
    }

    private static final double[][] RING = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {0.7071, 0.7071}, {0.7071, -0.7071}, {-0.7071, 0.7071}, {-0.7071, -0.7071}};

    /** The lowest island height value at (x, z) and on the ring around it; public for the smoke test. */
    public static double mask(ClusterLattice lattice, int x, int z) {
        Knobs k = knobs();
        double m = ClusterIslandsDensity.height(lattice, x, z);
        if (m < k.minHeight || k.edge == 0) return m;
        for (double[] d : RING) {
            m = Math.min(m, ClusterIslandsDensity.height(lattice, x + (int) Math.round(d[0] * k.edge), z + (int) Math.round(d[1] * k.edge)));
            if (m < k.minHeight) return m;
        }
        return m;
    }

    public static final class Mask implements DensityFunction.SimpleFunction {
        public static final Mask INSTANCE = new Mask();
        public static final MapCodec<Mask> MAP_CODEC = MapCodec.unit(INSTANCE);
        public static final KeyDispatchDataCodec<Mask> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

        private Mask() {}

        @Override
        public double compute(FunctionContext ctx) {
            ClusterLattice l = EndLattice.activeOrNull();
            if (l == null || !knobs().enabled) return -100;
            return mask(l, ctx.blockX(), ctx.blockZ());
        }

        @Override
        public double minValue() {
            return -100;
        }

        @Override
        public double maxValue() {
            return 80;
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }

    /** Blocks added to the roof check for the interpolation between cell corners. */
    private static final int SLACK = 3;
    /** The End's noise cell height (noise_settings cluster_end: size_vertical 1), and its corners sit on multiples of it. */
    private static final int CELL = 4;

    /** Island values down one column at cell-corner heights, for one island function; one per thread. */
    private static final class Column {
        static final int OFFSET = 64, SIZE = 192; // corner heights -256 .. 512
        Object owner;
        int x, z;
        final double[] v = new double[SIZE];
    }

    private static final ThreadLocal<Column> COLUMN = ThreadLocal.withInitial(Column::new);

    /**
     * The uncarved island at (x, y, z), read between the two cell-corner heights around y (as the terrain itself is
     * interpolated), each corner sampled once per column and thread. A cell corner's room check needs only corners, so
     * each island sample is shared by the corners above and below it.
     */
    static double islandAt(DensityFunction island, int x, int y, int z) {
        int y0 = Math.floorDiv(y, CELL) * CELL;
        double a = corner(island, x, y0, z);
        return y == y0 ? a : Mth.lerp((y - y0) / (double) CELL, a, corner(island, x, y0 + CELL, z));
    }

    private static double corner(DensityFunction island, int x, int y, int z) {
        int i = Math.floorDiv(y, CELL) + Column.OFFSET;
        if (i < 0 || i >= Column.SIZE) return island.compute(new DensityFunction.SinglePointContext(x, y, z));
        Column c = COLUMN.get();
        if (c.owner != island || c.x != x || c.z != z) {
            c.owner = island;
            c.x = x;
            c.z = z;
            java.util.Arrays.fill(c.v, Double.NaN);
        }
        double v = c.v[i];
        if (Double.isNaN(v)) c.v[i] = v = island.compute(new DensityFunction.SinglePointContext(x, y, z));
        return v;
    }

    /** Where a cave may be: positive inside a big island with solid ground roofThickness above and floorThickness below. */
    public record Room(DensityFunction island, DensityFunction mask) implements DensityFunction {
        public static final MapCodec<Room> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                DensityFunction.HOLDER_HELPER_CODEC.fieldOf("island").forGetter(Room::island),
                DensityFunction.HOLDER_HELPER_CODEC.fieldOf("mask").forGetter(Room::mask)).apply(i, Room::new));
        public static final KeyDispatchDataCodec<Room> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

        @Override
        public double compute(FunctionContext ctx) {
            Knobs k = knobs();
            int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
            if (!k.enabled) return -1;
            // A continuous value (not a cut-off), so interpolating it between cell corners finds the edge where it is.
            // pinch shut over the last few blocks of the allowed band
            double band = Math.min(y - k.minY, k.maxY - y) / 4.0;
            double big = (mask.compute(ctx) - k.minHeight) / 20.0;
            double room = Math.min(Math.max(band, -1), Math.max(big, -1));
            if (room <= -1) return -1;
            // + SLACK: this is sampled at cell corners up to 8 blocks apart and interpolated, so give the roof a cell's margin
            double above = islandAt(island, x, y + k.roof + SLACK, z) * 4;
            room = Math.min(room, above);
            if (room <= -1) return -1;
            double below = islandAt(island, x, y - k.floor, z) * 4;
            return Mth.clamp(Math.min(room, below), -1, 64);
        }

        @Override
        public void fillArray(double[] array, ContextProvider provider) {
            provider.fillAllDirectly(array, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new Room(island.mapAll(visitor), mask.mapAll(visitor)));
        }

        @Override
        public double minValue() {
            return -1;
        }

        @Override
        public double maxValue() {
            return 64;
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }

    /** Corners this far outside the cave band skip their noise: no cave can reach them. */
    private static boolean outsideBand(Knobs k, int y) {
        return !k.enabled || y < k.minY - 2 * CELL || y > k.maxY + 2 * CELL;
    }

    /** The running world's cave noises, or null when no server is running (one read of the active lattice). */
    private static SimplexNoise[] activeNoise() {
        ClusterLattice l = EndLattice.activeOrNull();
        return l == null ? null : noise(l.seed());
    }

    /** A noise-only density function at cell corners (no inputs): the fissure, chamber or gate noise. */
    private abstract static class CornerNoise implements DensityFunction.SimpleFunction {
        @Override
        public double minValue() {
            return -4;
        }

        @Override
        public double maxValue() {
            return 4;
        }
    }

    /** The fissure noise, signed (fissures are where it is near 0), with a little warp so the cracks wander. */
    public static final class Fissure extends CornerNoise {
        public static final Fissure INSTANCE = new Fissure();
        public static final MapCodec<Fissure> MAP_CODEC = MapCodec.unit(INSTANCE);
        public static final KeyDispatchDataCodec<Fissure> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

        @Override
        public double compute(FunctionContext ctx) {
            Knobs k = knobs();
            int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
            SimplexNoise[] n;
            if (outsideBand(k, y) || k.fissureWidth <= 0 || (n = activeNoise()) == null) return 1;
            double fs = k.fissureScale;
            // vertical sheets: noise stretched in y
            double warp = n[3].getValue(x / 16.0, y / 16.0 + 50, z / 16.0) * 0.08;
            return n[0].getValue(x / fs, y / (fs * k.fissureStretch), z / fs) + warp;
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }

    /**
     * Interpolating the chamber noise between cell corners 8 blocks apart flattens its peaks, where the chambers are;
     * the threshold drops by this much so chambers keep about the size they had with the noise sampled per block.
     */
    private static final double CHAMBER_LERP_LOSS = 0.16;

    /** The chamber term: negative inside a chamber's blob, scaled so its walls are as sharp as a fissure's. */
    public static final class Chamber extends CornerNoise {
        public static final Chamber INSTANCE = new Chamber();
        public static final MapCodec<Chamber> MAP_CODEC = MapCodec.unit(INSTANCE);
        public static final KeyDispatchDataCodec<Chamber> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

        @Override
        public double compute(FunctionContext ctx) {
            Knobs k = knobs();
            int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
            SimplexNoise[] n;
            if (outsideBand(k, y) || (n = activeNoise()) == null) return 4;
            double cs = k.chamberScale;
            double c = n[2].getValue(x / cs, y / (cs * 0.7), z / cs);
            return Mth.clamp((k.chamberThreshold - CHAMBER_LERP_LOSS - c) / Math.max(0.05, 1 - k.chamberThreshold) * 2, -4, 4);
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }

    /** The 2D fissure gate: fissures run only where it is high, in about {@code fissureShare} of an island. */
    public static final class Gate extends CornerNoise {
        public static final Gate INSTANCE = new Gate();
        public static final MapCodec<Gate> MAP_CODEC = MapCodec.unit(INSTANCE);
        public static final KeyDispatchDataCodec<Gate> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

        @Override
        public double compute(FunctionContext ctx) {
            Knobs k = knobs();
            SimplexNoise[] n;
            if (!k.enabled || (n = activeNoise()) == null) return -1;
            double fs = k.fissureScale;
            return n[1].getValue(ctx.blockX() / (fs * 2.5), ctx.blockZ() / (fs * 2.5));
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }

    /**
     * The caves themselves: negative is open. Far from any room it is 1, so the min with the island leaves the island.
     * Per block it reads only the interpolated room, fissure and chamber, the flat-cached gate and one roughness octave.
     */
    public record Carve(DensityFunction room, DensityFunction fissure, DensityFunction chamber, DensityFunction gate) implements CellFold {
        public static final MapCodec<Carve> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                DensityFunction.HOLDER_HELPER_CODEC.fieldOf("room").forGetter(Carve::room),
                DensityFunction.HOLDER_HELPER_CODEC.fieldOf("fissure").forGetter(Carve::fissure),
                DensityFunction.HOLDER_HELPER_CODEC.fieldOf("chamber").forGetter(Carve::chamber),
                DensityFunction.HOLDER_HELPER_CODEC.fieldOf("gate").forGetter(Carve::gate)).apply(i, Carve::new));
        public static final KeyDispatchDataCodec<Carve> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

        @Override
        public double compute(FunctionContext ctx) {
            double room = this.room.compute(ctx);
            SimplexNoise[] n;
            if (room <= 0 || (n = activeNoise()) == null) return 1;
            Knobs k = knobs();
            SimplexNoise rough = n[3];
            return shape(k, rough, ctx.blockX(), ctx.blockY(), ctx.blockZ(), room, fissure.compute(ctx), chamber.compute(ctx), gate.compute(ctx));
        }

        @Override
        public boolean foldsMax() {
            return false;
        }

        @Override
        public boolean byPlace() {
            return false; // the room and the noises are the chunk's own, interpolated
        }

        @Override
        public void fold(double[] a, Cell cell) {
            Knobs k = knobs();
            // no room at a corner this far out of the band (Room), so none between two such corners either
            if (!k.enabled || cell.y0 >= k.maxY + 4 || cell.y0 + cell.h <= k.minY - 4) return;
            double[] rooms = cell.scratch.length == a.length ? cell.scratch : (cell.scratch = new double[a.length]);
            room.fillArray(rooms, cell.provider);
            SimplexNoise[] n = null;
            for (int i = 0; i < a.length; i++) {
                if (rooms[i] <= 0) continue;
                if (n == null && (n = activeNoise()) == null) return;
                FunctionContext ctx = cell.provider.forIndex(i);
                a[i] = Math.min(a[i], shape(k, n[3], ctx.blockX(), ctx.blockY(), ctx.blockZ(), rooms[i], fissure.compute(ctx), chamber.compute(ctx), gate.compute(ctx)));
            }
        }

        @Override
        public void fillArray(double[] array, ContextProvider provider) {
            provider.fillAllDirectly(array, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new Carve(room.mapAll(visitor), fissure.mapAll(visitor), chamber.mapAll(visitor), gate.mapAll(visitor)));
        }

        @Override
        public double minValue() {
            return -1;
        }

        @Override
        public double maxValue() {
            return 1;
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }

    /** One roughness octave stands in for the two there were (amplitudes 1 and 0.5), so it is a little stronger. */
    private static final double ROUGH_GAIN = 1.25;

    /**
     * Cave density at a block whose room value is {@code room} (> 0), from the interpolated fissure noise and chamber
     * term and the column's gate: fissures and chambers with rough walls, pinched shut near the room's edge.
     */
    static double shape(Knobs k, SimplexNoise roughNoise, int x, int y, int z, double room, double fissure, double chamber, double gate) {
        double rough = k.roughness * ROUGH_GAIN * roughNoise.getValue(x / 4.0, y / 3.0, z / 4.0);
        double open = 1;
        if (k.fissureWidth > 0 && k.fissureShare > 0) {
            double t0 = 0.6 - 1.2 * k.fissureShare; // gate is about -0.6..0.6 most of the time
            double w = k.fissureWidth * Mth.clamp((gate - t0) / 0.15, 0, 1);
            if (w > 0) open = Math.min(open, (Math.abs(fissure) - w) / k.fissureWidth + rough);
        }
        open = Math.min(open, chamber + rough);
        double pinch = Mth.clamp(1 - room / k.softness, 0, 1);
        return Mth.clamp((open + pinch * 1.5) * 0.4, -1, 1);
    }
}
