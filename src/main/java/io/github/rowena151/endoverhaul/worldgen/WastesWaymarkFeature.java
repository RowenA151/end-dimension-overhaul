package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.ground.WornCrests;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The End Wastes' signs (Dec 21): the First's work on the Waymark Arches ({@link WaymarkArchWork}) and the worn crests, which turn
 * the End Stone tops of a ridge noise's crests to Worn End Stone, where fed Scutters dig their best finds. Both are pure seed
 * maths (TallTerrainDensity's arch cells, {@link WornCrests}); a chunk writes only its own columns. Every End biome runs it
 * (biome modifier add_waymark_arches), since an arch near the Wastes' edge reaches into chunks that hold none of them.
 */
public class WastesWaymarkFeature extends Feature<NoneFeatureConfiguration> {
    static final ResourceKey<Biome> WASTES = ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,
            io.github.rowena151.endoverhaul.EndOverhaul.id("end_wastes"));

    public WastesWaymarkFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        long seed = level.getSeed();
        int cx = ctx.origin().getX() >> 4, cz = ctx.origin().getZ() >> 4, x0 = cx << 4, z0 = cz << 4;
        boolean placed = crests(level, seed, x0, z0);
        ClusterLattice l = EndLattice.forSeed(seed);
        List<TallTerrain.Arch> arches = WaymarkArchWork.reaching(l, cx, cz);
        if (arches.isEmpty()) return placed;
        List<BoundingBox> built = io.github.rowena151.endoverhaul.patchbiome.PatchLand.built(level, cx, cz);
        if (built != null) for (TallTerrain.Arch a : arches) placed |= WaymarkArchWork.lay(level, a, cx, cz, built);
        return placed;
    }

    /** The worn crests on this chunk's End Stone tops in the End Wastes. */
    private static boolean crests(WorldGenLevel level, long seed, int x0, int z0) {
        int scale = io.github.rowena151.endoverhaul.config.TerrainShapeConfig.wornCrestScale();
        double band = io.github.rowena151.endoverhaul.config.TerrainShapeConfig.wornCrestBand(), cover = io.github.rowena151.endoverhaul.config.TerrainShapeConfig.wornCrestCover();
        if (band <= 0 || cover <= 0) return false;
        BlockState worn = ModLith.WORN_END_STONE.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4);
            if (!WornCrests.worn(seed, x, z, scale, band, cover)) continue;
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            if (y <= level.getMinBuildHeight() + 1 || !level.getBlockState(m.set(x, y, z)).is(Blocks.END_STONE)) continue;
            if (!level.getBiome(m).is(WASTES)) continue;
            level.setBlock(m, worn, Block.UPDATE_CLIENTS);
            placed = true;
        }
        return placed;
    }
}
