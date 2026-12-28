package io.github.rowena151.endoverhaul.city;

import static io.github.rowena151.endoverhaul.city.CityPlan.*;

import io.github.rowena151.endoverhaul.registry.ModEndStone;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Wick's room (docs/10): a round gallery of glass on a tower, halfway up, its floor carried on eaves all round. The tower's beam stops
 * at it, and two doors lead out of the shaft. The dragons wanted their cities seen from far off, so somebody is kept up here to
 * hold a light; what the others were lit with stands round it.
 *
 * <p>Its own coordinates: the tower's middle at (6, 6), the floor at 0, which is the tower's own floor there, the glass from 1 to 4.
 */
final class CityLampRoom {
    private CityLampRoom() {}

    static final int WIDE = 13, HIGH = 7, UNDER = 2;
    /** The ways it is built: one great ring of lamps hung over the way round, a store of lamps, lamps housed in the four corners behind coloured glass. */
    static final int RING = 0, STORE = 1, HOUSED = 2, KINDS = 3;
    private static final int GONE = 175, SIDE = 176, LIT = 177;

    private static final int MID = 6;

    /** How many blocks a column lies outside the round of radius {@code r} with its corners cut; 0 or less: within. */
    private static boolean round(int x, int z, int r) {
        int dx = Math.abs(x - MID), dz = Math.abs(z - MID);
        return Math.max(dx, dz) <= r && dx + dz <= r + r / 2 + 1;
    }

    /** The tower's own walls and shaft, which are not touched but for the doors. */
    private static boolean tower(int x, int z) {
        int dx = Math.abs(x - MID), dz = Math.abs(z - MID);
        return Math.max(dx, dz) <= 2 && dx + dz < 4;
    }

    private static Direction in(int x, int z) {
        int dx = x - MID, dz = z - MID;
        return Math.abs(dx) >= Math.abs(dz) ? dx > 0 ? Direction.WEST : Direction.EAST : dz > 0 ? Direction.NORTH : Direction.SOUTH;
    }

    static void draw(CityPlan p, int kind) {
        for (int x = 0; x < WIDE; x++)
            for (int z = 0; z < WIDE; z++) {
                if (tower(x, z)) continue;
                boolean floor = round(x, z, 5), glass = floor && !round(x, z, 4), eaves = round(x, z, 6) && !floor;
                if (eaves) {
                    p.set(x, 0, z, eave(in(x, z)));
                    p.set(x, 5, z, eave(in(x, z)));
                }
                if (!floor) continue;
                p.set(x, 0, z, PURPUR);
                p.set(x, 5, z, PURPUR);
                // a rib wherever the round turns, and in the middle of each side
                int dx = Math.abs(x - MID), dz = Math.abs(z - MID);
                boolean rib = Math.min(dx, dz) == 3 || dx == 4 && dz == 4;
                for (int y = 1; y <= 4; y++) p.set(x, y, z, !glass ? AIR : rib ? pillar() : y == 1 ? BRICK : GLASS);
                if (round(x, z, 4)) p.set(x, 6, z, round(x, z, 3) ? PURPUR : slab(false));
                // the floor on its eaves, drawn in to the tower
                if (round(x, z, 4)) p.set(x, -1, z, round(x, z, 3) ? PURPUR : eave(in(x, z)));
                if (round(x, z, 3)) p.set(x, -2, z, eave(in(x, z)));
            }
        for (Direction d : new Direction[] {Direction.WEST, Direction.SOUTH}) { // the doors out of the shaft, where none of its winding steps is in the way or leans on the wall
            int x = MID + 2 * d.getStepX(), z = MID + 2 * d.getStepZ();
            p.set(x, 1, z, AIR);
            p.set(x, 2, z, AIR);
            p.set(x, 3, z, of(ModEndStone.CHISELED_END_STONE_BRICKS));
        }
        switch (kind) {
            case RING -> ring(p);
            case STORE -> store(p);
            default -> housed(p);
        }
        // on the roof what it all is for: the one lamp that shows from the ground
        for (int i = -1; i <= 1; i += 2) {
            p.set(MID + 4 * i, 6, MID, pillar());
            p.set(MID, 6, MID + 4 * i, pillar());
            if (p.worn) continue;
            p.set(MID + 4 * i, 7, MID, rod(Direction.UP));
            p.set(MID, 7, MID + 4 * i, rod(Direction.UP));
        }
        p.folk.add(new Someone(Who.WICK, new net.minecraft.core.BlockPos(MID - 3, 1, MID + 2), 90));
        if (p.worn) fallen(p);
        for (int x = 0; x < WIDE; x++) for (int z = 0; z < WIDE; z++) if (round(x, z, 4) && !tower(x, z) && (Math.abs(x - MID) <= 3 && Math.abs(z - MID) <= 3)) p.way.add(new net.minecraft.core.BlockPos(x, 0, z));
    }

    /** Whether a lamp still burns: some of a ruin's have gone out, and hang there without. */
    private static boolean lit(CityPlan p, int x, int y, int z) {
        return !p.worn || p.roll(x, y, z, LIT) < 0.35;
    }

    private static void ring(CityPlan p) {
        int[][] at = {{2, 5}, {2, 7}, {10, 5}, {10, 7}, {5, 2}, {7, 2}, {5, 10}, {7, 10}, {3, 3}, {9, 3}, {3, 9}, {9, 9}};
        for (int[] q : at) {
            p.set(q[0], 4, q[1], chain(Direction.Axis.Y));
            if (lit(p, q[0], 3, q[1])) p.set(q[0], 3, q[1], rod(Direction.DOWN));
        }
    }

    private static void store(CityPlan p) {
        for (int x = 4; x <= 8; x++) // two counters along the glass, and lamps set out on them to be seen to
            for (int z : new int[] {2, 10}) {
                if (x == MID && z == 10) continue;
                p.set(x, 1, z, slab(true));
                BlockState on = x % 2 == 0 ? rod(Direction.UP) : x == 5 ? of(ModEndStone.FIRST_URN) : null;
                if (on != null && (lit(p, x, 2, z) || x == 5)) p.set(x, 2, z, on);
            }
        for (int z = 5; z <= 7; z += 2) {
            p.set(10, 1, z, BRICK);
            p.set(10, 2, z, slab(false));
        }
        p.set(10, 1, 6, chain(Direction.Axis.Z));
        for (int[] q : new int[][] {{3, 3}, {9, 9}}) {
            p.set(q[0], 4, q[1], chain(Direction.Axis.Y));
            if (lit(p, q[0], 3, q[1])) p.set(q[0], 3, q[1], rod(Direction.DOWN));
        }
    }

    private static void housed(CityPlan p) {
        for (int x : new int[] {3, 9})
            for (int z : new int[] {3, 9}) {
                p.set(x, 1, z, of(ModEndStone.CHISELED_END_STONE_BRICKS));
                if (lit(p, x, 2, z)) p.set(x, 2, z, rod(Direction.UP));
                p.set(x, 3, z, GLASS);
                p.set(x, 4, z, pillar());
            }
        for (Direction d : Direction.Plane.HORIZONTAL) p.set(MID + 4 * d.getStepX(), 1, MID + 4 * d.getStepZ(), stairs(d));
    }

    /** One side of the round has gone, glass, floor and all, and the rest of the glass is holed. */
    private static void fallen(CityPlan p) {
        Direction side = Direction.from2DDataValue((int) (p.roll(SIDE) * 4));
        for (int x = 0; x < WIDE; x++)
            for (int z = 0; z < WIDE; z++) {
                if (tower(x, z)) continue;
                int out = (x - MID) * side.getStepX() + (z - MID) * side.getStepZ(), off = Math.abs((x - MID) * side.getStepZ()) + Math.abs((z - MID) * side.getStepX());
                double ragged = p.roll(x, 0, z, GONE);
                boolean gone = out - off / 3.0 + ragged * 1.5 > 4;
                for (int y = -2; y <= HIGH; y++) {
                    BlockState s = p.at(x, y, z);
                    if (s == null || s.isAir()) continue;
                    if (gone && (y > 0 || out > 4) || s == GLASS && p.roll(x, y, z, GONE) < 0.4) p.set(x, y, z, AIR);
                }
            }
    }
}
