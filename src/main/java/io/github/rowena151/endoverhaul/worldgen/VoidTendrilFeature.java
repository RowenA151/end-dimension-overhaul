package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.block.VoidTendrilBlock;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.structure.TrialHallsPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Hangs void-tendrils under an island: from the column's top down, the first solid block with air under it gets a
 * strand 4..15 long (stopping at anything in the way). Some tendril blocks carry Tendril Pods
 * ({@code kelpForest.podChance}), and the island's End Stone top over the strand may be Tendril Mat
 * ({@code kelpForest.matChance}). One column per placement; the placed feature sets the count.
 */
public class VoidTendrilFeature extends Feature<NoneFeatureConfiguration> {
    /** Whether a strand here would hang in a trial dungeon's room and isn't one of the few ({@code dungeons.halls.tendrils}) that find their way in; {@code u} is its roll. */
    static boolean inHalls(WorldGenLevel level, BlockPos p, double u) {
        return u >= DungeonConfig.hallTendrils() && TrialHallsPiece.near(level, p, 0);
    }

    /** Whether it would hang from the roof of a cave biome's room and isn't one of the few ({@code weepingGrotto.roomTendrils}) that do: a curtain of them hides the room. */
    static boolean inCave(io.github.rowena151.endoverhaul.lattice.ClusterLattice l, BlockPos p, double u) {
        return u >= io.github.rowena151.endoverhaul.config.UnderConfig.roomTendrils() && CaveBiomeDensity.sites(l).at(p.getX(), p.getY(), p.getZ(), 1) != null;
    }

    public VoidTendrilFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        if (!EyrieGen.clear(level.getSeed(), o.getX() + 0.5, o.getZ() + 0.5)) return false; // nothing lives in the breath zone (T13)
        // A Bell's ring and hollow are hung by the Bell (KelpBellFeature): the hollow stays open. In a deep patch some
        // tendrils run on down toward the deep layer.
        var lattice = io.github.rowena151.endoverhaul.lattice.EndLattice.forSeed(level.getSeed());
        if (KelpBells.at(lattice, o.getX(), o.getZ()).isPresent()) return false;
        int deep = KelpBells.deepPatch(lattice, o.getX(), o.getZ()) ? KelpBells.deepLength(level.getSeed(), o.getX(), o.getZ()) : 0;
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, o.getX(), o.getZ());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(o.getX(), top, o.getZ());
        int floor = level.getMinBuildHeight() + 1;
        boolean solid = false;
        int surface = top; // the top block of the solid run being scanned
        for (int y = top; y > floor; y--) {
            p.setY(y);
            boolean s = level.getBlockState(p).isSolid();
            if (s && !solid) surface = y;
            if (solid && level.getBlockState(p).isAir() && (inHalls(level, p, r.nextDouble()) || inCave(lattice, p, r.nextDouble()))) {
                solid = false; // a trial dungeon's or a cave biome's room: a few strands find their way in, the rest hang under the island
                continue;
            }
            if (solid && level.getBlockState(p).isAir()) {
                var tendril = ModWorldgen.VOID_TENDRIL.get().defaultBlockState();
                if (!tendril.canSurvive(level, p)) return false; // the underside must hold it
                int len = 4 + r.nextInt(12), placed = 0;
                if (deep > 0) len = deep;
                double pods = EndOverhaulConfig.kelpPodChance();
                for (int i = 0; i < len && y - i > floor; i++) {
                    p.setY(y - i);
                    if (!level.getBlockState(p).isAir()) break;
                    level.setBlock(p, tendril.setValue(VoidTendrilBlock.PODS, r.nextDouble() < pods), 2);
                    placed++;
                }
                if (placed > 0 && r.nextDouble() < EndOverhaulConfig.kelpMatChance()) {
                    p.setY(surface);
                    if (level.getBlockState(p).is(Blocks.END_STONE) && level.getBlockState(p.above()).isAir())
                        level.setBlock(p, ModWorldgen.TENDRIL_MAT.get().defaultBlockState(), 2);
                }
                return placed > 0;
            }
            solid = s;
        }
        return false;
    }
}
