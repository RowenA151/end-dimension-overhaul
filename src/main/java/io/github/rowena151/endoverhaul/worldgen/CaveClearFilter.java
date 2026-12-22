package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Placement filter {@code endoverhaul:cave_clear}: no geode within {@code caveBiomes.geodeClearance} of a cave biome's room
 * or way in (a geode's shell fills open air: Dec 22, seed 77, one plugged a Crystal Hollow's vent), nor of a Keeper's dungeon (one from the
 * next chunk filled half a hall), nor of a city's undercroft or a trial dungeon's halls. Reads the seed and the region's structure starts; thread safe.
 */
public class CaveClearFilter extends PlacementFilter {
    public static final CaveClearFilter INSTANCE = new CaveClearFilter();
    public static final MapCodec<CaveClearFilter> CODEC = MapCodec.unit(() -> INSTANCE);
    /** A geode's middle lies about this far from the spot it is placed at, on both axes. */
    private static final int MIDDLE = 5;

    @Override
    protected boolean shouldPlace(PlacementContext ctx, RandomSource random, BlockPos pos) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return true;
        int x = pos.getX() + MIDDLE, z = pos.getZ() + MIDDLE, clear = UnderConfig.caveGeodeClearance();
        return !CaveBiomeDensity.sites(l).nearRoom(x, z, clear) && TallTerrainDensity.keeperDistance(l, x, z, clear) >= clear
                && !io.github.rowena151.endoverhaul.structure.CityUndercroftPiece.near(ctx.getLevel(), new BlockPos(x, pos.getY() + MIDDLE, z), clear)
                && !io.github.rowena151.endoverhaul.structure.TrialHallsPiece.near(ctx.getLevel(), new BlockPos(x, pos.getY() + MIDDLE, z), clear);
    }

    @Override
    public PlacementModifierType<?> type() {
        return ModBloom.CAVE_CLEAR.get();
    }
}
