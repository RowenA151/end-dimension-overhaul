package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.MarginConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.lattice.WellCauseways;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModLith;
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
                for (int k = 1; k <= up / 2; k++) level.setBlock(new BlockPos(x, y + k, z), k < up / 2 && GroundMath.unit(l.seed() ^ RIPPLE, x, k, z) < 0.3 ? worn : stone, Block.UPDATE_CLIENTS);
                if ((up & 1) == 1) level.setBlock(new BlockPos(x, y + 1 + up / 2, z), slab, Block.UPDATE_CLIENTS);
                any = true;
            }
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) any |= chorus(level, l.seed(), rings, site, x, z);
        return any;
    }

    /** Whether an offset from the Heart is the well's own court, which the structure lays out. */
    private static boolean court(int dx, int dz) {
        return Math.max(Math.abs(dx), Math.abs(dz)) <= FirstWellPiece.R + 1;
    }

    /** A chorus plant, if one of the ring's places falls on (x, z). */
    private static boolean chorus(WorldGenLevel level, long seed, WellRipples rings, FirstWellSites.Site site, int x, int z) {
        int dx = x - site.x(), dz = z - site.z();
        double at = rings.ring(dx, dz);
        // on the second ring, one place every few blocks round it; the ways in stay clear
        if (Math.abs(at - 1.5) * MarginConfig.ripples().wave() > 1.2 || court(dx, dz) || rings.way(dx, dz) > 0) return false;
        double r = Math.hypot(dx, dz), slots = Math.max(6, Math.floor(2 * Math.PI * r / MarginConfig.ringChorusGap())), turn = Math.atan2(dz, dx) / (2 * Math.PI) + 0.5;
        int slot = (int) Math.floor(turn * slots);
        long s = GroundMath.hash(seed ^ CHORUS, site.x(), slot, site.z());
        if (GroundMath.unit(s, 0, 0, 0) >= MarginConfig.ringChorusShare()) return false;
        // the one column nearest the slot's own angle, on the crest
        double ang = ((slot + 0.3 + 0.4 * GroundMath.unit(s, 1, 0, 0)) / slots - 0.5) * 2 * Math.PI;
        if (x != (int) Math.round(site.x() + Math.cos(ang) * r) || z != (int) Math.round(site.z() + Math.sin(ang) * r)) return false;
        int y = top(level, x, z);
        if (y == Integer.MIN_VALUE) return false;
        BlockPos root = new BlockPos(x, y + 1, z);
        for (int k = 0; k < 4; k++) if (!level.getBlockState(root.above(k)).isAir()) return false;
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) if (level.getBlockState(root.relative(d)).is(Blocks.CHORUS_PLANT)) return false;
        int edge = Math.min(Math.min(x & 15, 15 - (x & 15)), Math.min(z & 15, 15 - (z & 15)));
        ChorusFlowerBlock.generatePlant(level, root, RandomSource.create(s), Math.min(SPREAD, edge + 1)); // it branches while less than this from its root
        return true;
    }

    /** The y of the End Stone on top of column (x, z), three deep, or MIN_VALUE. */
    private static int top(WorldGenLevel level, int x, int z) {
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        if (y <= level.getMinBuildHeight() + 4) return Integer.MIN_VALUE;
        while (level.getBlockState(new BlockPos(x, y + 1, z)).is(Blocks.END_STONE) || level.getBlockState(new BlockPos(x, y + 1, z)).is(ModLith.WORN_END_STONE.get())) y++; // a ring just laid
        for (int k = 0; k < 3; k++) {
            BlockState s = level.getBlockState(new BlockPos(x, y - k, z));
            if (!s.is(Blocks.END_STONE) && !(k > 0 && s.is(ModLith.WORN_END_STONE.get()))) return Integer.MIN_VALUE;
        }
        return level.getBlockState(new BlockPos(x, y + 1, z)).isAir() ? y : Integer.MIN_VALUE;
    }
}
