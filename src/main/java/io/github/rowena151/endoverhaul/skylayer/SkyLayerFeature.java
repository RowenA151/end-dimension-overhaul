package io.github.rowena151.endoverhaul.skylayer;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModSky;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The sky's islands (docs/22): every crag, ring, brood rock and islet ({@link SkyLayout#shapesNear}) that reaches this
 * chunk, filled from pure shape maths inside this chunk only. Placed last (top layer step), so no earlier feature's
 * heightmap ever sees the sky; reads the seed and the lattice, never a level's live state (C2ME safe). A chunk with
 * nothing in its sky costs a few hash lookups.
 */
public class SkyLayerFeature extends Feature<NoneFeatureConfiguration> {
    public SkyLayerFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        if (!SkyConfig.islands()) return false;
        WorldGenLevel level = ctx.level();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        ClusterLattice lattice = EndLattice.forSeed(level.getSeed());
        List<SkyShapes.Shape> shapes = SkyLayout.shapesNear(lattice, SkyConfig.layout(), x0, z0);
        if (shapes.isEmpty()) return false;
        int top = level.getMaxBuildHeight() - 1, bottom = level.getMinBuildHeight();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean[] any = {false};
        for (SkyShapes.Shape s : shapes)
            s.fill(x0, z0, (x, y, z, m) -> {
                if (y < bottom || y > top || x < x0 || x > x0 + 15 || z < z0 || z > z0 + 15) return;
                level.setBlock(p.set(x, y, z), state(m), 2);
                any[0] = true;
            });
        return any[0];
    }

    /** The block for each sky material. */
    public static BlockState state(SkyShapes.Mat m) {
        return switch (m) {
            case END_STONE -> Blocks.END_STONE.defaultBlockState();
            case OBSIDIAN -> Blocks.OBSIDIAN.defaultBlockState();
            case VOID_SLATE -> io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get().defaultBlockState();
            case END_STONE_BRICKS -> Blocks.END_STONE_BRICKS.defaultBlockState();
            case BONE -> Blocks.BONE_BLOCK.defaultBlockState();
            case STORMGLASS -> ModSky.STORMGLASS.get().defaultBlockState().setValue(StormglassBlock.NATURAL, true);
            case FIXED_STAR -> ModSky.FIXED_STAR.get().defaultBlockState();
            case END_ROD -> Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.UP);
            case DRIFT_CRYSTAL -> io.github.rowena151.endoverhaul.registry.ModShelf.DRIFT_CRYSTAL.get().defaultBlockState()
                    .setValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL, true);
            case WYRM_EGG -> io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_EGG.get().defaultBlockState();
        };
    }
}
