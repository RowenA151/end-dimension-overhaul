package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.block.ThresholdFrameBlock;
import io.github.rowena151.endoverhaul.registry.ModBlocks;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The arrival room on a satellite island: an open ruined room (no roof, so you arrive inside it) with the lit return
 * frame, a broken frame as a hint that frames are just objects, and a chained placeholder for the island's portal
 * half (portals arrive with M2). Origin is the floor block at the island's center.
 */
public class ArrivalRoomPiece extends BuildPiece {
    private static final int R = 6;
    private static final BlockState BRICKS = Blocks.END_STONE_BRICKS.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** The Eyrie's room: just the lit return frame, no broken frame or chained portal half. */
    private final boolean eyrie;

    public ArrivalRoomPiece(BlockPos center, long seed, boolean eyrie) {
        super(ModStructures.ARRIVAL_ROOM_PIECE.get(), center, seed,
                new BoundingBox(center.getX() - R, center.getY() - 3, center.getZ() - R, center.getX() + R, center.getY() + 6, center.getZ() + R));
        this.eyrie = eyrie;
    }

    public ArrivalRoomPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.ARRIVAL_ROOM_PIECE.get(), tag);
        this.eyrie = tag.getBoolean("eyrie");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putBoolean("eyrie", eyrie);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        begin(level, box);
        fill(-R, -3, -R, R, -1, R, Blocks.END_STONE.defaultBlockState()); // foundation, in case the island is thin here
        fill(-R, 0, -R, R, 0, R, BRICKS);
        fill(-R, 1, -R, R, 6, R, AIR);
        // Ruined walls, 1–3 high with gaps.
        for (int i = -R; i <= R; i++) {
            for (int[] w : new int[][] {{i, -R}, {i, R}, {-R, i}, {R, i}}) {
                int h = (int) (rand(w[0] * 31 + w[1] * 7) * 4);
                if (h > 0) fill(w[0], 1, w[1], w[0], h, w[1], (w[0] + w[1]) % 3 == 0 ? Blocks.PURPUR_PILLAR.defaultBlockState() : BRICKS);
            }
        }
        // Return frame, lit: opening corner two blocks east of the arrival point.
        BlockPos corner = new BlockPos(2, 1, -1);
        List<BlockPos> ring = ThresholdFrameBlock.ring(corner);
        BlockState frame = ModBlocks.THRESHOLD_FRAME.get().defaultBlockState();
        for (int i = 0; i < ring.size(); i++) {
            BlockPos r = ring.get(i);
            boolean socket = i % 2 == 0;
            set(r.getX(), r.getY(), r.getZ(), frame.setValue(ThresholdFrameBlock.SOCKET, socket).setValue(ThresholdFrameBlock.EYE, socket));
        }
        for (BlockPos o : ThresholdFrameBlock.opening(corner)) set(o.getX(), o.getY(), o.getZ(), ModBlocks.THRESHOLD_PORTAL.get().defaultBlockState());
        set(-R, 3, -R, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        set(R, 3, R, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        if (eyrie) return;
        // Broken frame in the south-west corner.
        set(-4, 1, 3, frame);
        set(-3, 1, 4, frame.setValue(ThresholdFrameBlock.SOCKET, true));
        set(-5, 1, 4, Blocks.END_STONE_BRICK_SLAB.defaultBlockState());
        // The island's chained portal half (lit by a Trial Key once Rift Gates exist).
        set(-4, 1, -4, Blocks.CRYING_OBSIDIAN.defaultBlockState());
        fill(-4, 2, -4, -4, 4, -4, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y));
    }
}
