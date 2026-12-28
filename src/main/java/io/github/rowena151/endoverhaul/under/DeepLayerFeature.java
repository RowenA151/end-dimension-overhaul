package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.config.InvertedShelfConfig;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import io.github.rowena151.endoverhaul.patchbiome.InvertedShelfFeature;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.terrain.Fang;
import io.github.rowena151.endoverhaul.terrain.MossPatches;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Dresses the deep layer, once per chunk (placed with no height and no biome filter): the Tearspout columns of the
 * chunk's spout slabs (from the sea up through the slab's hole to the spray crown) and its Great Spout (from the sea up
 * past a big island's rim to its top), Hoard Crystal veins exposed on slab rims, and now and then a one-block tear pool
 * on a slab top (a sealed slate floor: only wet). Spout centres stay 3 blocks inside their chunk, so every write is in
 * the chunk; reads round a Great Spout stay within the 3x3 window. Thread safe: works on the WorldGenLevel it is given.
 */
public class DeepLayerFeature extends Feature<NoneFeatureConfiguration> {
    public DeepLayerFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Spouts and Great Spouts placed so far (diagnostics for the smoke test; never read by world gen). */
    public static final java.util.concurrent.atomic.AtomicIntegerArray STATS = new java.util.concurrent.atomic.AtomicIntegerArray(2);
    public static final java.util.concurrent.ConcurrentLinkedDeque<BlockPos> SPOUTS = new java.util.concurrent.ConcurrentLinkedDeque<>();

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        DeepLayer.Settings s = UnderConfig.deepLayer();
        if (l == null || !s.enabled()) return false;
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        int chunkX = ctx.origin().getX() >> 4, chunkZ = ctx.origin().getZ() >> 4;
        DeepLayer layer = DeepLayerDensity.layer(l);
        boolean any = false;
        int sea = VoidTearsBlock.SEA_LEVEL;
        // Born with the quiet look the seeded life asks for (life catch-up's rule; the live life moves it after).
        BlockState spout = io.github.rowena151.endoverhaul.life.LifeRules.deepLook(ModUnder.TEARSPOUT.get().defaultBlockState(),
                EndBiomes.potential(l, (chunkX << 4) + 8, (chunkZ << 4) + 8));
        for (DeepLayer.Slab sl : layer.spoutsIn(chunkX, chunkZ))
            any |= column(level, sl.sx(), sl.sz(), sea, (int) Math.floor(layer.rimTop(sl)) + sl.crown(), s.spoutRadius(), spout);
        int[] g = layer.greatIn(chunkX, chunkZ);
        if (g.length > 0) {
            int top = sea, reach = UnderConfig.greatSpoutReach();
            for (int k = 0; k < 16; k++) {
                double a = k * Math.PI / 8;
                int x = g[0] + (int) Math.round(Math.cos(a) * reach), z = g[1] + (int) Math.round(Math.sin(a) * reach);
                if (level.hasChunk(x >> 4, z >> 4)) top = Math.max(top, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z));
            }
            if (top > sea + 8 && column(level, g[0], g[1], sea, Math.min(level.getMaxBuildHeight() - 2, top + 1), s.spoutRadius(), spout)) {
                any = true;
                STATS.incrementAndGet(1);
            }
        }
        int x0 = chunkX << 4, z0 = chunkZ << 4;
        List<SunkRing.Site> rings = SunkRing.in(l, x0, z0, x0 + 15, z0 + 15);
        List<FallenCrags.Site> crags = FallenCrags.in(l, x0, z0, x0 + 15, z0 + 15);
        any |= dress(level, l, layer, x0, z0, rings, crags, r);
        any |= FallenCrags.build(level, l, crags, x0, z0);
        any |= hearts(level, layer, x0, z0);
        any |= SunkRing.build(level, rings, x0, z0);
        any |= SunkRing.trails(level, l, x0, z0);
        any |= HangingWatersDressing.dress(level, l, x0, z0, r);
        any |= io.github.rowena151.endoverhaul.boneshoals.BoneShoals.dress(level, l, x0, z0, r);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int t = 0; t < UnderConfig.hoardVeinTries(); t++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
            boolean roll = r.nextDouble() < UnderConfig.hoardVeinChance();
            for (int y = (int) Math.ceil(layer.ceiling()); y >= s.bottomMin(); y--) {
                if (!slate(level.getBlockState(m.set(x, y, z)))) continue;
                Direction open = null;
                for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(m.set(x, y, z).move(d)).isAir()) open = d;
                if (open == null) continue;
                if (roll) {
                    int n = 1 + r.nextInt(3);
                    for (int k = 0; k < n; k++) {
                        m.set(x, y, z).move(open.getOpposite(), k);
                        if ((m.getX() >> 4) == chunkX && (m.getZ() >> 4) == chunkZ && slate(level.getBlockState(m))) level.setBlock(m, HoardCrystalBlock.natural(level.getSeed(), m), Block.UPDATE_CLIENTS);
                    }
                    any = true;
                }
                break;
            }
        }
        if (r.nextDouble() < UnderConfig.poolChance()) any |= pool(level, x0, z0, s, (int) Math.ceil(layer.ceiling()), r);
        return any;
    }

    private static final java.util.concurrent.ConcurrentHashMap<Long, MossPatches> MOSS = new java.util.concurrent.ConcurrentHashMap<>();

    /** The undersides' own patches: never the tops' shapes seen again from below. */
    private static final java.util.concurrent.ConcurrentHashMap<Long, MossPatches> KEEL_MOSS = new java.util.concurrent.ConcurrentHashMap<>();

    private static MossPatches keelMoss(long seed) {
        if (KEEL_MOSS.size() > 8) KEEL_MOSS.clear();
        return KEEL_MOSS.computeIfAbsent(seed, k -> new MossPatches(k ^ 0x4B45454CL, UnderConfig.keelMossCover(), UnderConfig.abyssMossPatchScale()));
    }

    private static MossPatches moss(long seed) {
        if (MOSS.size() > 8) MOSS.clear();
        return MOSS.computeIfAbsent(seed, k -> new MossPatches(k, UnderConfig.abyssMossCover(), UnderConfig.abyssMossPatchScale(), UnderConfig.sprayMossCover()));
    }

    /** Where a shoal's top lies broken: patches of cobbled slate. */
    private static final java.util.concurrent.ConcurrentHashMap<Long, MossPatches> SCREE = new java.util.concurrent.ConcurrentHashMap<>();

    private static MossPatches scree(long seed) {
        if (SCREE.size() > 8) SCREE.clear();
        return SCREE.computeIfAbsent(seed, k -> new MossPatches(k ^ 0x5C4EEL, UnderConfig.screeCover(), 6));
    }

    /**
     * Dresses the chunk's shoal tops and undersides from the pure columns: Abyss Moss in patches (thick round spout holes),
     * End Rods on drip tips, Driftvine and now and then an Upfall Cluster on open undersides, a mossy tide line on the sea
     * stacks, and a slate needle or two on the tops. Writes only this chunk's columns (a needle keeps a block inside it).
     */
    private static boolean dress(WorldGenLevel level, ClusterLattice l, DeepLayer layer, int x0, int z0, List<SunkRing.Site> rings, List<FallenCrags.Site> crags, RandomSource r) {
        MossPatches patches = moss(l.seed()), keel = keelMoss(l.seed()), scree = scree(l.seed());
        BlockState mossState = ModUnder.ABYSS_MOSS.get().defaultBlockState();
        double reach = UnderConfig.sprayMossReach();
        List<int[]> holes = new ArrayList<>();
        int cx = x0 >> 4, cz = z0 >> 4;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (DeepLayer.Slab sl : layer.spoutsIn(cx + dx, cz + dz)) holes.add(new int[] {sl.sx(), sl.sz()});
        double life = EndBiomes.potential(l, x0 + 8, z0 + 8);
        mossState = io.github.rowena151.endoverhaul.life.LifeRules.deepLook(mossState, life);
        double vine = UnderConfig.driftvineChance() * (1 - UnderConfig.driftvineLifeShare() + UnderConfig.driftvineLifeShare() * life), cluster = UnderConfig.upfallClusterChance(), rod = UnderConfig.dripRodChance();
        double berries = InvertedShelfConfig.berryShare() * life;
        int vMin = UnderConfig.driftvineMin(), vMax = UnderConfig.driftvineMax();
        int sea = layer.forms().seaLevel(), tide = UnderConfig.tideMossHeight();
        double tideSpray = UnderConfig.tideMossSpray();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(), n = new BlockPos.MutableBlockPos();
        DeepLayer.Column col = new DeepLayer.Column();
        int[] tops = new int[256];
        java.util.Arrays.fill(tops, Integer.MIN_VALUE);
        boolean any = false;
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4);
            layer.column(x, z, col);
            // the Hushed Shoals: sculk takes the rock, and there is no moss and no light on it
            if ((col.n > 0 || col.stack != null) && HushedShoals.in(l, x, z)) {
                double high = col.stack == null ? sea : col.stackTop;
                for (int k = 0; k < col.n; k++) {
                    high = Math.max(high, col.hi[k]);
                    int top = (int) Math.ceil(col.hi[k]) - 1;
                    if (top > tops[i] && slateOnly(level.getBlockState(m.set(x, top, z)))) tops[i] = top;
                }
                any |= HushedShoals.grow(level, HushedShoals.patches(l.seed()), x, z, sea, (int) Math.ceil(high), r);
                continue;
            }
            for (int k = 0; k < col.n; k++) {
                int top = (int) Math.ceil(col.hi[k]) - 1, bottom = (int) Math.floor(col.lo[k]);
                // the top: moss in patches, thick where a spout's spray falls
                if (slateOnly(level.getBlockState(m.set(x, top, z))) && level.getBlockState(n.set(x, top + 1, z)).isAir()) {
                    if (top > tops[i]) tops[i] = top;
                    double spray = 0;
                    for (int[] h : holes) {
                        double d = Math.hypot(x - h[0], z - h[1]) - layer.settings().spoutRadius();
                        if (reach > 0 && d < reach) spray = Math.max(spray, 1 - Math.max(0, d) / reach);
                    }
                    // a hollow's light: moss thick on its floor and down its cleft, so it shows from above
                    spray = Math.max(spray, layer.inHollow(x, top + 1, z));
                    if (patches.mossed(x, z, spray)) {
                        level.setBlock(m, mossState, Block.UPDATE_CLIENTS);
                        any = true;
                    } else if (scree.mossed(x, z, 0)) {
                        level.setBlock(m, ModGround.COBBLED_VOID_SLATE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                        any = true;
                    }
                }
                // the underside: lights on drip tips, vines and crystals on the rest
                if (bottom >= top || !slateOnly(level.getBlockState(m.set(x, bottom, z))) || !level.getBlockState(n.set(x, bottom - 1, z)).isAir()) continue;
                boolean tip = true;
                for (Direction d : Direction.Plane.HORIZONTAL)
                    // rock beside it, not what a neighbour chunk may already have hung there, so the answer never hangs on gen order
                    if (slate(level.getBlockState(n.setWithOffset(m, d)))) {
                        tip = false;
                        break;
                    }
                BlockPos below = m.below();
                // moss creeps over the keel in patches, and up the drip spikes in them: from below its glow draws the shape
                if (keel.mossed(x, z, 0)) {
                    int climb = tip ? 1 + r.nextInt(UnderConfig.keelMossClimb()) : 1;
                    for (int y = bottom; y < Math.min(top, bottom + climb); y++)
                        if (slateOnly(level.getBlockState(n.set(x, y, z)))) level.setBlock(n, mossState, Block.UPDATE_CLIENTS);
                    any = true;
                }
                if (tip) {
                    if (r.nextDouble() < rod) {
                        level.setBlock(below, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN), Block.UPDATE_CLIENTS);
                        any = true;
                    }
                    continue;
                }
                double roll = r.nextDouble();
                boolean roof = false; // a hollow's roof: a crystal there would pull whoever walks in off the floor
                for (int j = 0; j < col.n; j++) roof |= col.hi[j] <= col.lo[k] && col.lo[k] - col.hi[j] < 16;
                if (roll < cluster) {
                    if (roof) continue;
                    if (io.github.rowena151.endoverhaul.stray.StrayDoors.pulls(l, x, bottom - 1, z, false)) continue; // nobody could walk to that doorway
                    level.setBlock(below, ModGravity.UPFALL_CLUSTER.get().defaultBlockState().setValue(UpfallClusterBlock.FACING, Direction.DOWN)
                            .setValue(UpfallClusterBlock.NATURAL, true), Block.UPDATE_CLIENTS);
                    any = true;
                } else if (roll < cluster + vine) {
                    int len = vMin + r.nextInt(Math.max(1, vMax - vMin + 1));
                    any |= InvertedShelfFeature.hang(level, r, m.immutable(), len, InvertedShelfConfig.vineTipAgeMin(), InvertedShelfConfig.vineTipAgeMax(), berries) > 0;
                }
            }
            // a sea stack's tide line: moss where the sea's spray wets it, a glowing band that shows where the stacks stand
            if (col.stack != null && tide > 0)
                for (int y = sea + 1; y <= sea + tide; y++) {
                    if (!slateOnly(level.getBlockState(m.set(x, y, z)))) continue;
                    boolean open = false;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        // open to anything but rock, so a neighbour chunk's vines or rods never change the answer
                        BlockState side = level.getBlockState(n.setWithOffset(m, d));
                        open |= !slate(side) && !side.is(ModHoard.HOARD_CRYSTAL.get());
                    }
                    if (open && patches.mossed(x + y * 3, z - y * 2, tideSpray * (1 - (y - sea - 1) / (double) tide))) {
                        level.setBlock(m, mossState, Block.UPDATE_CLIENTS);
                        any = true;
                    }
                }
        }
        any |= needles(level, l, x0, z0, tops, rings, crags, r);
        return any;
    }

    /** How far a hollow's heap reaches from its middle, blocks. */
    private static final double HEAP = 2.8;

    /** In the middle of each hollow a low heap of broken slate with Hoard Crystal in it: what makes the way down worth it. This chunk's columns of it. */
    private static boolean hearts(WorldGenLevel level, DeepLayer layer, int x0, int z0) {
        double share = UnderConfig.hollowHoardShare();
        if (share <= 0) return false;
        int cell = layer.settings().cell();
        boolean any = false;
        DeepLayer.Column col = new DeepLayer.Column();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int cx = Math.floorDiv(x0 - 3, cell); cx <= Math.floorDiv(x0 + 18, cell); cx++)
            for (int cz = Math.floorDiv(z0 - 3, cell); cz <= Math.floorDiv(z0 + 18, cell); cz++) {
                DeepLayer.Hollow h = layer.hollow(cx, cz);
                if (h == null) continue;
                for (int x = Math.max(x0, (int) Math.floor(h.x() - HEAP)); x <= Math.min(x0 + 15, (int) Math.floor(h.x() + HEAP)); x++)
                    for (int z = Math.max(z0, (int) Math.floor(h.z() - HEAP)); z <= Math.min(z0 + 15, (int) Math.floor(h.z() + HEAP)); z++) {
                        double d = Math.hypot(x + 0.5 - h.x(), z + 0.5 - h.z()) / HEAP;
                        if (d >= 1) continue;
                        SplittableRandom r = new SplittableRandom(x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ Double.doubleToLongBits(h.floor()));
                        layer.column(x, z, col);
                        for (int i = 0; i < col.n; i++) {
                            if (Math.abs(col.hi[i] - h.floor()) > 2.5) continue;
                            int y = (int) Math.ceil(col.hi[i]), high = (int) Math.min(Math.floor(h.height() - 3), Math.round(2.4 * (1 - d) + r.nextDouble() * 0.8)); // room to step over it
                            for (int k = 0; k < high && (level.getBlockState(m.set(x, y + k, z)).isAir() || level.getBlockState(m).is(Blocks.WATER)); k++) {
                                level.setBlock(m, r.nextDouble() < share ? HoardCrystalBlock.natural(level.getSeed(), m) : ModGround.COBBLED_VOID_SLATE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                                any = true;
                            }
                            break;
                        }
                    }
            }
        return any;
    }

    /** One or two leaning Void Slate fangs on the chunk's shoal tops, away from rims and from what lies there, kept inside the chunk; sculk climbs those of the Hushed Shoals. */
    private static boolean needles(WorldGenLevel level, ClusterLattice l, int x0, int z0, int[] tops, List<SunkRing.Site> rings, List<FallenCrags.Site> crags, RandomSource r) {
        boolean any = false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState();
        int hMin = UnderConfig.needleHeightMin(), hMax = UnderConfig.needleHeightMax();
        for (int t = 0; t < UnderConfig.needlesPerChunk(); t++) {
            if (r.nextDouble() >= UnderConfig.needleChance()) continue;
            int lx = 5 + r.nextInt(6), lz = 5 + r.nextInt(6), top = tops[lx | (lz << 4)];
            if (top == Integer.MIN_VALUE) continue;
            boolean flat = true;
            for (int dx = -1; dx <= 1 && flat; dx++)
                for (int dz = -1; dz <= 1; dz++)
                    if (Math.abs(tops[(lx + dx) | ((lz + dz) << 4)] - top) > 1) {
                        flat = false;
                        break;
                    }
            if (!flat) continue;
            int h = hMin + r.nextInt(Math.max(1, hMax - hMin + 1)), x = x0 + lx, z = z0 + lz;
            DeepLayer layer = DeepLayerDensity.layer(l);
            if (layer.spanWithin(x, z, 1) || layer.inHollow(x, top + 1, z) > 0) continue; // the ways across and down stay free
            double turn = r.nextDouble() * Math.PI * 2, lean = Math.min(3, h * (0.1 + 0.25 * r.nextDouble()));
            Fang fang = new Fang(x + r.nextDouble(), z + r.nextDouble(), h, Math.min(2, 0.8 + h * 0.12), 0.72, Math.cos(turn) * lean, Math.sin(turn) * lean);
            boolean crowded = false;
            for (SunkRing.Site ring : rings) crowded |= Math.hypot(ring.x() - x, ring.z() - z) < SunkRing.REACH + 3;
            for (FallenCrags.Site c : crags) crowded |= c.crag().near(x, z, 3);
            if (crowded) continue;
            boolean hushed = HushedShoals.in(l, x, z);
            for (int dx = -5; dx <= 5; dx++)
                for (int dz = -5; dz <= 5; dz++)
                    // a block or two into the ground, where that falls away under its foot
                    for (int y = -2; y < h; y++)
                        if (fang.in(x + dx, Math.max(0, y), z + dz))
                            place(level, m.set(x + dx, top + 1 + y, z + dz), hushed && r.nextInt(h) > y ? Blocks.SCULK.defaultBlockState() : slate);
            any = true;
        }
        return any;
    }

    private static void place(WorldGenLevel level, BlockPos.MutableBlockPos m, BlockState st) {
        if (level.getBlockState(m).isAir()) level.setBlock(m, st, Block.UPDATE_CLIENTS);
    }

    private static boolean slateOnly(BlockState st) {
        return st.is(ModGround.VOID_SLATE.get());
    }

    /** The deep layer's rock, whatever grew on it: the same answer before and after a neighbour chunk is dressed. */
    static boolean slate(BlockState st) {
        return st.is(ModGround.VOID_SLATE.get()) || st.is(ModGround.COBBLED_VOID_SLATE.get()) || st.is(ModUnder.ABYSS_MOSS.get()) || st.is(Blocks.SCULK) || st.is(Blocks.SCULK_CATALYST);
    }

    /** A spout column of radius {@code rad} at (cx, cz) from {@code y0} up to {@code y1}, into open air only. */
    private static boolean column(WorldGenLevel level, int cx, int cz, int y0, int y1, int rad, BlockState spout) {
        if (y1 <= y0) return false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        int dome = UnderConfig.spoutCrownDome();
        for (int dx = -rad; dx <= rad; dx++)
            for (int dz = -rad; dz <= rad; dz++) {
                if (dx * dx + dz * dz > rad * rad + rad) continue;
                // the crown swells: highest over the middle
                int top = y1 + (int) Math.round(dome * (1 - Math.sqrt(dx * dx + dz * dz) / (rad + 0.5)));
                for (int y = y0; y <= top; y++)
                    if (level.getBlockState(m.set(cx + dx, y, cz + dz)).isAir()) {
                        level.setBlock(m, spout.setValue(TearspoutBlock.CROWN, y == top), Block.UPDATE_CLIENTS);
                        any = true;
                    }
            }
        if (any) {
            STATS.incrementAndGet(0);
            SPOUTS.addFirst(new BlockPos(cx, y0, cz));
            while (SPOUTS.size() > 32) SPOUTS.pollLast();
        }
        return any;
    }

    /** Spots a chunk looks at for its pool, and the most the ground may rise and fall over one, blocks. */
    private static final int POOL_TRIES = 10, POOL_SLOPE = 2;

    /** A small round tear pool, one deep, in a hollow of a slab top: slate under every cell and round it at its level, what stood higher over it cut away. */
    private static boolean pool(WorldGenLevel level, int x0, int z0, DeepLayer.Settings s, int ceiling, RandomSource r) {
        int w = UnderConfig.poolWidthMin() + r.nextInt(UnderConfig.poolWidthMax() - UnderConfig.poolWidthMin() + 1), side = w + 2;
        if (side > 16) return false;
        int[] tops = new int[side * side];
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        double c = (w - 1) / 2.0, reach = (w / 2.0) * (w / 2.0) + 0.3;
        tries:
        for (int t = 0; t < POOL_TRIES; t++) {
            int px = x0 + r.nextInt(17 - side), pz = z0 + r.nextInt(17 - side), low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
            for (int i = 0; i < tops.length; i++) {
                int y = ceiling;
                while (y >= s.bottomMin() && level.getBlockState(m.set(px + i % side, y, pz + i / side)).isAir()) y--;
                // rock with nothing on it: no water, no plant, no fallen crag
                if (y < s.bottomMin()) continue tries;
                for (int d = 0; d <= 1 + POOL_SLOPE; d++) if (!slate(level.getBlockState(m.setY(y - d)))) continue tries;
                tops[i] = y;
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
            if (high - low > POOL_SLOPE) continue;
            for (int i = 0; i < tops.length; i++) {
                double dx = i % side - 1 - c, dz = i / side - 1 - c;
                if (dx * dx + dz * dz > reach) continue;
                for (int y = tops[i]; y > low; y--) level.setBlock(m.set(px + i % side, y, pz + i / side), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(m.set(px + i % side, low, pz + i / side), ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            return true;
        }
        return false;
    }
}
