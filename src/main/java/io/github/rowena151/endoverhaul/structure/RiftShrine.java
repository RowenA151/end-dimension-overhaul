package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * The small shrine world gen sets around a Rift Gate half (T8): decoration only. A 5x5 Void Slate floor with purpur
 * corners, four short pillars topped with End Rods, a purpur step on two sides and a little chorus on the others, and
 * the gate itself floating one block over the centre like a crystal. Built through a piece's setter, so it is safe in
 * structure post-processing (no level access); the caller places the gate (with its block entity) at {@link #GATE_DY}.
 */
public final class RiftShrine {
    private RiftShrine() {}

    /** Half-width of the shrine (5x5). */
    public static final int R = 2;
    /** Height of the floating gate over the shrine floor (one block of air under it). */
    public static final int GATE_DY = 2;
    /** Air cleared over the floor, enough for the pillars and the gate's chain column. */
    public static final int CLEAR = 6;

    /** Builds the shrine with its floor at (cx, y, cz); {@code salt} picks which sides get the step and which the chorus. */
    public static void build(EyriePortal.Setter set, int cx, int y, int cz, long salt) {
        BlockState slate = ModGround.POLISHED_VOID_SLATE.get().defaultBlockState();
        BlockState tiles = ModGround.VOID_SLATE_TILES.get().defaultBlockState();
        BlockState bricks = ModGround.VOID_SLATE_BRICKS.get().defaultBlockState();
        BlockState wall = ModGround.VOID_SLATE_BRICK_WALL.get().defaultBlockState();
        BlockState purpur = Blocks.PURPUR_BLOCK.defaultBlockState();
        BlockState rod = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP);
        for (int dx = -R; dx <= R; dx++)
            for (int dz = -R; dz <= R; dz++) {
                boolean corner = Math.abs(dx) == R && Math.abs(dz) == R, edge = Math.abs(dx) == R || Math.abs(dz) == R;
                set.set(cx + dx, y, cz + dz, corner ? purpur : edge ? bricks : (dx == 0 && dz == 0) ? tiles : slate);
                for (int dy = 1; dy <= CLEAR; dy++) set.set(cx + dx, y + dy, cz + dz, Blocks.AIR.defaultBlockState());
            }
        // Corner pillars: bricks, a wall, an End Rod.
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2) {
                set.set(cx + sx * R, y + 1, cz + sz * R, bricks);
                set.set(cx + sx * R, y + 2, cz + sz * R, wall);
                set.set(cx + sx * R, y + 3, cz + sz * R, rod);
            }
        // Side middles: purpur steps on one axis, small chorus on the other (rooted in End Stone set into the floor).
        boolean stepsOnX = (salt & 1) == 0;
        BlockState step = Blocks.PURPUR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState plant = Blocks.CHORUS_PLANT.defaultBlockState().setValue(PipeBlock.DOWN, true).setValue(PipeBlock.UP, true);
        BlockState flower = Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE);
        for (int s = -1; s <= 1; s += 2) {
            int stepX = stepsOnX ? s * R : 0, stepZ = stepsOnX ? 0 : s * R;
            set.set(cx + stepX, y + 1, cz + stepZ, step);
            int cX = stepsOnX ? 0 : s * R, cZ = stepsOnX ? s * R : 0;
            set.set(cx + cX, y, cz + cZ, Blocks.END_STONE.defaultBlockState());
            boolean tall = ((salt >> 1) & 1) == (s > 0 ? 1 : 0);
            if (tall) {
                set.set(cx + cX, y + 1, cz + cZ, plant);
                set.set(cx + cX, y + 2, cz + cZ, flower);
            } else {
                set.set(cx + cX, y + 1, cz + cZ, flower);
            }
        }
    }
}
