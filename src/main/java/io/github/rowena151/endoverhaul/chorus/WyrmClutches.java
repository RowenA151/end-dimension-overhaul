package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.GroveConfig;
import io.github.rowena151.endoverhaul.entity.WyrmEggBlock;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.ClutchSites;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Wyrm Clutches (change plan Dec 20, Chorus Grove: "random-gen egg structures that keep part of a domain alive on their
 * own, not only through the dragon"): a low nest of Chorus Pith logs on Breath Moss round a few brood Wyrm Eggs, at the
 * seeded sites of {@link ClutchSites} in a domain's rim band. Brood eggs never hatch; while at least one lies in its nest
 * the clutch holds {@code chorusGrove.clutchLife} out to {@code clutchRadius} blocks ({@link io.github.rowena151.endoverhaul.domain.LifeSpots}),
 * so after the dragon dies that patch stays alive: its Grove keeps its chorus, its blooms and moss stay lit, its creatures
 * still come. Taking the eggs (Silk Touch, or breaking them) ends it. The feature reads only the seed and the region it
 * decorates (a nest reaches 5 blocks from a site inside its own chunk), so it is safe on any world-gen thread.
 */
public final class WyrmClutches {
    private WyrmClutches() {}

    /** The Wyrm Clutch feature (world gen). */
    public static final class ClutchFeature extends Feature<NoneFeatureConfiguration> {
        public ClutchFeature() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            WorldGenLevel level = ctx.level();
            BlockPos o = ctx.origin();
            ClusterLattice l = EndLattice.forSeed(level.getSeed());
            ClutchSites.Site site = ClutchSites.inChunk(l, o.getX() >> 4, o.getZ() >> 4, GroveConfig.clutchSites());
            if (site == null) return false;
            EndZones.Zone zone = io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, site.x() + 0.5, site.z() + 0.5);
            if (zone == EndZones.Zone.MARGIN || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(level.getSeed(), site.x(), site.z())
                    || io.github.rowena151.endoverhaul.worldgen.EyrieGen.inSpire(level.getSeed(), site.x(), site.z(), 6)) return false;
            // The nest goes on the land in the site's chunk nearest its spot (columns 4..11, so it stays in the chunk's reach).
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            int bx = (o.getX() >> 4) << 4, bz = (o.getZ() >> 4) << 4;
            for (int x = bx + 4; x < bx + 12; x++)
                for (int z = bz + 4; z < bz + 12; z++) {
                    int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                    if (y <= level.getMinBuildHeight() + 2) continue;
                    BlockPos at = new BlockPos(x, y, z);
                    if (!ground(level.getBlockState(at.below())) || !level.getFluidState(at).isEmpty()) continue;
                    double d = (x - site.x()) * (x - site.x()) + (z - site.z()) * (z - site.z());
                    if (d < bestD) {
                        bestD = d;
                        best = at;
                    }
                }
            return best != null && build(level, best, ctx.random());
        }
    }

    /**
     * Builds a clutch with its eggs on the ground at {@code base} (the first open block over the site's ground): a
     * Breath Moss floor of radius 2, a ring of Pith logs round it with a gap or two, brood eggs in the middle, litter
     * about. False (and nothing built) when the middle has no natural ground under it.
     */
    public static boolean build(net.minecraft.world.level.LevelAccessor level, BlockPos base, RandomSource r) {
        if (base.getY() <= level.getMinBuildHeight() + 2 || !ground(level.getBlockState(base.below()))) return false;
        if (level.getBlockState(base).getBlock() instanceof WyrmEggBlock) return false; // already built (two biomes, one chunk)
        BlockState moss = ModBloom.BREATH_MOSS.get().defaultBlockState(), pith = ModChorusWood.CHORUS_PITH.get().defaultBlockState();
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > 18) continue;
                BlockPos top = surface(level, base.getX() + dx, base.getY(), base.getZ() + dz);
                if (top == null) continue;
                if (d2 <= 5) level.setBlock(top.below(), moss, 2);
                else if (d2 >= 8 && d2 <= 13 && r.nextInt(6) != 0 && open(level.getBlockState(top))) {
                    Direction.Axis axis = Math.abs(dx) > Math.abs(dz) ? Direction.Axis.Z : Direction.Axis.X;
                    level.setBlock(top, pith.setValue(RotatedPillarBlock.AXIS, axis), 2);
                    if (r.nextInt(4) == 0 && open(level.getBlockState(top.above()))) level.setBlock(top.above(), pith.setValue(RotatedPillarBlock.AXIS, axis), 2);
                } else if (d2 > 13 && r.nextInt(3) == 0 && open(level.getBlockState(top)))
                    level.setBlock(top, ChorusType.PLAIN.litter().defaultBlockState(), 2);
            }
        int lo = GroveConfig.clutchEggsMin(), n = lo + r.nextInt(GroveConfig.clutchEggsMax() - lo + 1), laid = 0;
        BlockState egg = ModWyrms.WYRM_EGG.get().defaultBlockState().setValue(WyrmEggBlock.BROOD, true);
        int[][] spots = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};
        for (int[] s : spots) {
            if (laid >= n) break;
            BlockPos top = surface(level, base.getX() + s[0], base.getY(), base.getZ() + s[1]);
            if (top == null || !open(level.getBlockState(top))) continue;
            level.setBlock(top, egg.setValue(WyrmEggBlock.HATCH, r.nextInt(2)), 2);
            laid++;
        }
        return laid > 0;
    }

    /** The first open block over natural ground in column (x, z) within 2 of {@code y}, or null. */
    private static BlockPos surface(net.minecraft.world.level.LevelAccessor level, int x, int y, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y + 2, z);
        for (int i = 0; i < 5; i++, p.move(Direction.DOWN))
            if (open(level.getBlockState(p)) && ground(level.getBlockState(p.below()))) return p.immutable();
        return null;
    }

    private static boolean ground(BlockState s) {
        return s.is(ModGround.END_GROUND) || s.is(ModBloom.BREATH_MOSS.get());
    }

    private static boolean open(BlockState s) {
        return s.isAir() || s.canBeReplaced() || ChorusType.isLitter(s);
    }

    // ---- the life a clutch holds (server) ----

    /** Site key to {eggs, trusted until (game time)}. */
    private static final Map<Long, long[]> COUNTS = new ConcurrentHashMap<>();

    private static long key(ClutchSites.Site s) {
        return BlockPos.asLong(s.x(), 0, s.z());
    }

    /** Registers the clutches' life source. */
    public static void register() {
        io.github.rowena151.endoverhaul.domain.LifeSpots.register(WyrmClutches::life);
    }

    /** The life the clutches round End (x, z) hold now: {@code clutchLife} within {@code clutchRadius} of one with an egg left, else 0. */
    public static double life(ServerLevel level, double x, double z) {
        if (level.dimension() != Level.END || !GroveConfig.clutches()) return 0;
        ClusterLattice l = EndLattice.get(level.getServer());
        for (ClutchSites.Site s : ClutchSites.near(l, x, z, GroveConfig.clutchRadius(), GroveConfig.clutchSites()))
            if (eggs(level, s) > 0) return GroveConfig.clutchLife();
        return 0;
    }

    /**
     * Brood eggs in the clutch at {@code s}: counted from its blocks while its chunk is loaded (and trusted for
     * {@code clutchRecheckTicks}), the last count while it is not, 0 if it was never seen.
     */
    public static int eggs(ServerLevel level, ClutchSites.Site s) {
        long now = level.getGameTime();
        long[] c = COUNTS.get(key(s));
        if (c != null && now < c[1]) return (int) c[0];
        LevelChunk chunk = level.getChunkSource().getChunkNow(s.x() >> 4, s.z() >> 4);
        if (chunk == null) return c == null ? 0 : (int) c[0];
        // The nest lies somewhere in the middle of the site's chunk (on its land nearest the spot): look at the ground there.
        int n = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int bx = (s.x() >> 4) << 4, bz = (s.z() >> 4) << 4;
        for (int x = bx + 3; x < bx + 13; x++)
            for (int z = bz + 3; z < bz + 13; z++) {
                int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(chunk, Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                // Down through any tree standing over the nest to the nest or the ground.
                for (int i = 0; i < 64 && top > level.getMinBuildHeight() + 4; i++, top--) {
                    BlockState over = chunk.getBlockState(p.set(x, top, z));
                    if (!over.isAir() && !ChorusTreeFeature.overhead(over) && !over.is(ModChorusWood.CHORUS_PITH.get())) break;
                }
                for (int y = top; y >= top - 3; y--) {
                    BlockState st = chunk.getBlockState(p.set(x, y, z));
                    if (st.getBlock() instanceof WyrmEggBlock && st.getValue(WyrmEggBlock.BROOD)) n++;
                }
            }
        COUNTS.put(key(s), new long[] {n, now + GroveConfig.clutchRecheckTicks()});
        return n;
    }

    /** A brood egg near {@code pos} was taken: the clutches round it count again when next asked. */
    public static void forget(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.END) return;
        io.github.rowena151.endoverhaul.life.LifeEpoch.bump(); // a clutch may have lost its last egg: the land round it catches up
        for (ClutchSites.Site s : ClutchSites.near(EndLattice.get(level.getServer()), pos.getX(), pos.getZ(), 24, GroveConfig.clutchSites())) COUNTS.remove(key(s));
    }

    /** Forgets every count (a server stopping, tests). */
    public static void clear() {
        COUNTS.clear();
    }
}
