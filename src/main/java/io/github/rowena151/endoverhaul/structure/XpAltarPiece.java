package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModRift;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A 9×9 deepslate-tile platform with the altar at its center and enough sculk around it for a few repairs. */
public class XpAltarPiece extends BuildPiece {
    private static final int R = 4;

    public XpAltarPiece(BlockPos center, long seed) {
        super(ModRift.XP_ALTAR_PIECE.get(), center, seed,
                new BoundingBox(center.getX() - R, center.getY() - 3, center.getZ() - R, center.getX() + R, center.getY() + 3, center.getZ() + R));
    }

    public XpAltarPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModRift.XP_ALTAR_PIECE.get(), tag);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        BlockState tiles = Blocks.DEEPSLATE_TILES.defaultBlockState();
        fill(-R, -3, -R, R, -2, R, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
        fill(-R, -1, -R, R, -1, R, tiles);
        fill(-R, 0, -R, R, 3, R, Blocks.AIR.defaultBlockState());
        // Sculk: enough for three repairs at the default cost, scattered over the platform.
        int want = Math.max(3 * EndOverhaulConfig.altarSculkCost(), 12), placed = 0;
        for (int i = 0; i < 200 && placed < want; i++) {
            int x = (int) (rand(i * 2) * (2 * R + 1)) - R, z = (int) (rand(i * 2 + 1) * (2 * R + 1)) - R;
            if (Math.abs(x) <= 1 && Math.abs(z) <= 1) continue;
            set(x, -1, z, Blocks.SCULK.defaultBlockState());
            placed++;
        }
        set(0, -1, 0, Blocks.REINFORCED_DEEPSLATE.defaultBlockState());
        set(0, 0, 0, ModRift.XP_ALTAR.get().defaultBlockState());
        BlockState candle = Blocks.CYAN_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true);
        for (int[] c : new int[][] {{-R, -R}, {-R, R}, {R, -R}, {R, R}}) {
            set(c[0], 0, c[1], Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
            set(c[0], 1, c[1], candle);
        }
    }
}
