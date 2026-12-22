package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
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
 * A satellite's arrival room (not the Eyrie's): a roofless ruined hall, never a plain square in plan. Its 13 by 13 core
 * carries, by the piece's seed, an apse or a shallow window bay at the back (north), side chapels off the west and east
 * walls, notched or chamfered north-east and south-east corners, a clipped south-west corner, and a porch before the
 * arched south door (a portico, a walled narthex, or a portico half fallen). Pilastered walls of three heights with a
 * base course of void slate and broken tops, taller round the apse; a patterned floor with a medallion round the return
 * frame, a purpur border inside every wall, lamps on the pilasters, rubble and chorus along the walls, a reliquary in
 * the apse, a bench in the bay and a tomb, lamp niche or overgrowth in each chapel. The return frame, the broken frame
 * and the shrine of the island's Rift Gate half are the piece's own; this keeps clear of them: the frame's ring and a
 * block round it, the shrine's 5x5 at {@link io.github.rowena151.endoverhaul.rift.RiftLattice#SAT_DX}, and the broken
 * frame's corner.
 */
final class ArrivalRoomRuin {
    private ArrivalRoomRuin() {}

    /** Half-width of the room's core: its walls stand on this ring. */
    static final int R = 6;
    /** How far the room reaches from its centre with its apse, chapels and porch (the piece's box). */
    static final int REACH = 10;
    /** The doorway's middle three blocks on the south wall (z = R). */
    private static final int DOOR_X = 1;
    /** How far the floor's foundation reaches down to meet the island. */
    static final int FOUNDATION = 12;

    private static final int APSE = 0, BAY = 1, FLAT = 2;
    private static final int SQUARE = 0, NOTCH = 1, CHAMFER = 2;
    private static final int PORTICO = 0, NARTHEX = 1, FALLEN = 2, NO_PORCH = 3;

    /**
     * The room's plan, drawn from the piece's seed; {@code square} is the plain 13x13 room of a ruin saved before the
     * plans (no porch, its panels capped as they were), so a half-generated old room is finished as it began.
     */
    record Plan(int back, boolean chapelW, boolean chapelE, int ne, int se, boolean clipSw, int porch, boolean square) {
        private static final Plan SQUARE_RUIN = new Plan(FLAT, false, false, SQUARE, SQUARE, false, NO_PORCH, true);

        static Plan of(ArrivalRoomPiece p) {
            if (!p.planned) return SQUARE_RUIN;
            int back = (int) (p.rand(901) * 3);
            boolean w = p.rand(902) < 0.55, e = p.rand(903) < 0.45;
            if (back == FLAT && !w && !e) w = true; // never the bare square
            int ne = (int) (p.rand(904) * 3), se = (int) (p.rand(905) * 3);
            return new Plan(back, w, e, ne, se, p.rand(906) < 0.5, (int) (p.rand(907) * 3), false);
        }

        /** Whether (x, z) is inside the room's plan (walls included). */
        boolean mask(int x, int z) {
            if (Math.abs(x) <= R && Math.abs(z) <= R) {
                if (x > 0 && z < 0 && cut(ne, x, -z)) return false;
                if (x > 0 && z > 0 && cut(se, x, z)) return false;
                return !(clipSw && -x + z >= 2 * R); // the clip keeps its walls off the broken frame
            }
            if (back == APSE && (z == -R - 1 || z == -R - 2) && x >= -1 && x <= 5) return true;
            if (back == APSE && z == -R - 3 && x >= 0 && x <= 4) return true;
            if (back == APSE && z == -R - 4 && x >= 1 && x <= 3) return true;
            if (back == BAY && z >= -R - 2 && z <= -R - 1 && x >= 0 && x <= 4) return true;
            if (chapelW && x >= -R - 3 && x <= -R - 1 && Math.abs(z) <= 2) return true;
            return chapelE && x >= R + 1 && x <= R + 3 && Math.abs(z) <= 2;
        }

        private static boolean cut(int form, int a, int b) {
            return form == NOTCH ? a >= R - 1 && b >= R - 1 : form == CHAMFER && a + b >= 2 * R - 1;
        }

        /** Whether (x, z) is a wall: in the plan with open ground beside it (diagonals count), bar the doorway. */
        boolean wall(int x, int z) {
            if (!mask(x, z) || door(x, z)) return false;
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++)
                    if (!mask(x + dx, z + dz)) return true;
            return false;
        }

        /** Whether (x, z) is open floor inside the walls. */
        boolean inside(int x, int z) {
            return mask(x, z) && !wall(x, z);
        }

        /** The apse's or bay's floor, beyond the core's north wall line. */
        boolean sanctuary(int x, int z) {
            return z < -R && mask(x, z);
        }

        boolean chapel(int x, int z) {
            return Math.abs(x) > R && mask(x, z);
        }
    }

    static boolean door(int x, int z) {
        return z == R && Math.abs(x - DOOR_X) <= 1;
    }

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState stair(Block block, Direction facing, boolean top) {
        return block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    private static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    private static BlockState rod(Direction d) {
        return Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, d);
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

    /** The floor, walls, air and porch of the room. */
    static void room(ArrivalRoomPiece p) {
        Plan plan = Plan.of(p);
        for (int x = -REACH; x <= REACH; x++)
            for (int z = -REACH; z <= REACH; z++) {
                if (!plan.mask(x, z)) continue;
                p.fill(x, -3, z, x, -1, z, b(Blocks.END_STONE));
                p.foundation(x, -4, z, b(Blocks.END_STONE), FOUNDATION);
                p.set(x, 0, z, floor(p, plan, x, z));
                p.fill(x, 1, z, x, 7, z, b(Blocks.AIR));
            }
        for (int x = -REACH; x <= REACH; x++)
            for (int z = -REACH; z <= REACH; z++)
                if (plan.wall(x, z)) wall(p, plan, x, z);
        doorway(p);
        porch(p, plan);
    }

    /** The side of wall (x, z) that faces into the room: toward open floor, else toward the room's middle. */
    private static Direction inward(Plan plan, int x, int z) {
        for (Direction d : Direction.Plane.HORIZONTAL)
            if (plan.inside(x + d.getStepX(), z + d.getStepZ())) return d;
        return Math.abs(x) >= Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
    }

    /** The floor at (x, z): a medallion round the return frame, a purpur border inside the walls, worn bricks between. */
    private static BlockState floor(ArrivalRoomPiece p, Plan plan, int x, int z) {
        double n = p.rand(x * 37 + z * 11 + 800);
        if (plan.wall(x, z)) return b(ModGround.VOID_SLATE_BRICKS.get());
        if (x >= 2 && x <= 3 && z >= -1 && z <= 0) return b(ModGround.VOID_SLATE_TILES.get()); // under the opening
        if (x >= 1 && x <= 4 && z >= -2 && z <= 1) return b(ModGround.POLISHED_VOID_SLATE.get()); // under the ring
        if (nearFrame(x, z)) return n < 0.12 ? b(ModGround.COBBLED_VOID_SLATE.get()) : b(ModGround.VOID_SLATE_BRICKS.get());
        // The apse or bay: tiles, a purpur line down its middle to the reliquary.
        if (plan.sanctuary(x, z)) return x == 2 ? b(Blocks.PURPUR_BLOCK) : n < 0.15 ? b(ModGround.COBBLED_VOID_SLATE.get()) : b(ModGround.VOID_SLATE_TILES.get());
        if (plan.chapel(x, z)) return n < 0.2 ? b(ModLith.WORN_END_STONE.get()) : b(ModGround.POLISHED_VOID_SLATE.get());
        if (door(x, z)) return b(ModGround.POLISHED_VOID_SLATE.get());
        boolean border = false;
        for (Direction d : Direction.Plane.HORIZONTAL) border |= plan.wall(x + d.getStepX(), z + d.getStepZ());
        if (border) return n < 0.18 ? b(ModCities.CRUMBLED_PURPUR.get()) : b(Blocks.PURPUR_BLOCK);
        // The way in from the door to the medallion.
        if (x >= DOOR_X - 1 && x <= DOOR_X + 1 && z > 2) return n < 0.15 ? b(ModLith.WORN_END_STONE.get()) : b(ModGround.POLISHED_VOID_SLATE.get());
        return n < 0.2 ? b(ModLith.WORN_END_STONE.get()) : n < 0.27 ? b(ModGround.CRUSTED_END_STONE.get()) : b(Blocks.END_STONE_BRICKS);
    }

    /**
     * One wall column at (x, z): pilasters of purpur on void slate at corners, beside the door and every third block
     * along a straight run; panels of end stone bricks broken to 1..3 high between them, with a slab or stair on the
     * break. Round the apse the walls stand a block taller and are pierced more often.
     */
    private static void wall(ArrivalRoomPiece p, Plan plan, int x, int z) {
        if (inShrine(x, z)) return;
        Direction in = inward(plan, x, z);
        boolean runX = plan.wall(x - 1, z) && plan.wall(x + 1, z), runZ = plan.wall(x, z - 1) && plan.wall(x, z + 1);
        boolean corner = !(runX ^ runZ);
        int along = runX ? x : z;
        boolean byDoor = z == R && Math.abs(x - DOOR_X) <= 3;
        boolean tall = z < -R || z == -R && plan.back != FLAT && x >= -1 && x <= 5;
        int lift = tall ? 1 : 0;
        boolean jamb = byDoor && Math.abs(x - DOOR_X) == 2;
        // A clipped corner is a run of corner columns: every other one is a pilaster, or they stand in a rank like organ pipes.
        boolean pilaster = corner ? (x & 1) == 0 || Math.abs(x) == Math.abs(z) && Math.abs(x) == R : Math.floorMod(along, 3) == 0;
        if (pilaster || jamb) {
            // How it has come down to us: whole under its lamp (the door's always), its lamp gone and a slab on the
            // capital, or snapped off short with a crumbled top.
            double age = p.rand(x * 7 + z * 3 + 310);
            boolean whole = jamb || age < 0.3, snapped = !whole && age > 0.62;
            int h = snapped ? 2 + (int) (p.rand(x * 13 + z * 17 + 300) * 2.4) : (corner || jamb ? 5 : 4) + lift;
            h = Math.min(h, 6);
            p.set(x, 1, z, b(ModGround.POLISHED_VOID_SLATE.get()));
            for (int y = 2; y < h; y++) p.set(x, y, z, b(Blocks.PURPUR_PILLAR));
            if (snapped) p.set(x, h, z, b(ModCities.CRUMBLED_PURPUR_PILLAR.get()));
            else {
                p.set(x, h, z, b(io.github.rowena151.endoverhaul.registry.ModEndStone.CHISELED_END_STONE_BRICKS.get()));
                p.set(x, h + 1, z, whole ? rod(Direction.UP) : slab(Blocks.END_STONE_BRICK_SLAB, false));
            }
            // A plinth stair at the pilaster's foot inside.
            int ix = x + in.getStepX(), iz = z + in.getStepZ();
            if (!corner && plan.inside(ix, iz) && !nearFrame(ix, iz) && !inShrine(ix, iz) && !inBrokenFrame(ix, iz) && !door(ix, iz + 1))
                p.set(ix, 1, iz, stair(ModGround.VOID_SLATE_BRICK_STAIRS.get(), in.getOpposite(), false));
            return;
        }
        // A panel: its height rolls 1..3 (full height beside the door and round the apse), worn toward the top.
        int h = byDoor ? 4 : tall ? 3 + (int) (p.rand(x * 31 + z * 7) * 2) : 1 + (int) (p.rand(x * 31 + z * 7) * 3.4);
        h = Math.min(h, 4);
        p.set(x, 1, z, b(ModGround.VOID_SLATE_BRICKS.get()));
        for (int y = 2; y <= h; y++) {
            double m = p.rand(x * 19 + z * 23 + y * 5 + 400);
            p.set(x, y, z, m < 0.15 ? b(ModLith.WORN_END_STONE.get()) : m < 0.22 ? b(ModCities.CRUMBLED_PURPUR.get()) : b(Blocks.END_STONE_BRICKS));
        }
        double cap = p.rand(x * 29 + z * 31 + 500);
        Direction side = runX ? Direction.EAST : Direction.SOUTH;
        if (byDoor || tall && cap < 0.7) p.set(x, h + 1, z, slab(Blocks.END_STONE_BRICK_SLAB, false));
        else if (cap < 0.4) p.set(x, h + 1, z, slab(Blocks.END_STONE_BRICK_SLAB, false));
        else if (cap < 0.6) p.set(x, h + 1, z, stair(Blocks.END_STONE_BRICK_STAIRS, plan.square ? in.getClockWise() : cap < 0.5 ? side : side.getOpposite(), false));
        // A window slit in a tall panel: a lancet of two in the apse.
        if (h >= 3 && p.rand(x * 41 + z * 43 + 600) < (tall ? 0.6 : 0.35)) {
            p.set(x, 2, z, b(ModGround.VOID_SLATE_BRICK_WALL.get()));
            if (tall) p.set(x, 3, z, b(ModGround.VOID_SLATE_BRICK_WALL.get()));
        }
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
        p.set(DOOR_X, 6, z, rod(Direction.UP));
    }

    /**
     * The porch before the door, two blocks deep between the door's pilaster lines (x -1..3) with a step down beyond:
     * a portico of two columns under a lintel and a low pediment, a narthex of low walls ending in lamp piers, or a
     * portico whose east column has broken and whose lintel lies in pieces on the porch.
     */
    private static void porch(ArrivalRoomPiece p, Plan plan) {
        if (plan.porch == NO_PORCH) return;
        int x0 = DOOR_X - 2, x1 = DOOR_X + 2, z0 = R + 1, z1 = R + 2;
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1 + 1; z++) {
                boolean step = z == z1 + 1;
                if (step && Math.abs(x - DOOR_X) > 1) continue;
                p.fill(x, -3, z, x, -1, z, b(Blocks.END_STONE));
                p.foundation(x, -4, z, b(Blocks.END_STONE), FOUNDATION);
                p.fill(x, 1, z, x, 6, z, b(Blocks.AIR));
                double n = p.rand(x * 53 + z * 59 + 950);
                p.set(x, 0, z, step ? b(ModGround.VOID_SLATE_BRICKS.get())
                        : x == x0 || x == x1 ? b(ModGround.VOID_SLATE_BRICKS.get()) : n < 0.2 ? b(ModGround.COBBLED_VOID_SLATE.get()) : b(ModGround.POLISHED_VOID_SLATE.get()));
                if (step) p.set(x, 1, z, b(Blocks.AIR));
            }
        // The step down: stairs before the porch, their backs to the door.
        for (int x = DOOR_X - 1; x <= DOOR_X + 1; x++) p.set(x, 0, z1 + 1, stair(ModGround.VOID_SLATE_BRICK_STAIRS.get(), Direction.NORTH, false));
        if (plan.porch == NARTHEX) {
            for (int x : new int[] {x0, x1}) {
                Direction in = x == x0 ? Direction.EAST : Direction.WEST;
                p.set(x, 1, z0, b(ModGround.VOID_SLATE_BRICKS.get()));
                p.set(x, 2, z0, b(Blocks.END_STONE_BRICKS));
                p.set(x, 3, z0, stair(Blocks.END_STONE_BRICK_STAIRS, in.getOpposite(), false));
                p.set(x, 1, z1, b(ModGround.POLISHED_VOID_SLATE.get()));
                for (int y = 2; y <= 3; y++) p.set(x, y, z1, b(Blocks.PURPUR_PILLAR));
                p.set(x, 4, z1, b(Blocks.END_STONE_BRICKS));
                p.set(x, 5, z1, rod(Direction.UP));
            }
            return;
        }
        boolean fallen = plan.porch == FALLEN;
        for (int x : new int[] {x0, x1}) {
            boolean broken = fallen && x == x1;
            p.set(x, 1, z1, b(ModGround.POLISHED_VOID_SLATE.get()));
            p.set(x, 2, z1, b(Blocks.PURPUR_PILLAR));
            if (broken) {
                p.set(x, 3, z1, b(ModCities.CRUMBLED_PURPUR.get()));
                continue;
            }
            p.set(x, 3, z1, b(Blocks.PURPUR_PILLAR));
            p.set(x, 4, z1, b(Blocks.END_STONE_BRICKS));
            p.set(x, 5, z1, stair(Blocks.END_STONE_BRICK_STAIRS, x == x0 ? Direction.EAST : Direction.WEST, false));
        }
        if (fallen) {
            // What is left of the lintel over the standing column, the rest on the porch floor.
            p.set(x0 + 1, 4, z1, slab(Blocks.END_STONE_BRICK_SLAB, true));
            p.set(DOOR_X + 1, 1, z0, slab(Blocks.END_STONE_BRICK_SLAB, false));
            p.set(x1, 1, z0, b(ModCities.CRUMBLED_PURPUR.get()));
            p.set(x1 - 1, 1, z1, Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            return;
        }
        for (int x = x0 + 1; x < x1; x++) p.set(x, 4, z1, slab(Blocks.END_STONE_BRICK_SLAB, true));
        for (int x = x0 + 1; x < x1; x++)
            p.set(x, 5, z1, x == DOOR_X ? b(Blocks.END_STONE_BRICKS) : stair(Blocks.END_STONE_BRICK_STAIRS, x < DOOR_X ? Direction.EAST : Direction.WEST, false));
        p.set(DOOR_X, 6, z1, rod(Direction.UP));
    }

    /** Rubble along the walls inside, a fallen pilaster drum, chorus at the walls' feet, and the apse's, bay's and chapels' furnishings. */
    static void dress(ArrivalRoomPiece p) {
        Plan plan = Plan.of(p);
        BlockState flower = Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE);
        for (int x = -REACH; x <= REACH; x++)
            for (int z = -REACH; z <= REACH; z++) {
                if (!plan.inside(x, z) || plan.sanctuary(x, z) || plan.chapel(x, z)) continue;
                boolean edge = false;
                for (Direction d : Direction.Plane.HORIZONTAL) edge |= plan.wall(x + d.getStepX(), z + d.getStepZ());
                if (!edge || nearFrame(x, z) || inShrine(x, z) || inBrokenFrame(x, z)) continue;
                if (Math.abs(x - DOOR_X) <= 1 && z > 0) continue;
                if (Math.abs(x) == R && Math.abs(z) <= 2 || z == -R && x >= -1 && x <= 5) continue; // a chapel's or the apse's mouth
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
            int z = -R + 1, x0 = 1 + (int) (p.rand(711) * 2);
            for (int x = x0; x < x0 + 2; x++)
                if (plan.inside(x, z)) p.set(x, 1, z, Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        // Lamps hung inside the doorway's pilasters.
        for (int s = -1; s <= 1; s += 2) p.set(DOOR_X + 2 * s, 4, R - 1, rod(Direction.NORTH));
        if (plan.back == APSE) {
            // The reliquary in the apse's end niche: a pale lamp on a brick pedestal under a slab, a step before it.
            int z = -R - 3;
            p.set(2, 1, z, b(ModGround.VOID_SLATE_BRICKS.get()));
            p.set(2, 2, z, b(ModTearPond.PALE_FROGLIGHT.get()));
            p.set(2, 3, z, slab(ModGround.VOID_SLATE_BRICK_SLAB.get(), false));
            p.set(2, 1, z + 1, slab(ModGround.POLISHED_VOID_SLATE_SLAB.get(), false));
        } else if (plan.back == BAY) {
            // A stone bench in the window bay, its back to the window.
            for (int x = 1; x <= 3; x++) p.set(x, 1, -R - 1, stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), Direction.NORTH, false));
            p.set(2, 2, -R - 2, b(ModGround.VOID_SLATE_BRICK_WALL.get()));
            p.set(2, 3, -R - 2, b(ModGround.VOID_SLATE_BRICK_WALL.get()));
        }
        if (plan.chapelW) chapel(p, -1, (int) (p.rand(920) * 3));
        if (plan.chapelE) chapel(p, 1, (int) (p.rand(921) * 3));
    }

    /**
     * A side chapel's furnishing ({@code side} -1 west, 1 east): a tomb along its back wall under a lid of slabs, a
     * lamp set in its back wall over a sill, or rubble and dead chorus where its floor has broken.
     */
    private static void chapel(ArrivalRoomPiece p, int side, int kind) {
        int back = side * (R + 2), wallX = side * (R + 3);
        Direction toRoom = side < 0 ? Direction.EAST : Direction.WEST;
        if (kind == 0) {
            for (int z = -1; z <= 1; z++) p.set(back, 1, z, z == 0 ? b(ModGround.POLISHED_VOID_SLATE.get()) : stair(ModGround.POLISHED_VOID_SLATE_STAIRS.get(), z < 0 ? Direction.SOUTH : Direction.NORTH, false));
            p.set(back, 2, 0, slab(Blocks.PURPUR_SLAB, false));
        } else if (kind == 1) {
            p.set(wallX, 2, 0, b(ModTearPond.VIOLET_FROGLIGHT.get()));
            p.set(back, 1, 0, stair(ModGround.VOID_SLATE_BRICK_STAIRS.get(), toRoom.getOpposite(), false));
            for (int z = -1; z <= 1; z += 2) p.set(back, 1, z, slab(ModGround.VOID_SLATE_BRICK_SLAB.get(), false));
        } else {
            BlockState flower = Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, ChorusFlowerBlock.DEAD_AGE);
            p.set(back, 0, -1, b(Blocks.END_STONE));
            p.set(back, 1, -1, Blocks.CHORUS_PLANT.defaultBlockState().setValue(net.minecraft.world.level.block.PipeBlock.DOWN, true).setValue(net.minecraft.world.level.block.PipeBlock.UP, true));
            p.set(back, 2, -1, flower);
            p.set(back, 1, 1, b(ModCities.CRUMBLED_PURPUR.get()));
            p.set(back - side, 1, 1, slab(ModGround.COBBLED_VOID_SLATE_SLAB.get(), false));
            p.set(back, 0, 0, b(ModGround.COBBLED_VOID_SLATE.get()));
        }
    }
}
