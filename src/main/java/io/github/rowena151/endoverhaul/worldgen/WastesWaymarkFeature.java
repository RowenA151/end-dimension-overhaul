package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.ground.WornCrests;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

/**
 * The End Wastes' signs (Dec 21): the Waymark Arches' keystones and the worn crests. A Waymark Arch's crown column (in
 * this chunk) gets a Pale Void Froglight lamp set in Chiseled End Stone Bricks with an End Rod over it, and, where it
 * faces a well, an arrow of Polished Void Slate inlaid along its crown pointing to the well. The worn crests turn the
 * End Stone tops of a ridge noise's crests to Worn End Stone, where fed Scutters dig their best finds. Both are pure
 * seed maths (TallTerrainDensity's arch cells, {@link WornCrests}); writes stay within 4 blocks of this chunk.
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
        for (Object o : TallTerrainDensity.featuresIn(l, cx, cz))
            if (o instanceof TallTerrain.Arch a && a.waymark()) {
                int ax = net.minecraft.util.Mth.floor(a.x()), az = net.minecraft.util.Mth.floor(a.z());
                if (ax >> 4 == cx && az >> 4 == cz) placed |= keystone(level, a, ax, az);
            }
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

    /** The crown's top block at column (x, z), searching down from over the arch; null if the arch isn't there. */
    private static BlockPos top(WorldGenLevel level, TallTerrain.Arch a, int x, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, (int) Math.ceil(a.maxY()) + 2, z);
        for (int y = m.getY(); y > a.base() + a.rise() * 0.5; y--) {
            m.setY(y);
            if (!level.getBlockState(m).isAir()) return level.getBlockState(m).is(Blocks.END_STONE) || level.getBlockState(m).is(ModLith.WORN_END_STONE.get())
                    ? m.immutable() : null;
        }
        return null;
    }

    private static boolean keystone(WorldGenLevel level, TallTerrain.Arch a, int x, int z) {
        BlockPos crown = top(level, a, x, z);
        if (crown == null) return false;
        BlockState chiseled = ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState();
        // across the span (along its axis) a Chiseled band either side of the lamp
        double sx = Math.cos(a.angle()), sz = Math.sin(a.angle());
        for (int k = -1; k <= 1; k += 2) {
            BlockPos at = top(level, a, x + (int) Math.round(sx * k), z + (int) Math.round(sz * k));
            if (at != null) level.setBlock(at, chiseled, Block.UPDATE_CLIENTS);
        }
        level.setBlock(crown, ModTearPond.PALE_FROGLIGHT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(crown.above(), Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.UP),
                Block.UPDATE_CLIENTS);
        if (!a.pointsToWell()) return true;
        // the arrow: a shaft through the crown along the way to the well, its head toward the well
        double dx = a.wellX() - a.x(), dz = a.wellZ() - a.z(), len = Math.max(1e-6, Math.hypot(dx, dz));
        dx /= len;
        dz /= len;
        BlockState slate = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        int[][] arrow = {{-2, 0}, {-1, 0}, {1, 0}, {2, 0}, {3, 0}, {2, -1}, {2, 1}}; // (along, across)
        for (int[] p : arrow) {
            int px = x + (int) Math.round(dx * p[0] - dz * p[1]), pz = z + (int) Math.round(dz * p[0] + dx * p[1]);
            if (px == x && pz == z) continue;
            BlockPos at = top(level, a, px, pz);
            if (at != null) level.setBlock(at, slate, Block.UPDATE_CLIENTS);
        }
        return true;
    }
}
