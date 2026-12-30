package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.MarginConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.WellCauseways;
import io.github.rowena151.endoverhaul.patchbiome.PatchLand;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * What is left of the roads: the builders' stone roads to the dungeons ({@link io.github.rowena151.endoverhaul.lattice.StoneRoads}), with a lit stop halfway,
 * and the First's along their causeways (Dec 21, rebuilt Dec 22): once one bridge ran from well to well;
 * now each stepping stone carries a paved span of it, worn through in places, and at either end the foot of the arch that
 * once sprang to the next stone, snapped off over the void. A pair of pylons stands by the road on each stone, tops level,
 * some broken: from the side they are what makes one line of the chain. Every
 * {@code margin.causewayWaymarkEvery}-th has a milestone instead, with an End Rod on its top. The stones come from
 * {@link CausewayStones} (seed maths); a span reaches at most {@link #REACH} blocks from its stone's middle, and each chunk
 * lays the part of it in its own columns, so it comes out alike in whatever order they are made (C2ME safe).
 */
public class CausewayWaymarkFeature extends Feature<NoneFeatureConfiguration> {
    /** Farthest a span reaches from its stone's middle: with its width it stays inside the next chunk. */
    static final int REACH = 14;
    private static final net.neoforged.neoforge.registries.DeferredHolder<Block, ? extends Block> LAMP = io.github.rowena151.endoverhaul.registry.ModTearPond.TEAL_FROGLIGHT;
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> URN = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, io.github.rowena151.endoverhaul.EndOverhaul.id("pots/waystone"));
    /** The road's half width, and where its purpur kerb begins: the kerb is what shows the way on End Stone from afar. */
    private static final double HALF = 2.5, KERB = 1.5;
    /** Half the least gap left between two spans, in blocks. */
    private static final double GAP = 2;

    public CausewayWaymarkFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        int cx = ctx.origin().getX() >> 4, cz = ctx.origin().getZ() >> 4, x0 = cx << 4, z0 = cz << 4;
        var spans = CausewayStones.spans(EndLattice.forSeed(level.getSeed()), x0 - REACH, z0 - REACH, x0 + 15 + REACH, z0 + 15 + REACH, MarginConfig.causewayWaymarkEvery());
        if (spans.isEmpty()) return false;
        var built = PatchLand.built(level, cx, cz);
        if (LANDS.size() > 4096) LANDS.clear();
        Lay lay = new Lay(level, ctx.chunkGenerator(), cx, cz, built == null ? List.of() : built);
        for (var s : spans) {
            int x = (int) Math.floor(s.stone().x()), z = (int) Math.floor(s.stone().z());
            int y = lay.land(x, z);
            if (y == NONE || EyrieGen.onWildNest(level.getSeed(), x, z, REACH)) continue;
            Roll roll = new Roll(level.getSeed() ^ BlockPos.asLong(x, s.k(), z));
            boolean paved = s.stop() || s.milestone() || roll.of(1, 0) < MarginConfig.causewayRoadShare();
            if (paved) road(lay, s, x, y, z, roll);
            if (s.stop()) stop(lay, s, x, z, roll);
            else if (s.milestone()) milestone(lay, s, x, z, roll);
            else if (paved) pylons(lay, s, x, y, z, roll);
        }
        return lay.any;
    }

    /** No ground. */
    private static final int NONE = Integer.MIN_VALUE;

    private record Column(long seed, int x, int z) {}

    /** {@link Lay#land} of the few columns a span asks for: each takes about half a millisecond to work out, and up to four chunks want the same ones. */
    private static final ConcurrentHashMap<Column, Integer> LANDS = new ConcurrentHashMap<>();

    /** Forgets the heights ({@link WorldGenCaches}). */
    static void clearCaches() {
        LANDS.clear();
    }

    /**
     * One chunk's share of the spans. Where a span goes is worked out from the land as the noise made it ({@link #land}),
     * the same from every chunk; its blocks are laid only in this chunk's own columns, on the ground as it now is
     * ({@link #top}). So a span comes out alike whichever of its chunks is made first.
     */
    private static final class Lay {
        final WorldGenLevel level;
        final ChunkGenerator gen;
        final RandomState noise;
        final int cx, cz;
        final List<BoundingBox> built;
        boolean any;

        Lay(WorldGenLevel level, ChunkGenerator gen, int cx, int cz, List<BoundingBox> built) {
            this.level = level;
            this.gen = gen;
            noise = level.getLevel().getChunkSource().randomState(); // set once with the world, so any thread may read it
            this.cx = cx;
            this.cz = cz;
            this.built = built;
        }

        boolean own(int x, int z) {
            return x >> 4 == cx && z >> 4 == cz;
        }

        /**
         * The y of the land's top block as the noise makes it, before anything is cut or built; NONE over the void. Asked of
         * the generator, not the region: even the world-gen heightmap follows what a neighbour's features have cut by now.
         */
        int land(int x, int z) {
            return LANDS.computeIfAbsent(new Column(level.getSeed(), x, z), k -> {
                int y = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, noise);
                return y <= level.getMinBuildHeight() + 1 ? NONE : y;
            });
        }

        /** The y of the End Stone ground now in an own column, looked for down from the height the chunk remembers; NONE where something stands on it. */
        int top(int x, int z) {
            int high = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), y = high - 1;
            if (y <= level.getMinBuildHeight() + 1 || !level.getBlockState(new BlockPos(x, high, z)).isAir()) return NONE;
            while (y > high - 8 && level.getBlockState(new BlockPos(x, y, z)).isAir()) y--;
            BlockState ground = level.getBlockState(new BlockPos(x, y, z));
            return ground.is(Blocks.END_STONE) || ground.is(ModGround.SCORCHED_END_STONE.get()) ? y : NONE;
        }

        /** Whether an own column's block is free, and no structure's. */
        boolean open(int x, int y, int z) {
            return level.getBlockState(new BlockPos(x, y, z)).isAir() && !in(x, y, z);
        }

        /** {@link #open}, or with only a small plant on it. */
        boolean bare(int x, int y, int z) {
            BlockPos q = new BlockPos(x, y, z);
            BlockState s = level.getBlockState(q);
            return s.getFluidState().isEmpty() && s.getCollisionShape(level, q).isEmpty() && !in(x, y, z);
        }

        private boolean in(int x, int y, int z) {
            for (BoundingBox b : built) if (b.isInside(x, y, z)) return true;
            return false;
        }

        /** Lays {@code s} if the column is this chunk's own and no structure's. */
        void set(int x, int y, int z, BlockState s) {
            if (own(x, z) && !in(x, y, z)) any |= level.setBlock(new BlockPos(x, y, z), s, Block.UPDATE_CLIENTS);
        }

        /** {@link #set}, into air only. */
        void fill(int x, int y, int z, BlockState s) {
            if (own(x, z) && open(x, y, z)) set(x, y, z, s);
        }

        /** The footing of a post at (x, y, z): brick down to the ground, where that was cut lower since. */
        void footing(int x, int y, int z) {
            set(x, y, z, Blocks.END_STONE_BRICKS.defaultBlockState());
            for (int k = 1; k <= 4; k++) fill(x, y - k, z, Blocks.END_STONE_BRICKS.defaultBlockState());
        }
    }

    /** What sets a road's kerb and posts off from its End Stone Brick: the First's purpur, or the dark slate of the builders who laid the roads to the dungeons. */
    private record Look(Block block, Block slab, Block shaft, Block stairs) {
        static Look of(WellCauseways.Span s) {
            return s.builders() ? new Look(ModGround.VOID_SLATE_BRICKS.get(), ModGround.VOID_SLATE_BRICK_SLAB.get(), ModGround.VOID_SLATE_BRICKS.get(), ModGround.VOID_SLATE_BRICK_STAIRS.get())
                    : new Look(Blocks.PURPUR_BLOCK, Blocks.PURPUR_SLAB, Blocks.PURPUR_PILLAR, Blocks.PURPUR_STAIRS);
        }
    }

    /** The paved span over one stone, level with its middle, and its two snapped ends out over the void. */
    private static void road(Lay lay, WellCauseways.Span s, int cx, int cy, int cz, Roll roll) {
        Look look = Look.of(s);
        for (int way = -1; way <= 1; way += 2) {
            int over = (int) Math.round((0.5 + 0.5 * roll.of(2, way)) * MarginConfig.causewayRoadOverhang()), out = 0;
            // its own half of the way to the next stone and no more, so two spans never meet, whichever chunk comes first
            int cap = (int) Math.max(0, Math.min(REACH - 2, (way < 0 ? s.back() : s.ahead()) / 2 - GAP));
            // where the ground stops along the middle of the road, this way
            for (int t = cap; t > 0 && out == 0; t--) {
                int x = cx + (int) Math.round(s.ux() * t * way), z = cz + (int) Math.round(s.uz() * t * way);
                if (Math.abs(lay.land(x, z) - (long) cy) <= 2) out = t;
            }
            int end = Math.min(cap, out + over);
            for (int dx = -REACH; dx <= REACH; dx++)
                for (int dz = -REACH; dz <= REACH; dz++) {
                    int x = cx + dx, z = cz + dz;
                    if (!lay.own(x, z)) continue;
                    double along = (dx * s.ux() + dz * s.uz()) * way, side = Math.abs(-dx * s.uz() + dz * s.ux());
                    if (along < (way < 0 ? 0.01 : 0) || !paved(s, dx, dz, way, end, roll)) continue;
                    int y = lay.top(x, z);
                    boolean kerb = side > KERB;
                    BlockState brick = kerb ? look.block.defaultBlockState() : roll.of(5 + dx * 37, dz) < 0.25 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState();
                    if (y != NONE && Math.abs(y - cy) <= 1) {
                        // on the stone: laid flush with the ground, worn through to it in patches
                        if (along <= 2 || roll.patch(dx, dz) <= 0.72) lay.set(x, y, z, brick);
                    } else if (along > out - 2 && lay.open(x, cy, z)) {
                        // past the stone's edge: a deck on the level of its middle, thick by the stone and thin at the tip
                        boolean thin = along > out + 2;
                        lay.set(x, cy, z, thin ? (kerb ? look.slab : Blocks.END_STONE_BRICK_SLAB).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP) : brick);
                        // under it the foot of the arch, deep where it springs from the stone and thinning out to the break
                        double left = Math.min(1, Math.max(0, (end - along) / Math.max(1, end - out)));
                        int deep = (int) Math.round(MarginConfig.causewayArchDepth() * left * left);
                        // where the ground lies just under the deck it stands on it (a worn shore, 2026-12-24: paving hung alone over a dip)
                        if (y != NONE && y < cy) deep = Math.max(deep, cy - y <= 5 ? cy - y : 0);
                        for (int k = 1; k <= deep && lay.open(x, cy - k, z); k++) lay.set(x, cy - k, z, Blocks.END_STONE_BRICKS.defaultBlockState());
                    }
                }
            // a kerb stone or two still standing by the road
            for (int n = 0; n < 2; n++) {
                double t = Math.min(cap, 2 + roll.of(7 + n, way) * Math.max(1, out - 3)), w = n == 0 ? 3.4 : -3.4;
                int x = cx + (int) Math.round(s.ux() * t * way - s.uz() * w), z = cz + (int) Math.round(s.uz() * t * way + s.ux() * w);
                if (!lay.own(x, z)) continue;
                int y = lay.top(x, z);
                if (y != NONE && Math.abs(y - cy) <= 1 && roll.of(9 + n, way) < 0.7)
                    lay.fill(x, y + 1, z, n == 0 ? Blocks.END_STONE_BRICK_WALL.defaultBlockState() : Blocks.END_STONE_BRICK_SLAB.defaultBlockState());
            }
        }
    }

    /**
     * Whether the road that ends at {@code end} still has the paving at (dx, dz) from its stone's middle. The snapped end is
     * ragged: each of its last columns breaks off where it will, and one whose neighbours toward the stone are gone went with them.
     */
    private static boolean paved(WellCauseways.Span s, int dx, int dz, int way, int end, Roll roll) {
        double along = (dx * s.ux() + dz * s.uz()) * way;
        if (Math.abs(-dx * s.uz() + dz * s.ux()) > HALF || along > end - roll.of(3 + dx * 31, dz) * 2) return false;
        if (along <= end - 2) return true;
        int bx = (int) Math.signum(s.ux() * way), bz = (int) Math.signum(s.uz() * way);
        return bx != 0 && paved(s, dx - bx, dz, way, end, roll) || bz != 0 && paved(s, dx, dz - bz, way, end, roll);
    }

    /** Two pylons facing each other over the road, their caps at one height whatever the ground does. */
    private static void pylons(Lay lay, WellCauseways.Span s, int cx, int cy, int cz, Roll roll) {
        Look look = Look.of(s);
        int high = MarginConfig.causewayPylonHeight();
        for (int side = -1; side <= 1 && high > 0; side += 2) {
            int x = cx + (int) Math.round(-s.uz() * 3.6 * side), z = cz + (int) Math.round(s.ux() * 3.6 * side), y = lay.land(x, z);
            if (y == NONE || Math.abs(y - cy) > 3) continue;
            boolean broken = roll.of(13, side) < 0.35;
            int to = broken ? y + 2 + (int) (roll.of(15, side) * 2) : cy + high;
            lay.footing(x, y, z);
            lay.fill(x, y + 1, z, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
            for (int k = y + 2; k <= to; k++) lay.fill(x, k, z, look.shaft.defaultBlockState());
            if (broken) continue;
            // a cap that reaches in over the road, where the pair once held something between them
            lay.fill(x, to + 1, z, look.block.defaultBlockState());
            Direction in = Direction.getNearest(s.uz() * side, 0, -s.ux() * side);
            lay.fill(x + in.getStepX(), to + 1, z + in.getStepZ(), look.stairs.defaultBlockState().setValue(StairBlock.FACING, in.getOpposite()).setValue(StairBlock.HALF, Half.TOP));
        }
    }

    /**
     * The stop halfway along a stone road: a lamp post either side of the road, and by one of them a bench of slabs and an urn that
     * somebody who meant to come back this way left.
     */
    private static void stop(Lay lay, WellCauseways.Span s, int cx, int cz, Roll roll) {
        BlockState brick = Blocks.END_STONE_BRICKS.defaultBlockState(), dark = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        int seat = roll.of(17, 0) < 0.5 ? -1 : 1; // the side with the bench and the urn; the other where this one has no room
        if (!seats(lay, s, cx, cz, seat)) seat = -seat;
        for (int side = -1; side <= 1; side += 2) {
            int x = cx + (int) Math.round(-s.uz() * 5 * side), z = cz + (int) Math.round(s.ux() * 5 * side), y = lay.land(x, z);
            if (y == NONE) continue;
            Direction in = Direction.getNearest(s.uz() * side, 0, -s.ux() * side);
            lay.footing(x, y, z);
            lay.set(x, y + 1, z, dark);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int fx = x + d.getStepX(), fz = z + d.getStepZ();
                if (lay.own(fx, fz) && lay.top(fx, fz) == y) lay.fill(fx, y + 1, fz, Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, d.getOpposite()));
            }
            for (int k = 2; k <= 5; k++) lay.set(x, y + k, z, k == 4 ? dark : brick);
            lay.set(x, y + 6, z, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
            lay.set(x, y + 7, z, Blocks.END_STONE_BRICK_SLAB.defaultBlockState());
            // an arm over the road, with the lamp hung from it; a crystal of the Shelf may have grown there before
            int ax = x + in.getStepX(), az = z + in.getStepZ();
            lay.set(ax, y + 6, az, Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, in.getOpposite()).setValue(StairBlock.HALF, Half.TOP));
            lay.set(ax, y + 5, az, Blocks.CHAIN.defaultBlockState());
            lay.set(ax, y + 4, az, LAMP.get().defaultBlockState());
            if (side == seat) left(lay, x, y, z, in, roll);
        }
    }

    /** Whether the stop's post on this side has level land beside it for {@link #left}. */
    private static boolean seats(Lay lay, WellCauseways.Span s, int cx, int cz, int side) {
        int x = cx + (int) Math.round(-s.uz() * 5 * side), z = cz + (int) Math.round(s.ux() * 5 * side), y = lay.land(x, z);
        Direction in = Direction.getNearest(s.uz() * side, 0, -s.ux() * side);
        return y != NONE && (beside(lay, x, y, z, in.getClockWise()) || beside(lay, x, y, z, in.getCounterClockWise()));
    }

    private static boolean beside(Lay lay, int x, int y, int z, Direction along) {
        int far = lay.land(x + along.getStepX() * 4, z + along.getStepZ() * 4);
        return far != NONE && Math.abs(far - y) <= 2;
    }

    /** The bench and the urn by the lamp post at (x, y, z), on whichever hand of it there is ground. */
    private static void left(Lay lay, int x, int y, int z, Direction in, Roll roll) {
        for (Direction along : new Direction[] {in.getClockWise(), in.getCounterClockWise()}) {
            if (!beside(lay, x, y, z, along)) continue;
            for (int n = 2; n <= 4; n++) {
                int bx = x + along.getStepX() * n, bz = z + along.getStepZ() * n;
                if (!lay.own(bx, bz)) continue;
                BlockPos at = null; // the lowest free block over the ground as it now is, whatever grows on it
                for (int k = y - 2; k <= y + 4 && at == null; k++) {
                    BlockPos q = new BlockPos(bx, k, bz);
                    if (lay.bare(bx, k, bz) && lay.level.getBlockState(q.below()).isFaceSturdy(lay.level, q.below(), Direction.UP)) at = q;
                }
                if (at == null) continue;
                if (n < 4) lay.set(bx, at.getY(), bz, Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, in.getOpposite()));
                else {
                    lay.set(bx, at.getY(), bz, ModEndStone.FIRST_URN.get().defaultBlockState());
                    net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(lay.level, net.minecraft.util.RandomSource.create(roll.seed() + 1), at, URN);
                }
            }
            return;
        }
    }

    /** A milestone beside the road: a carved block on a stepped foot, a shaft and an End Rod on its top. */
    private static void milestone(Lay lay, WellCauseways.Span s, int cx, int cz, Roll roll) {
        Look look = Look.of(s);
        for (int side : roll.of(11, 0) < 0.5 ? new int[] {-1, 1} : new int[] {1, -1})
            for (double off = 4; off <= 5; off++) {
                int x = cx + (int) Math.round(-s.uz() * off * side), z = cz + (int) Math.round(s.ux() * off * side), y = lay.land(x, z);
                if (y == NONE) continue;
                lay.footing(x, y, z);
                lay.set(x, y + 1, z, Blocks.END_STONE_BRICKS.defaultBlockState());
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int fx = x + d.getStepX(), fz = z + d.getStepZ();
                    if (lay.own(fx, fz) && lay.top(fx, fz) == y) lay.fill(fx, y + 1, fz, Blocks.END_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, d.getOpposite()));
                }
                for (int k = 2; k <= 4; k++) lay.set(x, y + k, z, look.shaft.defaultBlockState());
                lay.set(x, y + 5, z, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
                lay.set(x, y + 6, z, Blocks.END_ROD.defaultBlockState());
                return;
            }
    }

    /** Seeded numbers of one span, the same whatever order its blocks are laid in. */
    private record Roll(long seed) {
        /** A number in [0, 1) for (a, b). */
        double of(int a, int b) {
            long h = seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL);
            h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
            h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
            return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
        }

        /** The wear at (x, z): patches about three blocks across, not single blocks. */
        double patch(int x, int z) {
            return of(100 + Math.floorDiv(x, 3), Math.floorDiv(z, 3));
        }
    }
}
