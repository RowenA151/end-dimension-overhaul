package io.github.rowena151.endoverhaul.city;

import static io.github.rowena151.endoverhaul.city.CityPlan.*;

import io.github.rowena151.endoverhaul.config.CityRoomsConfig;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The rooms two storeys high over a house's ground floor (docs/10), where the game has two low ones. The Stilled's
 * workshop: what the city's walls are made of, stacked, and a piece of one half built, held up in its frame, for the city was never
 * finished and they were never told to stop. And the Shulkers' gallery round a vault: ledges and pillars at several
 * heights, so that who comes up the stair is shot at from all of them.
 *
 * <p>Its own coordinates: walls at 1 and 12, the floor at 0, the game's roof on it at 8. The stair up from the ground floor comes out
 * at (5, 0, 4); a tower stands on the roof over {@code post}, whose shaft goes on down to this floor.
 */
final class CityHouse {
    private CityHouse() {}

    static final int WIDE = 14, HIGH = 7, UNDER = 3;
    /** The ways each is built. */
    static final int WALL = 0, ARCH = 1, TOWER = 2, STEPS = 0, NICHES = 1, PILLARS = 2, KINDS = 3;
    private static final int LOAD = 170, WEAR = 171, FALLEN = 172;
    /** The gallery's vault, for each way it is built. */
    static final BlockPos[] VAULTS = {new BlockPos(10, 5, 11), new BlockPos(7, 3, 11), new BlockPos(3, 1, 11)};

    /** The middle of the tower's shaft in the room's coordinates, from the number a piece keeps: 0..3, each of 5 or 6 across and along. */
    static BlockPos post(int post) {
        return new BlockPos(5 + (post & 1), 1, 5 + (post >> 1 & 1));
    }

    static void workshop(CityPlan p, int kind, int post) {
        shell(p, post);
        switch (kind) {
            case WALL -> wall(p);
            case ARCH -> arch(p);
            default -> tower(p);
        }
        if (p.worn) fallen(p);
        way(p, post);
    }

    static void gallery(CityPlan p, int kind, int post) {
        shell(p, post);
        switch (kind) {
            case STEPS -> steps(p);
            case NICHES -> niches(p);
            default -> pillars(p);
        }
        if (p.worn) fallen(p);
        way(p, post);
        for (var b : vaultWay(kind)) p.way(b);
    }

    // ---- what both have ----

    private static void shell(CityPlan p, int post) {
        p.fill(1, 0, 1, 12, 0, 12, PURPUR);
        p.eaves(0, 0, 0, 13, 13);
        p.fill(2, 1, 2, 11, HIGH, 11, AIR);
        for (int i = 1; i <= 12; i++)
            for (int y = 1; y <= HIGH; y++) {
                BlockState s = i == 1 || i == 12 || i == 4 || i == 9 ? pillar() : y == 4 || y == HIGH ? PURPUR : (i == 3 || i == 6 || i == 7 || i == 10) && (y == 2 || y == 3 || y == 5 || y == 6) ? GLASS : BRICK;
                p.set(i, y, 1, s);
                p.set(i, y, 12, s);
                p.set(1, y, i, s);
                p.set(12, y, i, s);
            }
        // what carries the roof, off the tower's shaft
        for (int z : new int[] {3, 10}) for (int x = 2; x <= 11; x++) p.set(x, HIGH, z, pillar(Direction.Axis.X));
        for (int z : new int[] {3, 10}) {
            p.set(2, HIGH - 1, z, eave(Direction.WEST));
            p.set(11, HIGH - 1, z, eave(Direction.EAST));
        }
        // the stair through the ground floor's ceiling, along its back wall
        p.set(9, -3, 6, slab(false));
        p.set(9, -3, 5, PURPUR);
        p.set(9, -3, 4, slab(true));
        p.set(9, -2, 4, slab(false));
        p.set(8, -2, 4, PURPUR);
        p.set(7, -2, 4, slab(true));
        p.set(7, -1, 4, slab(false));
        p.set(6, -1, 4, PURPUR);
        p.set(5, -1, 4, slab(true));
        p.set(5, 0, 4, slab(false));
        p.fill(6, 0, 4, 9, 0, 4, AIR);
        p.fill(9, 0, 5, 9, 0, 7, AIR);
        for (int x : new int[] {5, 8}) p.up(x, -2, -1, 3, BRICK);
        // the tower's pillar on down to the floor, and a ladder on it where there is no beam
        BlockPos c = post(post);
        p.up(c.getX(), 1, HIGH, c.getZ() + 2, pillar());
        p.up(c.getX(), 1, 4, c.getZ() + 1, of(ModChorusWood.CHORUS_LADDER).setValue(LadderBlock.FACING, Direction.NORTH));
        if (p.worn) return;
        p.set(2, 5, 8, rod(Direction.EAST));
        p.set(11, 5, 5, rod(Direction.WEST));
        p.set(4, 5, 11, rod(Direction.NORTH));
        p.set(9, 5, 2, rod(Direction.SOUTH));
    }

    private static void way(CityPlan p, int post) {
        BlockPos c = post(post);
        for (int x = 2; x <= 8; x++) for (int z = 2; z <= 9; z++) if (z != 4 || x < 5) p.way.add(new BlockPos(x, 0, z));
        for (int y = 1; y <= HIGH; y++) p.way.add(new BlockPos(c.getX(), y, c.getZ() + 2));
        for (int[] q : new int[][] {{9, -3, 6}, {9, -3, 5}, {9, -3, 4}, {9, -2, 4}, {8, -2, 4}, {7, -2, 4}, {7, -1, 4}, {6, -1, 4}, {5, -1, 4}, {5, 0, 4}}) p.way.add(new BlockPos(q[0], q[1], q[2]));
    }

    /** What time took of either: a corner of the walls, and what came down with it. */
    private static void fallen(CityPlan p) {
        boolean east = p.roll(FALLEN) < 0.5;
        int x0 = east ? 12 : 1, in = east ? -1 : 1;
        for (int y = 3; y <= HIGH; y++) {
            int deep = (y - 1) / 2 + (p.roll(x0, y, 12, FALLEN) < 0.5 ? 1 : 0);
            for (int i = 0; i < deep; i++) {
                if (i > 0 || y > 4) p.set(x0 + in * i, y, 12, AIR);
                if (i > 0 || y > 4) p.set(x0, y, 12 - i, AIR);
            }
        }
        for (int i = 1; i <= 4; i++)
            for (int j = 1; i + j <= 5; j++) {
                int x = x0 + in * i, z = 12 - j;
                if (p.solid(x, 1, z) || !p.solid(x, 0, z)) continue;
                double r = p.roll(x, 1, z, WEAR);
                if (r < 0.75) p.set(x, 1, z, r < 0.3 ? BRICK : r < 0.55 ? brickSlab(false) : slab(false));
                if (r < 0.2 && i + j < 4) p.set(x, 2, z, brickSlab(false));
            }
    }

    // ---- the workshop ----

    /** Stone stacked by the wall as it was brought up, squared and level; what was used is missing from the top. */
    private static void stack(CityPlan p, int x0, int z0, int x1, int z1, int high, BlockState s, BlockState top) {
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                int h = high - (p.roll(x, 0, z, LOAD) < 0.35 ? 1 : 0) - (p.worn && p.roll(x, 1, z, LOAD) < 0.4 ? 1 : 0);
                for (int y = 1; y <= h; y++) p.set(x, y, z, s);
                if (h > 0 && h < high) p.set(x, h + 1, z, top);
            }
    }

    /** A frame to work at: two posts and a bar, with the stone it holds. {@code along}: the way its bar runs. */
    private static void frame(CityPlan p, int x, int z, Direction.Axis along, BlockState held) {
        int dx = along == Direction.Axis.X ? 1 : 0, dz = 1 - dx;
        for (int s = -1; s <= 1; s += 2) {
            p.set(x + s * dx, 1, z + s * dz, pillar());
            p.set(x + s * dx, 2, z + s * dz, pillar());
            p.set(x + s * dx, 3, z + s * dz, slab(false));
        }
        p.set(x, 1, z, slab(true));
        p.set(x, 2, z, held);
        if (!p.worn) p.set(x, 3, z, pillar(along));
    }

    private static void stilled(CityPlan p, int x, int z, float yaw, int n) {
        if (n < CityRoomsConfig.workshopStilled()) p.folk.add(new Someone(Who.STILLED, new BlockPos(x, 1, z), yaw));
    }

    /** A length of the city's own wall, laid from the west: done, half done, and its first course. */
    private static void wall(CityPlan p) {
        int[] done = {6, 6, 6, 5, 4, 3, 2, 1};
        for (int i = 0; i < done.length; i++) {
            int x = 3 + i;
            for (int y = 1; y <= done[i]; y++) p.set(x, y, 10, i == 0 || i == 3 || i == 6 ? pillar() : y == 1 || y == 4 ? PURPUR : i != 4 && i != 5 && y > 1 && i != 7 && y < 4 ? GLASS : BRICK);
        }
        p.set(6, 6, 10, slab(false));
        p.set(8, 4, 10, brickStairs(Direction.WEST));
        p.set(10, 2, 10, slab(false));
        // props behind it, till the next course sits
        for (int x : new int[] {4, 7}) {
            p.set(x, 1, 11, stairs(Direction.NORTH));
            p.set(x, 3, 11, eave(Direction.NORTH));
        }
        stack(p, 2, 2, 3, 3, 3, PURPUR, slab(false));
        stack(p, 11, 8, 11, 10, 2, pillar(Direction.Axis.Z), slab(false));
        stack(p, 2, 6, 2, 8, 2, BRICK, brickSlab(false));
        frame(p, 11, 3, Direction.Axis.Z, of(ModEndStone.CHISELED_END_STONE_BRICKS));
        stilled(p, 9, 9, 0, 0);
        stilled(p, 4, 9, 0, 1);
        stilled(p, 10, 3, -90, 2);
    }

    /** An arch for one of the bridges, one foot of it up to the crown and the other just begun, and the stones of its curve in their frames. */
    private static void arch(CityPlan p) {
        p.up(3, 1, 4, 10, pillar());
        p.up(3, 1, 4, 11, BRICK);
        p.set(4, 4, 10, eave(Direction.WEST));
        p.set(3, 5, 10, PURPUR);
        p.set(4, 5, 10, PURPUR);
        p.set(5, 5, 10, eave(Direction.WEST));
        p.set(5, 6, 10, slab(false));
        p.set(4, 6, 10, slab(false));
        p.up(10, 1, 2, 10, pillar());
        p.set(10, 3, 10, slab(false));
        p.set(10, 1, 11, BRICK);
        // the trestle its crown is to rest on
        for (int x : new int[] {5, 7}) p.up(x, 1, 4, 11, x == 5 ? BRICK : pillar());
        p.set(6, 4, 11, slab(true));
        p.set(6, 1, 11, slab(true));
        frame(p, 2, 6, Direction.Axis.Z, eave(Direction.EAST));
        frame(p, 11, 6, Direction.Axis.Z, of(ModEndStone.CHISELED_END_STONE_BRICKS));
        frame(p, 11, 10, Direction.Axis.Z, stairs(Direction.EAST));
        stack(p, 2, 2, 3, 2, 3, PURPUR, slab(false));
        stack(p, 10, 2, 11, 2, 2, BRICK, brickSlab(false));
        p.set(9, 1, 11, of(ModEndStone.FIRST_URN));
        stilled(p, 7, 10, 90, 0);
        stilled(p, 3, 6, 90, 1);
        stilled(p, 10, 8, 180, 2);
    }

    /** The next length of tower, built here whole to see that it holds: its round wall, a door, and the first of the winding steps. */
    private static void tower(CityPlan p) {
        int[] high = {5, 5, 4, 4, 3};
        for (int x = 7; x <= 11; x++)
            for (int z = 9; z <= 11; z++) {
                boolean corner = x == 7 && z == 9 || x == 11 && z == 9, in = x > 7 && x < 11 && z > 9;
                if (corner || in) continue;
                int h = high[11 - x] - (p.worn && p.roll(x, 0, z, LOAD) < 0.5 ? 1 : 0);
                for (int y = 1; y <= h; y++) p.set(x, y, z, z == 9 && x == 9 && y < 3 ? AIR : z == 9 ? y == 4 ? PURPUR : BRICK : pillar());
            }
        p.set(9, 3, 9, PURPUR);
        p.set(9, 4, 9, eave(Direction.SOUTH));
        p.set(8, 1, 10, slab(false));
        p.set(8, 2, 11, slab(false));
        p.set(9, 3, 11, slab(false));
        // its templates on the wall opposite, and its stones in rows
        frame(p, 2, 9, Direction.Axis.Z, pillar(Direction.Axis.X));
        frame(p, 2, 5, Direction.Axis.Z, slab(false));
        stack(p, 2, 2, 5, 2, 2, pillar(Direction.Axis.X), slab(false));
        stack(p, 10, 2, 11, 3, 3, PURPUR, slab(false));
        stack(p, 4, 11, 5, 11, 2, PURPUR, slab(false));
        p.set(11, 1, 6, of(ModEndStone.FIRST_URN));
        stilled(p, 9, 8, 0, 0);
        stilled(p, 3, 8, 90, 1);
        stilled(p, 10, 5, 180, 2);
    }

    // ---- the gallery ----

    /** The vault, and by it the city's Relay. {@code beside}: steps from the one to the other. */
    private static void hoard(CityPlan p, int kind, Direction out, int beside) {
        BlockPos v = VAULTS[kind];
        p.set(v.getX(), v.getY(), v.getZ(), chest(out));
        p.set(v.getX() + beside, v.getY(), v.getZ(), of(io.github.rowena151.endoverhaul.registry.ModRelay.ENDER_RELAY)
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, out));
    }

    private static void sentry(CityPlan p, int x, int y, int z, int n) {
        p.set(x, y, z, AIR); // one of the wall's lamps may be there
        if (n < CityRoomsConfig.galleryShulkers()) p.folk.add(new Someone(Who.SENTRY, new BlockPos(x, y, z), 0));
    }

    /** A shelf of floor along a wall, its edge a slab, eaves under its lip. */
    private static void ledge(CityPlan p, int x0, int z0, int x1, int z1, int y) {
        p.fill(x0, y, z0, x1, y, z1, PURPUR);
    }

    /** Where one climbs to the gallery's vault, in its own coordinates: no hole may open in it. */
    static java.util.List<net.minecraft.world.level.levelgen.structure.BoundingBox> vaultWay(int kind) {
        return switch (kind) {
            case STEPS -> java.util.List.of(new net.minecraft.world.level.levelgen.structure.BoundingBox(2, 1, 3, 3, 2, 11), new net.minecraft.world.level.levelgen.structure.BoundingBox(4, 2, 10, 11, 4, 11));
            case NICHES -> java.util.List.of(new net.minecraft.world.level.levelgen.structure.BoundingBox(5, 1, 9, 9, 2, 11));
            default -> java.util.List.of();
        };
    }

    /** Ledges that climb round the walls, stair by stair, to the vault over the way in. */
    private static void steps(CityPlan p) {
        // up the west wall from the back
        p.set(2, 1, 3, stairs(Direction.SOUTH));
        p.set(3, 1, 3, stairs(Direction.SOUTH));
        ledge(p, 2, 4, 3, 8, 1);
        p.set(2, 2, 7, stairs(Direction.SOUTH));
        p.set(3, 2, 7, stairs(Direction.SOUTH));
        p.fill(2, 2, 8, 3, 2, 11, PURPUR);
        p.fill(2, 1, 9, 3, 1, 11, BRICK);
        // along the south wall
        for (int z : new int[] {10, 11}) {
            p.set(4, 3, z, stairs(Direction.EAST));
            p.set(4, 2, z, PURPUR);
            p.fill(5, 3, z, 7, 3, z, PURPUR);
            p.set(8, 4, z, stairs(Direction.EAST));
            p.set(8, 3, z, eave(Direction.EAST));
            p.fill(9, 4, z, 11, 4, z, PURPUR);
        }
        for (int x : new int[] {5, 9}) p.up(x, 1, x == 5 ? 2 : 3, 10, pillar());
        p.up(11, 1, 3, 10, pillar());
        p.set(9, 5, 11, slab(false));
        hoard(p, STEPS, Direction.NORTH, 1);
        // and what looks down on it all
        ledge(p, 11, 2, 11, 4, 3);
        p.up(11, 1, 2, 3, pillar());
        ledge(p, 2, 2, 3, 2, 5);
        p.set(2, 4, 2, eave(Direction.NORTH));
        p.set(3, 4, 2, eave(Direction.NORTH));
        sentry(p, 2, 3, 11, 0);
        sentry(p, 11, 4, 3, 1);
        sentry(p, 6, 4, 11, 2);
        sentry(p, 2, 6, 2, 3);
        sentry(p, 11, 1, 6, 4);
    }

    /** A dais for the vault between tall niches, a Shulker let into each at a height of its own. */
    private static void niches(CityPlan p) {
        p.fill(4, 1, 11, 10, 2, 11, PURPUR);
        p.fill(5, 1, 10, 9, 1, 10, PURPUR);
        for (int x = 5; x <= 9; x++) {
            p.set(x, 1, 9, x == 5 || x == 9 ? slab(false) : stairs(Direction.SOUTH));
            if (x > 5 && x < 9) p.set(x, 2, 10, stairs(Direction.SOUTH));
        }
        hoard(p, NICHES, Direction.NORTH, 1);
        int n = 0;
        // three on each side wall: a column, the niche, and its hood
        int[][] at = {{2, 11, 2}, {11, 11, 4}, {11, 8, 1}, {2, 8, 5}, {11, 3, 5}, {2, 3, 3}};
        for (int[] q : at) {
            Direction back = q[0] < 7 ? Direction.WEST : Direction.EAST;
            for (int y = 1; y < q[2]; y++) p.set(q[0], y, q[1], y == q[2] - 1 && y > 1 ? eave(back) : pillar());
            if (q[2] > 1) p.set(q[0], q[2] - 1, q[1], of(ModEndStone.CHISELED_END_STONE_BRICKS));
            if (q[2] < 5) p.set(q[0], q[2] + 2, q[1], eave(back));
            sentry(p, q[0], q[2], q[1], n++);
        }
        if (p.worn) return;
        p.set(4, 3, 11, rod(Direction.UP));
        p.set(10, 3, 11, rod(Direction.UP));
    }

    /** Pillars broken off at every height on purpose, each with its keeper, and the vault in the corner they all see. */
    private static void pillars(CityPlan p) {
        int[][] at = {{8, 9, 2}, {11, 11, 5}, {11, 8, 3}, {3, 8, 4}, {11, 2, 4}, {6, 11, 1}};
        int n = 0;
        for (int[] q : at) {
            p.up(q[0], 1, q[2], q[1], pillar());
            sentry(p, q[0], q[2] + 1, q[1], n++);
        }
        // walls between them, low enough to shoot over and high enough to hide behind
        p.fill(9, 1, 9, 10, 1, 9, BRICK);
        p.set(8, 1, 10, BRICK);
        p.set(8, 2, 10, brickSlab(false));
        p.set(9, 2, 9, brickSlab(false));
        p.fill(3, 1, 9, 3, 1, 9, slab(false));
        p.up(2, 1, 1, 8, BRICK);
        p.set(2, 2, 8, brickSlab(false));
        hoard(p, PILLARS, Direction.NORTH, -1);
        p.set(4, 1, 11, slab(true));
        p.set(4, 2, 11, of(ModEndStone.FIRST_URN));
        p.set(2, 1, 2, of(ModEndStone.FIRST_URN));
    }
}
