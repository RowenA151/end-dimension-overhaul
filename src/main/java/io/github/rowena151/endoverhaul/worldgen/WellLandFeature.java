package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.MarginConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.lattice.WellCauseways;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.structure.FirstWellPiece;
import io.github.rowena151.endoverhaul.terrain.WellRipples;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The land round a First well (Dec 23), on the island {@link ClusterIslandsDensity} raises for it: the ripples its beat has
 * worn into the ground ({@link WellRipples}), open where the causeways come in, and on one of their crests a broken ring of
 * wild chorus, sprung up where the beat lets its spores fall, to be seen from far off. A chunk at a time from the seed alone; all of it lands
 * in this chunk, a plant's branches too: over a chunk not yet roughened they would be taken for its ground and cut.
 */
public class WellLandFeature extends Feature<NoneFeatureConfiguration> {
    private static final long RIPPLE = 0x3956C25BF348B538L, CHORUS = 0x12835B0145706FBEL;
    /** Farthest a chorus plant spreads from its root, blocks. */
    private static final int SPREAD = 6;

    public WellLandFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** The rings round the well at {@code site}: open toward the far end of each of its causeways. */
    public static WellRipples ripples(ClusterLattice l, FirstWellSites.Site site) {
        WellCauseways cw = CausewayStones.of(l);
        double[] ways = new double[0];
        if (cw != null) {
            var links = cw.links(site.ri(), site.rj());
            ways = new double[links.length];
            for (int i = 0; i < links.length; i++) {
                boolean atA = links[i].ai() == site.ri() && links[i].aj() == site.rj();
                ways[i] = Math.atan2((atA ? links[i].bz() : links[i].az()) - site.z(), (atA ? links[i].bx() : links[i].ax()) - site.x());
            }
        }
        return new WellRipples(MarginConfig.ripples(), GroundMath.hash(l.seed() ^ RIPPLE, site.x(), 0, site.z()), ways);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        int x0 = ctx.origin().getX() >> 4 << 4, z0 = ctx.origin().getZ() >> 4 << 4;
        var set = MarginConfig.ripples();
        var well = FirstSites.nearestSite(l, x0 + 8, z0 + 8, set.reach() + 12);
        if (well.isEmpty()) return false;
        var site = well.get();
        WellRipples rings = ripples(l, site);
        BlockState stone = Blocks.END_STONE.defaultBlockState(), worn = ModLith.WORN_END_STONE.get().defaultBlockState(), slab = ModEndStone.END_STONE_SLAB.get().defaultBlockState();
        boolean any = false;
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                int dx = x - site.x(), dz = z - site.z(), up = court(dx, dz) ? 0 : rings.halves(dx, dz);
                if (up == 0) continue;
                int y = top(level, x, z);
                if (y == Integer.MIN_VALUE) continue;
                boolean free = true; // a chorus branch right over the ring would come loose
                for (int k = 2; k <= (up + 1) / 2 + 1 && free; k++) free = level.getBlockState(new BlockPos(x, y + k, z)).isAir();
                if (!free) continue;
                for (int k = 1; k <= up / 2; k++) level.setBlock(new BlockPos(x, y + k, z), k < up / 2 && GroundMath.unit(l.seed() ^ RIPPLE, x, k, z) < 0.3 ? worn : stone, Block.UPDATE_CLIENTS);
                if ((up & 1) == 1) level.setBlock(new BlockPos(x, y + 1 + up / 2, z), slab, Block.UPDATE_CLIENTS);
                any = true;
            }
        int slots = chorusSlots();
        for (int slot = 0; slot < slots; slot++) any |= chorus(level, l.seed(), rings, site, slot, slots, x0, z0);
        return any;
    }

    /** Whether an offset from the Heart is the well's own court, which the structure lays out. */
    private static boolean court(int dx, int dz) {
        return Math.max(Math.abs(dx), Math.abs(dz)) <= FirstWellPiece.R + 1;
    }

    /** How many places for a plant lie round the second ring's crest. */
    public static int chorusSlots() {
        var set = MarginConfig.ripples();
        return set.rings() < 2 ? 0 : Math.max(6, (int) (2 * Math.PI * (set.from() + 1.5 * set.wave()) / MarginConfig.ringChorusGap()));
    }

    /** The chorus plant of one place on the second ring's crest, if it stands and its root is in the chunk at (x0, z0). */
    private static boolean chorus(WorldGenLevel level, long seed, WellRipples rings, FirstWellSites.Site site, int slot, int slots, int x0, int z0) {
        long s = GroundMath.hash(seed ^ CHORUS, site.x(), slot, site.z());
        if (GroundMath.unit(s, 0, 0, 0) >= MarginConfig.ringChorusShare()) return false;
        double t = ((slot + 0.3 + 0.4 * GroundMath.unit(s, 1, 0, 0)) / slots * 2 - 1) * Math.PI, r = rings.distance(1.5, t);
        int dx = (int) Math.round(Math.cos(t) * r), dz = (int) Math.round(Math.sin(t) * r), x = site.x() + dx, z = site.z() + dz;
        if (x >> 4 << 4 != x0 || z >> 4 << 4 != z0 || court(dx, dz) || rings.way(dx, dz) > 0) return false; // the ways in stay clear
        BlockPos crest = new BlockPos(x, SkyGround.height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1 + (rings.halves(dx, dz) + 1) / 2, z);
        if (level.getBlockState(crest).is(ModEndStone.END_STONE_SLAB.get())) level.setBlock(crest, Blocks.END_STONE.defaultBlockState(), Block.UPDATE_CLIENTS); // chorus roots in whole End Stone
        int y = top(level, x, z);
        if (y == Integer.MIN_VALUE) return false;
        BlockPos root = new BlockPos(x, y + 1, z);
        for (BlockPos p : BlockPos.betweenClosed(root.offset((x & 15) == 0 ? 0 : -1, 0, (z & 15) == 0 ? 0 : -1), root.offset((x & 15) == 15 ? 0 : 1, 3, (z & 15) == 15 ? 0 : 1)))
            if (level.getBlockState(p).is(Blocks.CHORUS_PLANT) || p.getX() == x && p.getZ() == z && !level.getBlockState(p).isAir()) return false; // one of the biome's own stands here
        int edge = Math.min(Math.min(x & 15, 15 - (x & 15)), Math.min(z & 15, 15 - (z & 15)));
        ChorusFlowerBlock.generatePlant(level, root, RandomSource.create(s), Math.min(SPREAD, edge + 1)); // it branches while less than this from its root
        return true;
    }

    /** The y of the End Stone on top of column (x, z), three deep, or MIN_VALUE. */
    private static int top(WorldGenLevel level, int x, int z) {
        int y = SkyGround.height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        if (y <= level.getMinBuildHeight() + 4) return Integer.MIN_VALUE;
        while (level.getBlockState(new BlockPos(x, y + 1, z)).is(Blocks.END_STONE) || level.getBlockState(new BlockPos(x, y + 1, z)).is(ModLith.WORN_END_STONE.get())) y++; // a ring just laid
        for (int k = 0; k < 3; k++) {
            BlockState s = level.getBlockState(new BlockPos(x, y - k, z));
            if (!s.is(Blocks.END_STONE) && !(k > 0 && s.is(ModLith.WORN_END_STONE.get()))) return Integer.MIN_VALUE;
        }
        return level.getBlockState(new BlockPos(x, y + 1, z)).isAir() ? y : Integer.MIN_VALUE;
    }
}
