package io.github.rowena151.endoverhaul.stray;

import io.github.rowena151.endoverhaul.registry.ModStray;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The First's frame round a stray doorway: two posts, a lintel with a lamp for its keystone, and a wall behind. */
final class StrayFrame {
    private StrayFrame() {}

    /** Blocks the frame reaches to each side of its opening's middle, and over the floor it stands on. */
    static final int SIDE = 2, HEIGHT = 5;

    /** Block at {@code side} steps to the right, {@code up} over the opening's foot and {@code out} steps in front. */
    static BlockPos at(BlockPos foot, Direction face, int side, int up, int out) {
        Direction right = face.getClockWise();
        return foot.offset(right.getStepX() * side + face.getStepX() * out, up, right.getStepZ() * side + face.getStepZ() * out);
    }

    /** Builds it, {@code foot} the middle block at the opening's foot, facing {@code face}. Writes a 5x2 footprint. */
    static void build(LevelAccessor level, BlockPos foot, Direction face, StraySkin skin, boolean draws) {
        BlockState door = ModStray.STRAY_DOOR.get().defaultBlockState()
                .setValue(StrayDoorBlock.AXIS, face.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z).setValue(StrayDoorBlock.DRAWS, draws);
        for (int s = -SIDE; s <= SIDE; s++) {
            boolean post = Math.abs(s) == SIDE;
            for (int y = -1; y < HEIGHT; y++) {
                BlockState front = y == -1 ? skin.accent() : y == HEIGHT - 1 ? post ? skin.wall() : null
                        : post ? skin.pillar() : y == 3 ? s == 0 ? skin.lamp() : skin.accent() : door;
                if (front != null) level.setBlock(at(foot, face, s, y, 0), front, Block.UPDATE_CLIENTS);
                if (y < HEIGHT - 1) level.setBlock(at(foot, face, s, y, -1), y == 3 || post ? skin.pillar() : skin.floor(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
