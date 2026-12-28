package io.github.rowena151.endoverhaul.city;

import static io.github.rowena151.endoverhaul.city.CityPlan.*;

import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.config.YokedConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The yard before an End City's door, where the Yoked are kept (docs/10): a floor as wide as two of them, open on every side
 * under a roof on pillars, a loading place at the height of their backs along one side with the stone they haul, a beam overhead to
 * lift it with, and a ramp to the ground as wide as they are with a load.
 *
 * <p>Its own coordinates: the city's first room lies before z 0 with its door at x 7 and 8, the floor at 0; roofed from z 2 to 14, the ramp from 15 on.
 */
final class CityYard {
    private CityYard() {}

    static final int WIDE = 16, LONG = 21, HIGH = 9, UNDER = 6;
    /** The most blocks its ramp goes up or down. */
    static final int RAMP = 3;
    /** The ways it is built: for stone, for what the ships bring, and one half emptied. */
    static final int STONE = 0, STORES = 1, LAST = 2, KINDS = 3;
    /** The dock along the east side. */
    private static final int DOCK = 11, EAVES = 6;
    /** The steps up to the dock and its near half: no hole may open in it. */
    static final net.minecraft.world.level.levelgen.structure.BoundingBox CLIMB = new net.minecraft.world.level.levelgen.structure.BoundingBox(DOCK, 1, 3, DOCK + 1, 2, 8);
    private static final int LOAD = 180, WEAR = 181, WHO = 182, SIDE = 183;

    /** How a yard sits on its ground, in the one number its piece keeps. {@code end}: how high its ramp ends, over (or under) the floor; {@code under}: how deep the footing goes. */
    static int fit(int end, int under) {
        return end + RAMP | under << 3;
    }

    static int end(int fit) {
        return (fit & 7) - RAMP;
    }

    static int under(int fit) {
        return fit >> 3;
    }

    static void draw(CityPlan p, int kind, int fit) {
        ground(p, end(fit), under(fit));
        roof(p);
        dock(p);
        switch (kind) {
            case STONE -> stone(p);
            case STORES -> stores(p);
            default -> last(p);
        }
        // where one stands in its irons: beside the dock, along it, clear of the way in
        if (!p.worn || p.roll(WHO) < YokedConfig.decayedCityChance()) p.folk.add(new Someone(Who.YOKED, new BlockPos(8, 1, 9), 0));
        if (p.worn) fallen(p);
        for (int x = 5; x <= 10; x++) for (int z = 0; z <= 14; z++) p.way.add(new BlockPos(x, 0, z));
        p.way(CLIMB);
    }

    private static void ground(CityPlan p, int end, int under) {
        // the way from the door, then the floor on its footing
        p.fill(5, 0, 0, 10, 0, 1, PURPUR);
        p.fill(5, 1, 0, 10, 3, 1, AIR);
        p.fill(1, 0, 2, 14, 0, 14, PURPUR);
        p.fill(1, 1, 2, 14, EAVES - 1, 14, AIR);
        for (int y = 1; y <= under; y++) {
            p.walls(1, -y, 2, 14, -y, 14, y == 1 ? PURPUR : BRICK);
            p.fill(5, -y, 0, 10, -y, 1, BRICK);
        }
        // a kerb of pillars laid round the edge, and tracks worn from the ramp to the dock
        for (int z = 3; z <= 13; z++) for (int x : new int[] {1, 14}) p.set(x, 0, z, pillar(Direction.Axis.Z));
        for (int z = 1; z <= 14; z++) for (int x : new int[] {6, 9}) p.set(x, 0, z, p.roll(x, 0, z, WEAR) < 0.3 ? of(ModEndStone.CRACKED_END_STONE_BRICKS) : BRICK);
        // the ramp, half a block at each step up or down to the ground, between two cheeks
        for (int i = 0; i < 2 * Math.abs(end); i++)
            for (int x = 5; x <= 10; x++) {
                int z = 15 + i, y = end < 0 ? -(i + 1) / 2 : 1 + i / 2;
                boolean cheek = x == 5 || x == 10;
                p.set(x, y, z, cheek || end > 0 && i % 2 == 1 ? PURPUR : slab(i % 2 == 1));
                for (int f = y - 1; f >= -under; f--) p.set(x, f, z, BRICK);
                for (int o = y + 1; o <= y + 3; o++) if (!cheek) p.set(x, o, z, AIR);
            }
    }

    private static boolean post(int x, int z) {
        return (x == 1 || x == 14) && (z == 2 || z == 6 || z == 10 || z == 14) || (z == 2 || z == 14) && (x == 4 || x == 11);
    }

    private static void roof(CityPlan p) {
        for (int x = 1; x <= 14; x++)
            for (int z = 2; z <= 14; z++) {
                boolean edge = x == 1 || x == 14 || z == 2 || z == 14;
                if (post(x, z)) p.up(x, 1, EAVES - 1, z, pillar());
                if (edge) p.set(x, EAVES, z, PURPUR);
                else p.set(x, EAVES, z, x == 5 || x == 10 ? pillar(Direction.Axis.Z) : AIR);
                p.set(x, EAVES + 1, z, PURPUR);
            }
        p.eaves(0, EAVES + 1, 1, 15, 15);
        // arches between the posts
        for (int z = 2; z <= 14; z += 12)
            for (int[] q : new int[][] {{2, 1}, {3, 0}, {5, 1}, {10, 0}, {12, 1}, {13, 0}}) p.set(q[0], EAVES - 1, z, eave(q[1] == 1 ? Direction.WEST : Direction.EAST));
        for (int x = 1; x <= 14; x += 13)
            for (int z = 2; z < 14; z += 4) {
                p.set(x, EAVES - 1, z + 1, eave(Direction.NORTH));
                p.set(x, EAVES - 1, z + 3, eave(Direction.SOUTH));
            }
        // open to the sky over the middle, so that a load can come down from the bridges
        p.fill(6, EAVES + 1, 6, 9, EAVES + 1, 11, AIR);
        for (int x = 5; x <= 10; x++) for (int z = 5; z <= 12; z++) if (x == 5 || x == 10 || z == 5 || z == 12) p.set(x, EAVES + 2, z, slab(false));
        // the hoist: a bar across the opening with its chain
        p.set(5, EAVES + 2, 8, pillar());
        p.set(10, EAVES + 2, 8, pillar());
        for (int x = 5; x <= 10; x++) p.set(x, EAVES + 3, 8, pillar(Direction.Axis.X));
        for (int y = p.worn ? EAVES + 1 : 4; y <= EAVES + 2; y++) p.set(9, y, 8, chain(Direction.Axis.Y));
        if (p.worn) return;
        for (int z : new int[] {4, 12}) {
            p.set(3, EAVES, z, chain(Direction.Axis.Y));
            p.set(3, EAVES - 1, z, rod(Direction.DOWN));
            p.set(12, EAVES, z, chain(Direction.Axis.Y));
            p.set(12, EAVES - 1, z, rod(Direction.DOWN));
        }
    }

    /** The loading place, two blocks up along the east side with steps at its end nearest the door. */
    private static void dock(CityPlan p) {
        p.fill(DOCK, 1, 5, 13, 1, 13, BRICK);
        p.fill(DOCK, 2, 5, 13, 2, 13, PURPUR);
        for (int z = 5; z <= 13; z++) p.set(DOCK, 1, z, z % 4 == 1 ? pillar() : BRICK);
        for (int x = DOCK; x <= 13; x++) {
            p.set(x, 1, 3, stairs(Direction.SOUTH));
            p.set(x, 1, 4, PURPUR);
            p.set(x, 2, 4, stairs(Direction.SOUTH));
        }
    }

    private static void pile(CityPlan p, int x0, int z0, int x1, int z1, int floor, int high, BlockState s) {
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                int h = high - (p.roll(x, floor, z, LOAD) < 0.3 ? 1 : 0) - (p.worn && p.roll(x, 0, z, LOAD) < 0.4 ? 1 : 0);
                for (int y = floor; y < floor + h; y++) p.set(x, y, z, s);
            }
    }

    private static void stone(CityPlan p) {
        pile(p, 12, 6, 13, 7, 3, 2, PURPUR);
        pile(p, 12, 9, 13, 11, 3, 2, pillar(Direction.Axis.Z));
        p.set(13, 3, 13, BRICK);
        pile(p, 2, 4, 3, 6, 1, 3, PURPUR);
        pile(p, 2, 9, 3, 11, 1, 2, pillar(Direction.Axis.Z));
        p.set(2, 1, 13, of(ModEndStone.CHISELED_END_STONE_BRICKS));
    }

    private static void stores(CityPlan p) {
        BlockState bale = of(ModWorldgen.TENDRIL_MAT);
        pile(p, 12, 6, 13, 8, 3, 2, bale);
        p.set(13, 3, 10, of(ModEndStone.FIRST_URN));
        p.set(13, 3, 11, of(ModEndStone.FIRST_URN));
        p.set(12, 3, 11, of(ModEndStone.FIRST_URN));
        pile(p, 2, 4, 3, 7, 1, 2, bale);
        for (int z = 9; z <= 12; z++) {
            p.set(2, 1, z, pillar(Direction.Axis.Z));
            if (z < 12) p.set(2, 2, z, pillar(Direction.Axis.Z));
            p.set(3, 1, z, chain(Direction.Axis.Z));
        }
        p.set(3, 1, 8, BRICK);
        p.set(3, 1, 13, BRICK);
    }

    /** The last loads: hardly any stone left, and a trough somebody still fills. */
    private static void last(CityPlan p) {
        pile(p, 13, 9, 13, 12, 3, 1, PURPUR);
        p.set(12, 3, 12, slab(false));
        for (int z = 4; z <= 8; z++) {
            p.set(3, 1, z, z == 4 || z == 8 ? pillar() : slab(false));
            p.set(2, 1, z, z == 4 || z == 8 ? BRICK : of(ModBloom.BREATH_MOSS));
        }
        p.set(2, 1, 12, of(ModEndStone.FIRST_URN));
        pile(p, 2, 10, 2, 11, 1, 1, BRICK);
    }

    /** Half the roof lies on the floor, off the side the posts gave way. */
    private static void fallen(CityPlan p) {
        boolean far = p.roll(SIDE) < 0.5;
        for (int x = 0; x <= 7; x++)
            for (int z = 1; z <= 15; z++) {
                int from = far ? 15 - z : z - 1;
                if (x + from * 0.6 + p.roll(x, 7, z, WEAR) * 2 > 8) continue;
                for (int y = EAVES - 1; y <= HIGH; y++) if (p.at(x, y, z) != null) p.set(x, y, z, AIR);
                if (x == 0 || x > 5 || z < 3 || z > 13 || p.solid(x, 1, z)) continue;
                double r = p.roll(x, 1, z, LOAD);
                if (r < 0.7) p.set(x, 1, z, r < 0.3 ? PURPUR : r < 0.5 ? slab(false) : stairs(r < 0.6 ? Direction.EAST : Direction.SOUTH));
                if (r < 0.15) p.set(x, 2, z, slab(false));
            }
        for (int z : far ? new int[] {10, 14} : new int[] {2, 6}) for (int y = 2 + (int) (p.roll(1, 0, z, WEAR) * 3); y < EAVES; y++) p.set(1, y, z, AIR);
    }
}
