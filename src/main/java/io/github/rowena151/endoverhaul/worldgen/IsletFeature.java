package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.city.LiftBeams;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.ground.GroundMath;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.patchbiome.BladeFan;
import io.github.rowena151.endoverhaul.patchbiome.PatchLand;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.shelf.CathedralSites;
import io.github.rowena151.endoverhaul.shelf.CrystalCathedralFeature;
import io.github.rowena151.endoverhaul.terrain.Rubble;
import io.github.rowena151.endoverhaul.terrain.SplitStone;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A floating islet (Dec 22), in place of vanilla's {@code end_island} plate, which looked the same everywhere: a lump of
 * one to three lobes ({@link Rubble}, as the Ribbons' loose chunks), some thin and tilted, some trailing a long root, its
 * underside darkening to Void Slate like the big islands'. Fills air only, reaches at most 15 blocks from its middle (the
 * area a feature may write), and reads nothing but the region it is given, so any world-gen thread may place it.
 */
public class IsletFeature extends Feature<NoneFeatureConfiguration> {
    /** Farthest an islet may reach from its middle column, blocks. */
    static final int REACH = 15;
    /** Blocks above and below its middle that {@link #built} counts as an islet's. */
    private static final int TALL = 16;
    private static final long DRIFT_SALT = 0x5E1D0C4A7B93F268L;

    public IsletFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        o = drift(level, r, o);
        if (o == null || built(level, o)) return false;
        boolean obsidian = level.getBiome(o).is(ModPatchBiomes.OBSIDIAN_WASTES);
        if (obsidian && r.nextDouble() < OpenLandConfig.isletSplitShare()) return split(level, r, o);
        double kind = r.nextDouble();
        Rubble.Shape shape = kind < OpenLandConfig.isletShardShare() ? OpenLandConfig.isletShard()
                : kind < OpenLandConfig.isletShardShare() + OpenLandConfig.isletRootShare() ? OpenLandConfig.isletRoot() : OpenLandConfig.islet();
        Rubble.Lump lump = new Rubble.Lump();
        long roll = r.nextLong();
        Rubble.make(roll, 0, 0, o.getX(), o.getZ(), o.getY(), shape, lump);
        if (obsidian && r.nextDouble() < OpenLandConfig.isletTrailShare()) {
            // the islet stands back against the way the glass flew, so the trail has room in the area a feature may write
            double flow = BladeFan.flow(level.getSeed(), o.getX(), o.getZ(), OpenLandConfig.flowScale());
            int back = (int) Math.floor(REACH - lump.extent);
            if (back > 0) {
                trail(level, r, o, flow, lump.edge(Math.cos(flow), Math.sin(flow)) - back);
                o = o.offset(-(int) Math.round(Math.cos(flow) * back), 0, -(int) Math.round(Math.sin(flow) * back));
                Rubble.make(roll, 0, 0, o.getX(), o.getZ(), o.getY(), shape, lump);
            }
        }
        BlockState stone = Blocks.END_STONE.defaultBlockState();
        BlockState dark = (obsidian ? Blocks.OBSIDIAN : ModGround.VOID_SLATE.get()).defaultBlockState();
        double tip = OpenLandConfig.isletDarkTip(), deepest = 0;
        for (int k = 0; k < lump.n; k++) deepest = Math.max(deepest, lump.down[k] - lump.h[k]);
        int reach = Math.min(REACH, (int) Math.ceil(lump.extent));
        double[] span = new double[3];
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++) {
                int x = o.getX() + dx, z = o.getZ() + dz;
                for (int k = 0; k < lump.n; k++) {
                    if (!Rubble.span(lump, k, x, z, span)) continue;
                    int hi = (int) Math.floor(span[0]), lo = Math.max((int) Math.ceil(span[1]), level.getMinBuildHeight() + 1);
                    for (int y = hi; y >= lo; y--) {
                        if (!level.getBlockState(m.set(x, y, z)).isAir()) continue;
                        // the dark starts at a ragged line down the islet, never on the skin of its top
                        boolean low = y < hi - 1 && o.getY() - y > deepest * (1 - tip) + r.nextInt(3) - 1;
                        level.setBlock(m, low ? dark : stone, Block.UPDATE_CLIENTS);
                        placed = true;
                    }
                }
            }
        return placed;
    }

    /**
     * Islets lie in long drifts down the wind and hardly any between them, so there is open void to see and a way to hop
     * along: a drift's islets keep near one height, which rises and falls along it. Where this one goes, or null for none.
     */
    private static BlockPos drift(WorldGenLevel level, RandomSource r, BlockPos o) {
        double wind = Math.toRadians(OpenLandConfig.windDegrees()), c = Math.cos(wind), s = Math.sin(wind);
        int along = (int) Math.round((o.getX() * c + o.getZ() * s) / OpenLandConfig.isletDriftLength()), across = (int) Math.round(o.getZ() * c - o.getX() * s);
        long seed = level.getSeed() ^ DRIFT_SALT;
        double rank = GroundMath.patchRank(seed, along, across, OpenLandConfig.isletDriftScale());
        if (r.nextDouble() >= (rank > 1 - OpenLandConfig.isletDriftCover() ? OpenLandConfig.isletDriftDense() : OpenLandConfig.isletDriftLone())) return null;
        int low = OpenLandConfig.isletDriftLow(), stray = OpenLandConfig.isletDriftStray();
        if (level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ()) > low) return o; // over land it stays where the placement cleared it
        double rise = GroundMath.patchRank(~seed, along, across, OpenLandConfig.isletDriftScale() * 2);
        return o.atY(low + (int) (rise * (OpenLandConfig.isletDriftHigh() - low)) + r.nextInt(2 * stray + 1) - stray);
    }

    /** Whether an islet at {@code o} could stick into a structure (an End City's bridge, its ship), hang in the beam of a city's gravity lift or lie over the stair of a Crystal Cathedral. */
    private static boolean built(WorldGenLevel level, BlockPos o) {
        int cx = o.getX() >> 4, cz = o.getZ() >> 4, low = o.getY() - TALL;
        if (LiftBeams.meets(LiftBeams.near(level, cx, cz), o.getX(), low, o.getZ(), REACH, 2 * TALL)) return true;
        if (CathedralSites.near(EndLattice.forSeed(level.getSeed()), o.getX(), o.getZ(), REACH + CrystalCathedralFeature.REACH)) return true;
        var pieces = PatchLand.built(level, cx, cz);
        return pieces != null && LiftBeams.meets(pieces, o.getX(), low, o.getZ(), REACH, 2 * TALL);
    }

    /**
     * An islet of the Obsidian Wastes burst in two ({@link SplitStone}): its broken faces are obsidian and crying obsidian,
     * so it glows from inside, and experience has set in the middle of them.
     */
    public static boolean split(WorldGenLevel level, RandomSource r, BlockPos o) {
        SplitStone stone = new SplitStone(r.nextLong(), OpenLandConfig.isletSplit(), OpenLandConfig.isletSplitGap());
        int reach = Math.min(REACH, (int) Math.ceil(stone.reach()));
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++)
                for (int dy = stone.bottom(); dy <= stone.top(); dy++) {
                    SplitStone.Part part = stone.at(dx, dy, dz);
                    if (part == SplitStone.Part.AIR || level.isOutsideBuildHeight(o.getY() + dy)) continue;
                    if (!level.getBlockState(m.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz)).isAir()) continue;
                    BlockState s = part == SplitStone.Part.ROCK ? Blocks.END_STONE.defaultBlockState()
                            : part == SplitStone.Part.HEART && r.nextDouble() < OpenLandConfig.isletSplitHoard() ? ModHoard.HOARD_CRYSTAL.get().defaultBlockState()
                            : glass(r, part == SplitStone.Part.HEART ? OpenLandConfig.isletSplitGlow() : OpenLandConfig.isletSplitGlow() / 3);
                    level.setBlock(m, s, Block.UPDATE_CLIENTS);
                    placed = true;
                }
        return placed;
    }

    /** Splinters of glass flung off an islet along {@code flow}, from {@code start} blocks past {@code o} (or before it) on, each a jump from the last. */
    private static void trail(WorldGenLevel level, RandomSource r, BlockPos o, double flow, double start) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (SplitStone.Splinter s : SplitStone.trail(r.nextLong(), flow, start + 1, REACH - 1, OpenLandConfig.isletTrailMost())) {
            int w = (int) Math.ceil(s.half() + s.height() * 0.15) + 1, half = s.height() / 2 + 1;
            for (int dx = (int) Math.floor(s.x()) - w; dx <= s.x() + w; dx++)
                for (int dz = (int) Math.floor(s.z()) - w; dz <= s.z() + w; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) > REACH) continue;
                    for (int dy = (int) s.y() - half; dy <= s.y() + half; dy++)
                        if (s.fills(dx, dy, dz) && !level.isOutsideBuildHeight(o.getY() + dy) && level.getBlockState(m.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz)).isAir())
                            level.setBlock(m, glass(r, OpenLandConfig.isletSplitGlow() / 3), Block.UPDATE_CLIENTS);
                }
        }
    }

    private static BlockState glass(RandomSource r, double crying) {
        return (r.nextDouble() < crying ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState();
    }
}
