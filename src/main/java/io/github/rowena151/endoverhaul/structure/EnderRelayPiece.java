package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.block.EnderRelayBlock;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A 5×5 end stone brick dais with the Relay on an obsidian heart and two end rods to find it by. */
public class EnderRelayPiece extends BuildPiece {
    private static final int R = 2;

    public EnderRelayPiece(BlockPos center, long seed) {
        super(ModRelay.RELAY_PIECE.get(), center, seed,
                new BoundingBox(center.getX() - R, center.getY() - 2, center.getZ() - R, center.getX() + R, center.getY() + 2, center.getZ() + R));
    }

    public EnderRelayPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModRelay.RELAY_PIECE.get(), tag);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        fill(-R, -2, -R, R, -2, R, Blocks.END_STONE.defaultBlockState());
        fill(-R, -1, -R, R, -1, R, Blocks.END_STONE_BRICKS.defaultBlockState());
        fill(-R, 0, -R, R, 2, R, Blocks.AIR.defaultBlockState());
        set(0, -1, 0, Blocks.OBSIDIAN.defaultBlockState());
        Direction facing = Direction.from2DDataValue((int) (rand(0) * 4));
        set(0, 0, 0, ModRelay.ENDER_RELAY.get().defaultBlockState().setValue(EnderRelayBlock.FACING, facing));
        for (int[] c : new int[][] {{-R, -R}, {R, R}}) {
            set(c[0], 0, c[1], Blocks.END_STONE_BRICK_WALL.defaultBlockState());
            set(c[0], 1, c[1], Blocks.END_ROD.defaultBlockState());
        }
    }
}
