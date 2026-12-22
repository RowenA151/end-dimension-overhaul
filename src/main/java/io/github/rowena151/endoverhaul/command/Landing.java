package io.github.rowena151.endoverhaul.command;

import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.VoidWellBlock;
import io.github.rowena151.endoverhaul.config.LocateConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.patchbiome.SporePuffBlock;
import io.github.rowena151.endoverhaul.skylayer.SkySolid;
import io.github.rowena151.endoverhaul.tear.DimensionalTearBlock;
import io.github.rowena151.endoverhaul.under.TearspoutBlock;
import io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Where a [Teleport] button should put you. A {@link Plan} reads the biome source and the terrain noise (no chunk is made,
 * so it runs on a worker) and ranks spots by how far inside the biome they lie and how much land is round them; then
 * {@link #settle} looks at the real blocks round a spot, on the server thread, and picks level ground with headroom.
 */
public final class Landing {
    private Landing() {}

    /** A planned spot (feet), and whether it is only the surface of water. */
    public record Spot(BlockPos feet, boolean wet, double score) {}

    /** A spot in the real world, and how good it is, 0..1. */
    public record Stand(BlockPos feet, double quality) {}

    /** The eight ways a spot is measured in, as unit steps. */
    private static final int[][] WAYS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    /** Heights between the biome samples that say whether a column holds the biome at all. */
    private static final int BAND = 8;
    /** Blocks between a spot and the neighbours that say whether it stands on land or on a spike. */
    private static final int NEIGHBOUR = 6;
    /** Blocks between columns when only narrow ledges are left to find. */
    private static final int LEDGE = 3;
    /** The best spots whose neighbours are looked at. */
    private static final int SHORTLIST = 48;

    /** Finds spots of one biome (or, with none, of the ground below the sky layer) round a point. Reads no chunk. */
    public static final class Plan implements Runnable {
        private final ServerLevel level;
        private final ChunkGenerator generator;
        private final RandomState random;
        private final BiomeSource biomes;
        @Nullable private final Holder<Biome> biome;
        @Nullable private final SkySolid sky;
        private final int x, z, radius, step, inside, tries, min, max, noiseMax;
        private volatile List<Spot> spots = List.of();
        private volatile double progress;
        /** Set once the biome has turned out to hold no ground: any biome's will do. */
        private volatile boolean anywhere;
        volatile boolean cancelled;

        public Plan(ServerLevel level, @Nullable Holder<Biome> biome, int x, int z) {
            this.level = level;
            this.generator = level.getChunkSource().getGenerator();
            this.random = level.getChunkSource().randomState();
            this.biomes = generator.getBiomeSource();
            this.biome = biome;
            // The sky's islands are placed after the noise: their shapes are asked for themselves.
            this.sky = biome != null && biomes instanceof ClusterBiomeSource && SkyConfig.islands()
                    ? new SkySolid(EndLattice.get(level.getServer()), SkyConfig.layout()) : null;
            this.x = x;
            this.z = z;
            this.radius = LocateConfig.landingRadius();
            this.step = LocateConfig.landingStep();
            this.inside = LocateConfig.landingInside();
            this.tries = LocateConfig.landingTries();
            this.min = level.getMinBuildHeight();
            this.max = level.getMaxBuildHeight();
            this.noiseMax = Math.min(max, generator.getMinY() + generator.getGenDepth());
        }

        /** The spots found, best first, no two in one chunk; water only where there is no ground. */
        public List<Spot> spots() {
            return spots;
        }

        double progress() {
            return progress;
        }

        @Override
        public void run() {
            List<Spot> dry = new ArrayList<>(), wet = new ArrayList<>();
            walk(step, radius, dry, wet);
            // A place of narrow ledges only (the Inverted Shelf) slips through that grid: look close by, column by column.
            if (dry.isEmpty() && wet.isEmpty() && biome != null) walk(LEDGE, Math.min(radius, step * 32), dry, wet);
            // Nothing to stand on in it at all (an Inverted Shelf with no ledges): the nearest ground of whatever biome.
            if (dry.isEmpty() && wet.isEmpty() && biome != null) {
                anywhere = true;
                walk(step, Math.min(radius, step * 16), dry, wet);
            }
            spots = rank(dry.isEmpty() ? wet : dry);
            progress = 1;
        }

        /** Rings of columns out to {@code radius}, until there is enough to choose from. */
        private void walk(int step, int radius, List<Spot> dry, List<Spot> wet) {
            Set<Long> chunks = new HashSet<>();
            // Close rings are walked finely; the farther out, the coarser.
            for (int r = 0, s = step; r <= radius && !cancelled; r += s) {
                progress = r / (double) Math.max(1, radius);
                if (r >= step * 48) s = step * 4;
                else if (r >= step * 16) s = step * 2;
                int ring = r, sides = r == 0 ? 1 : 8 * Math.ceilDiv(r, s);
                List<Spot> found = IntStream.range(0, sides).parallel().mapToObj(i -> {
                    int[] o = onRing(ring, i, sides);
                    return column(x + o[0], z + o[1]);
                }).filter(Objects::nonNull).toList();
                for (Spot f : found) {
                    (f.wet() ? wet : dry).add(f);
                    // Enough is a few chunks well inside the biome (anywhere, once the near rings are done).
                    if (!f.wet() && (step != LEDGE && r >= step * 16 || biome == null || step == LEDGE && inside(f.feet()) > 0 || inside(f.feet()) >= 0.75))
                        chunks.add(net.minecraft.world.level.ChunkPos.asLong(f.feet()));
                }
                if (chunks.size() >= tries) break;
                if (dry.isEmpty() && !wet.isEmpty() && r >= step * 16) break; // a place that is all water
            }
        }

        private List<Spot> rank(List<Spot> in) {
            List<Spot> first = in.stream().parallel().map(s -> new Spot(s.feet(), s.wet(),
                    2 * inside(s.feet()) - (biome == null || anywhere ? 4.0 : 1.0) * Math.hypot(s.feet().getX() - x, s.feet().getZ() - z) / radius))
                    .sorted(Comparator.comparingDouble(Spot::score).reversed()).limit(SHORTLIST).toList();
            List<Spot> all = new ArrayList<>(first.stream().parallel().map(s -> new Spot(s.feet(), s.wet(), s.score() + land(s))).toList());
            all.sort(Comparator.comparingDouble(Spot::score).reversed());
            Set<Long> taken = new HashSet<>();
            all.removeIf(s -> !taken.add(net.minecraft.world.level.ChunkPos.asLong(s.feet())));
            return List.copyOf(all.subList(0, Math.min(tries, all.size())));
        }

        /** Offset {@code i} of {@code n} evenly spaced ones along the square ring {@code r} blocks out. */
        private static int[] onRing(int r, int i, int n) {
            if (r == 0) return new int[] {0, 0};
            int along = (int) ((long) i * 8 * r / n), side = along / (2 * r), off = along % (2 * r);
            return switch (side) {
                case 0 -> new int[] {-r + off, -r};
                case 1 -> new int[] {r, -r + off};
                case 2 -> new int[] {r - off, r};
                default -> new int[] {-r, r - off};
            };
        }

        private boolean in(int bx, int by, int bz) {
            return biome == null || anywhere || biomes.getNoiseBiome(bx >> 2, by >> 2, bz >> 2, random.sampler()).equals(biome);
        }

        /** How far inside the biome a spot lies at its own height, 0..1 of {@code landingInside} (its nearest edge counts). */
        private double inside(BlockPos p) {
            if (biome == null) return 0;
            for (int d = 4; d <= inside; d += 4)
                for (int[] w : WAYS) {
                    double k = w[0] != 0 && w[1] != 0 ? Math.sqrt(0.5) : 1;
                    if (!in(p.getX() + (int) (w[0] * d * k), p.getY(), p.getZ() + (int) (w[1] * d * k))) return (d - 4) / (double) inside;
                }
            return 1;
        }

        /** The share of a spot's neighbours with ground near its height. */
        private double land(Spot s) {
            int n = 0;
            for (int[] w : WAYS) {
                Spot o = column(s.feet().getX() + w[0] * NEIGHBOUR, s.feet().getZ() + w[1] * NEIGHBOUR);
                if (o != null && o.wet() == s.wet() && Math.abs(o.feet().getY() - s.feet().getY()) <= 4) n++;
            }
            return n / (double) WAYS.length;
        }

        /** The highest place to stand in the biome in this column, or the water's top where that is higher; null without either. */
        @Nullable
        private Spot column(int bx, int bz) {
            boolean low = biome == null, high = false;
            if (biome != null)
                for (int y = min; y < max && !(low && high); y += BAND)
                    if (!(y < noiseMax ? low : high) && in(bx, y, bz)) {
                        if (y < noiseMax) low = true;
                        else high = true;
                    }
            if (high && sky != null && !anywhere) {
                int top;
                synchronized (sky) {
                    top = sky.top(bx, bz);
                }
                if (top != Integer.MIN_VALUE && top + 3 < max && in(bx, top + 1, bz)) return new Spot(new BlockPos(bx, top + 1, bz), false, 0);
            }
            if (!low) return null;
            NoiseColumn c = generator.getBaseColumn(bx, bz, level, random);
            for (int y = Math.min(noiseMax, max - 3); y > min; y--) {
                BlockState floor = c.getBlock(y - 1);
                if (floor.isAir() || !c.getBlock(y).isAir() || !c.getBlock(y + 1).isAir()) continue;
                if (floor.getFluidState().isEmpty()) {
                    if (in(bx, y, bz)) return new Spot(new BlockPos(bx, y, bz), false, 0);
                } else if (!harmful(floor) && in(bx, y - 1, bz)) return new Spot(new BlockPos(bx, y - 1, bz), true, 0); // never a cave under a sea
            }
            return null;
        }
    }

    /** A place at least this good is taken without looking at the next ({@link Stand#quality}); each spot looked at in vain lowers it by {@code SETTLED}. */
    static final double GOOD = 0.7, SETTLED = 0.1;
    /** Blocks up and down that a planned spot may be off by: what grows and is built there isn't in the plan. */
    static final int SETTLE_UP = 12;

    /** Goes through a finished plan's spots against the real world, one a {@link #step}, until one is good. Server thread. */
    public static final class Visit {
        private final Plan plan;
        private int at;
        @Nullable private Stand best;
        @Nullable private BlockPos water;
        /** Ground by the first spot, when that is just over the biome's edge or the biome has none: better than nothing. */
        @Nullable private Stand edge;

        public Visit(Plan plan) {
            this.plan = plan;
        }

        /** Generates and looks at the next spot; true once there is nothing more to look at. */
        public boolean step() {
            if (at >= plan.spots.size()) return true;
            Spot s = plan.spots.get(at++);
            if (s.wet()) {
                water = surface(plan.level, s.feet());
                // the plan doesn't know what freezes over
                if (water == null && best == null) best = settle(plan.level, s.feet(), LocateConfig.landingSettle(), 2, plan.anywhere ? null : plan.biome);
                return water != null || best != null || at >= plan.spots.size();
            }
            Stand stand = plan.anywhere ? null : settle(plan.level, s.feet(), LocateConfig.landingSettle(), SETTLE_UP, plan.biome);
            if (stand == null && edge == null) edge = settle(plan.level, s.feet(), LocateConfig.landingSettle(), SETTLE_UP, null);
            // A later spot (farther, or nearer an edge) must be clearly better.
            if (stand != null && (best == null || stand.quality() > best.quality() + SETTLED)) best = stand;
            return best != null && best.quality() >= GOOD - SETTLED * (at - 1) || at >= plan.spots.size();
        }

        /** Where to put the player: the best ground, else water; null when there is neither. */
        @Nullable
        public BlockPos feet() {
            return best != null ? best.feet() : water != null ? water : edge != null ? edge.feet() : null;
        }

        /** Whether {@link #feet} is only beside the biome. */
        public boolean outside() {
            return best == null && water == null && edge != null;
        }

        /** The best ground found, null when there is only water or nothing. */
        @Nullable
        public Stand ground() {
            return best;
        }
    }

    // ---- the real blocks (server thread; makes the chunks it looks at)

    /** The best place to stand within {@code reach} blocks of {@code at} and {@code up} blocks up or down, in {@code biome} if given. */
    @Nullable
    public static Stand settle(ServerLevel level, BlockPos at, int reach, int up, @Nullable Holder<Biome> biome) {
        load(level, at, reach + 2);
        Stand best = null;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++)
                for (int dy = -up; dy <= up; dy++) {
                    p.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
                    double off = 0.02 * Math.hypot(dx, dz) + 0.03 * Math.abs(dy);
                    if (best != null && 1 - off <= best.quality()) continue; // could not beat it
                    if (!canStand(level, p) || biome != null && !level.getBiome(p).equals(biome)) continue;
                    double q = quality(level, p) - off;
                    if (best == null || q > best.quality()) best = new Stand(p.immutable(), q);
                }
        return best;
    }

    /** The top of the water at a planned water spot, null when the real one is not open water. */
    @Nullable
    public static BlockPos surface(ServerLevel level, BlockPos at) {
        level.getChunk(at.getX() >> 4, at.getZ() >> 4);
        for (int dy : new int[] {0, 1, -1, 2, -2, 3, -3}) {
            BlockPos p = at.above(dy);
            if (!level.getFluidState(p).isEmpty() && !harmful(level.getBlockState(p)) && open(level, p.above()) && open(level, p.above(2))) return p;
        }
        return null;
    }

    static void load(ServerLevel level, BlockPos at, int reach) {
        for (int cx = at.getX() - reach >> 4; cx <= at.getX() + reach >> 4; cx++)
            for (int cz = at.getZ() - reach >> 4; cz <= at.getZ() + reach >> 4; cz++) level.getChunk(cx, cz);
    }

    /** Level ground round the feet counts most, then headroom. */
    static double quality(ServerLevel level, BlockPos feet) {
        int flat = 0, head = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                for (int dy = 1; dy >= -1; dy--)
                    if (canStand(level, p.setWithOffset(feet, dx, dy, dz))) {
                        flat++;
                        break;
                    }
            }
        while (head < 4 && open(level, p.setWithOffset(feet, 0, head, 0))) head++;
        return 0.8 * flat / 24 + 0.2 * head / 4;
    }

    /** Whether a step or two from here is a fall that hurts. */
    static boolean byADrop(ServerLevel level, BlockPos feet) {
        int drop = LocateConfig.landingDrop();
        for (int[] w : WAYS) {
            int dy = 1;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            while (dy > -drop && level.getBlockState(p.setWithOffset(feet, 2 * w[0], dy, 2 * w[1])).getCollisionShape(level, p).isEmpty()) dy--;
            if (dy == -drop) return true;
        }
        return false;
    }

    /** Solid, dry, harmless ground under two blocks of room. */
    static boolean canStand(ServerLevel level, BlockPos feet) {
        if (feet.getY() <= level.getMinBuildHeight() || feet.getY() >= level.getMaxBuildHeight() - 2) return false;
        BlockPos under = feet.below();
        BlockState below = level.getBlockState(under);
        return !below.isAir() && below.getFluidState().isEmpty() && !harmful(below) && !below.is(BlockTags.LEAVES)
                && below.isFaceSturdy(level, under, Direction.UP) && open(level, feet) && open(level, feet.above());
    }

    private static boolean open(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || s.getFluidState().isEmpty() && !harmful(s) && s.getCollisionShape(level, p).isEmpty();
    }

    /** What hurts, holds, throws or carries off whoever arrives in it or on it. */
    private static boolean harmful(BlockState s) {
        Block b = s.getBlock();
        if (b instanceof Portal || b instanceof RiftGateBlock || b instanceof VoidWellBlock || b instanceof DimensionalTearBlock
                || b instanceof TearspoutBlock || b instanceof VoidTearsBlock || b instanceof SporePuffBlock) return true;
        return s.is(BlockTags.FIRE) || s.is(BlockTags.CAMPFIRES) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.CACTUS) || s.is(Blocks.LAVA)
                || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.WITHER_ROSE) || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.COBWEB);
    }
}
