package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * A satellite's arrival room (not the Eyrie's): a roofless ruined hall, 13 by 13. Pilastered walls of three heights
 * with a base course of void slate and broken tops, an arched doorway on the south side, a patterned floor with a
 * medallion round the return frame and a purpur border, lamps on the pilasters and rubble along the walls. The return
 * frame, the broken frame and the shrine of the island's Rift Gate half are the piece's own; this keeps clear of them:
 * the frame's ring and a block round it, the shrine's 5x5 at {@link io.github.rowena151.endoverhaul.rift.RiftLattice#SAT_DX},
 * and the broken frame's corner.
 */
final class ArrivalRoomRuin {
    private ArrivalRoomRuin() {}

    /** Half-width of the room: its walls stand on this ring. */
    static final int R = 6;
    /** The doorway's middle three blocks on the south wall (z = R). */
    private static final int DOOR_X = 1;
    /** How far the floor's foundation reaches down to meet the island. */
    static final int FOUNDATION = 12;

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState stair(Block block, Direction facing, boolean top) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    private static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    /** Inside the return frame's ring or the block round it: x 0..5, z -3..2 (the opening's corner is (2, -1)). */
    static boolean nearFrame(int x, int z) {
        return x >= 0 && x <= 5 && z >= -3 && z <= 2;
    }

    /** Inside the island shrine's 5x5 (cleared and floored by the shrine itself). */
    static boolean inShrine(int x, int z) {
        int r = RiftShrine.R;
        return Math.abs(x - io.github.rowena151.endoverhaul.rift.RiftLattice.SAT_DX) <= r && Math.abs(z - io.github.rowena151.endoverhaul.rift.RiftLattice.SAT_DZ) <= r;
    }

    /** The broken frame's corner, south-west. */
    static boolean inBrokenFrame(int x, int z) {
        return x >= -5 && x <= -2 && z >= 2 && z <= 5;
    }

    /** The floor, walls and air of the room. */
    static void room(ArrivalRoomPiece p) {
        for (int x = -R; x <= R; x++)
            for (int z = -R; z <= R; z++) {
                p.fill(x, -3, z, x, -1, z, b(Blocks.END_STONE));
                p.foundation(x, -4, z, b(Blocks.END_STONE), FOUNDATION);
                p.set(x, 0, z, floor(p, x, z));
                p.fill(x, 1, z, x, 6, z, b(Blocks.AIR));
            }
        for (int i = -R; i <= R; i++) {
            wall(p, i, -R, Direction.SOUTH, i);
            wall(p, i, R, Direction.NORTH, -i);
            wall(p, -R, i, Direction.EAST, -i);
            wall(p, R, i, Direction.WEST, i);
        }
        doorway(p);
    }

    /** The floor at (x, z): a medallion round the return frame, a purpur border inside the walls, worn bricks between. */
    private static BlockState floor(ArrivalRoomPiece p, int x, int z) {
        double n = p.rand(x * 37 + z * 11 + 800);
        if (Math.abs(x) == R || Math.abs(z) == R) return b(ModGround.VOID_SLATE_BRICKS.get());
        if (x >= 2 && x <= 3 && z >= -1 && z <= 0) return b(ModGround.VOID_SLATE_TILES.get()); // under the opening
        if (x >= 1 && x <= 4 && z >= -2 && z <= 1) return b(ModGround.POLISHED_VOID_SLATE.get()); // under the ring
        if (nearFrame(x, z)) return n < 0.12 ? b(ModGround.COBBLED_VOID_SLATE.get()) : b(ModGround.VOID_SLATE_BRICKS.get());
        if (Math.abs(x) == R - 1 || Math.abs(z) == R - 1) return n < 0.18 ? b(ModCities.CRUMBLED_PURPUR.get()) : b(Blocks.PURPUR_BLOCK);
        // The way in from the door to the medallion.
        if (x >= DOOR_X - 1 && x <= DOOR_X + 1 && z > 2) return n < 0.15 ? b(ModLith.WORN_END_STONE.get()) : b(ModGround.POLISHED_VOID_SLATE.get());
        return n < 0.2 ? b(ModLith.WORN_END_STONE.get()) : n < 0.27 ? b(ModGround.CRUSTED_END_STONE.get()) : b(Blocks.END_STONE_BRICKS);
    }

    /** Whether wall position {@code i} (along its wall, -R..R) is a pilaster: the corners and every third block. */
    private static boolean pilaster(int i) {
        return Math.floorMod(i, 3) == 0;
    }

    /**
     * One wall block column at (x, z), {@code in} facing into the room, {@code i} its place along the wall: pilasters
     * of purpur on void slate, panels of end stone bricks broken to 1..3 high with a slab or stair on the break.
     */
    private static void wall(ArrivalRoomPiece p, int x, int z, Direction in, int i) {
        if (inShrine(x, z)) return;
        boolean door = z == R && Math.abs(x - DOOR_X) <= 1;
        if (door) return;
        boolean corner = Math.abs(x) == R && Math.abs(z) == R;
        boolean byDoor = z == R && Math.abs(x - DOOR_X) <= 3;
        if (corner || pilaster(i) || byDoor && Math.abs(x - DOOR_X) == 2) {
            int h = corner ? 5 : byDoor ? 5 : 3 + (int) (p.rand(x * 13 + z * 17 + 300) * 2.2);
            p.set(x, 1, z, b(ModGround.POLISHED_VOID_SLATE.get()));
            for (int y = 2; y < h; y++) p.set(x, y, z, b(Blocks.PURPUR_PILLAR));
            if (p.rand(x * 7 + z * 3 + 310) < 0.7 || corner || byDoor) {
                p.set(x, h, z, b(Blocks.END_STONE_BRICKS));
                if (h + 1 <= 6) p.set(x, h + 1, z, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
            } else p.set(x, h, z, b(ModCities.CRUMBLED_PURPUR.get()));
            // A plinth stair at the pilaster's foot inside.
            if (!corner) {
                int ix = x + in.getStepX(), iz = z + in.getStepZ();
                if (!nearFrame(ix, iz) && !inShrine(ix, iz) && !inBrokenFrame(ix, iz)) p.set(ix, 1, iz, stair(ModGround.VOID_SLATE_BRICK_STAIRS.get(), in.getOpposite(), false));
            }
            return;
        }
        // A panel: its height rolls 1..3 (full height beside the door), worn toward the top.
        int h = byDoor ? 4 : 1 + (int) (p.rand(x * 31 + z * 7) * 3.4);
        h = Math.min(h, 4);
        p.set(x, 1, z, b(ModGround.VOID_SLATE_BRICKS.get()));
        for (int y = 2; y <= h; y++) {
            double m = p.rand(x * 19 + z * 23 + y * 5 + 400);
            p.set(x, y, z, m < 0.15 ? b(ModLith.WORN_END_STONE.get()) : m < 0.22 ? b(ModCities.CRUMBLED_PURPUR.get()) : b(Blocks.END_STONE_BRICKS));
        }
        double cap = p.rand(x * 29 + z * 31 + 500);
        if (byDoor) p.set(x, h + 1, z, slab(Blocks.END_STONE_BRICK_SLAB, false));
        else if (cap < 0.4) p.set(x, h + 1, z, slab(Blocks.END_STONE_BRICK_SLAB, false));
        else if (cap < 0.6) p.set(x, h + 1, z, stair(Blocks.END_STONE_BRICK_STAIRS, in.getClockWise(), false));
        // A window slit in a tall panel.
        if (h >= 3 && p.rand(x * 41 + z * 43 + 600) < 0.35) p.set(x, 2, z, b(ModGround.VOID_SLATE_BRICK_WALL.get()));
    }

    /** The south doorway: an arch of upside-down stairs and a keystone between the door's pilasters, a step outside. */
    private static void doorway(ArrivalRoomPiece p) {
        int z = R;
        p.set(DOOR_X - 1, 4, z, stair(Blocks.END_STONE_BRICK_STAIRS, Direction.WEST, true));
        p.set(DOOR_X, 4, z, b(Blocks.PURPUR_BLOCK));
        p.set(DOOR_X + 1, 4, z, stair(Blocks.END_STONE_BRICK_STAIRS, Direction.EAST, true));
        p.set(DOOR_X - 1, 5, z, slab(Blocks.END_STONE_BRICK_SLAB, false));
        p.set(DOOR_X, 5, z, b(Blocks.END_STONE_BRICKS));
        p.set(DOOR_X + 1, 5, z, slab(Blocks.END_STONE_BRICK_SLAB, false));
        p.set(DOOR_X, 6, z, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        for (int x = DOOR_X - 1; x <= DOOR_X + 1; x++) p.set(x, 0, z, b(ModGround.POLISHED_VOID_SLATE.get()));
    }

    /** Rubble along the walls inside, a fallen pilaster drum or two, chorus at the walls' feet: never on the frame, the door's way, the shrine or the broken frame. */
    static void dress(ArrivalRoomPiece p) {
        BlockState flower = Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE);
        for (int x = -R + 1; x <= R - 1; x++)
            for (int z = -R + 1; z <= R - 1; z++) {
                boolean edge = Math.abs(x) == R - 1 || Math.abs(z) == R - 1;
                if (!edge || nearFrame(x, z) || inShrine(x, z) || inBrokenFrame(x, z)) continue;
                if (Math.abs(x - DOOR_X) <= 1 && z > 0) continue;
                double m = p.rand(x * 61 + z * 67 + 700);
                if (m < 0.14) p.set(x, 1, z, slab(m < 0.07 ? Blocks.END_STONE_BRICK_SLAB : ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
                else if (m < 0.2) p.set(x, 1, z, b(ModCities.CRUMBLED_PURPUR.get()));
                else if (m < 0.24) {
                    p.set(x, 0, z, b(Blocks.END_STONE));
                    p.set(x, 1, z, flower);
                }
            }
        // A pilaster drum fallen across the floor, north-east of the frame, lying east-west.
        if (p.rand(710) < 0.7) {
            int z = -R + 2, x0 = 1 + (int) (p.rand(711) * 2);
            for (int x = x0; x < x0 + 2; x++) p.set(x, 1, z - 1, Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        // Lamps hung inside the doorway's pilasters.
        for (int s = -1; s <= 1; s += 2) p.set(DOOR_X + 2 * s, 4, R - 1, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.NORTH));
    }
}
