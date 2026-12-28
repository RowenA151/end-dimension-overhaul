package io.github.rowena151.endoverhaul.city;

import static io.github.rowena151.endoverhaul.city.CityPlan.*;

import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Custodian's hall: the top of a city's wide tower. The First built it for what they meant to keep: a hall two floors
 * high, thrown out over the side of the tower on a keel like a ship's, with the vault on a dais at its far end under the
 * tall windows. The way up comes out in a porch at the other end, behind a wall with one arch in it, so whoever comes in
 * sees the whole hall and the one who stands before the vault, and it does not see them until they walk in. There is room
 * for it to walk upright everywhere, and stone to put between it and oneself.
 *
 * <p>Built in one of three ways: with two rows of pillars, with a gallery along both sides and behind the vault, or with a
 * ring of pillars round a floor laid in circles, a window of glass over it. In a Decaying City the roof has come down over
 * one side, with whatever stood under it.
 *
 * <p>Its own coordinates: x across, z from the porch to the vault, y 0 its floor. The tower's middle column is {@link #COLUMN}.
 */
final class CityHall {
    private CityHall() {}

    static final int KINDS = 3, NAVE = 0, GALLERIES = 1, ROUND = 2;
    /** The tower's middle, which its way up goes through. */
    static final BlockPos COLUMN = new BlockPos(10, 0, 8);
    static final int WIDE = 21, LONG = 30, KEEL = 6, ROOF = 10, LANTERN = 13;
    /** The top vault, on its dais. */
    static final BlockPos VAULT = new BlockPos(10, 2, 25);
    /** The city's other vault up here, in the porch: the shulkers in the tower below keep it. */
    static final BlockPos STORE = new BlockPos(15, 1, 11);
    /** The ladder to the roof. */
    static final BlockPos LADDER = new BlockPos(5, 1, 3);

    /** The top rung of the ladder up out of the tower, which may stand turned under it: in one of the shaft's four corners, {@code quarter} turns on from the first. */
    static BlockPos fromBelow(int quarter) {
        return COLUMN.offset(new BlockPos(-3, 0, -3).rotate(Rotation.values()[quarter & 3]));
    }

    /** The way that ladder faces. */
    static Direction facing(int quarter) {
        return Rotation.values()[quarter & 3].rotate(Direction.EAST);
    }

    /** Rolls of the seed for it. */
    private static final int SIDE = 150, URNS = 151, WEAR = 152, HEAP = 153;

    /** Whether a column lies within its outer walls (them too): the porch, and the broader hall. */
    static boolean within(int x, int z) {
        return z >= 2 && z <= 12 && x >= 4 && x <= 16 || z >= 13 && z <= 27 && x >= 2 && x <= 18;
    }

    /** How many blocks past the walls a column lies: 0 within them, 3 for farther than 2. */
    private static int out(int x, int z) {
        for (int r = 0; r < 3; r++)
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if (within(x + dx, z + dz)) return r;
        return 3;
    }

    private static boolean wall(int x, int z) {
        if (!within(x, z)) return false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (!within(x + dx, z + dz)) return true;
        return false;
    }

    /** The way the walls lie from a column just past them. */
    private static Direction toWalls(int x, int z, int ring) {
        for (Direction d : Direction.Plane.HORIZONTAL) if (out(x + d.getStepX(), z + d.getStepZ()) < ring) return d;
        return x < 10 ? Direction.EAST : Direction.WEST; // a corner
    }

    static void draw(CityPlan p, int kind, int quarter) {
        shell(p);
        keel(p);
        porch(p, quarter);
        dais(p);
        switch (kind) {
            case NAVE -> nave(p);
            case GALLERIES -> galleries(p);
            default -> round(p);
        }
        urns(p);
        if (p.worn) fallen(p, kind);
        way(p, quarter);
    }

    // ---- what all three have ----

    private static void shell(CityPlan p) {
        for (int x = 0; x < WIDE; x++)
            for (int z = 0; z < LONG; z++) {
                int out = out(x, z);
                if (out == 0) {
                    boolean wall = wall(x, z);
                    p.set(x, 0, z, PURPUR);
                    for (int y = 1; y < ROOF; y++) p.set(x, y, z, wall ? BRICK : AIR);
                    p.set(x, ROOF, z, PURPUR);
                } else if (out == 1) {
                    p.set(x, 0, z, eave(toWalls(x, z, 1)));
                    p.set(x, ROOF, z, PURPUR);
                } else if (out == 2) p.set(x, ROOF, z, eave(toWalls(x, z, 2)));
            }
        // corners and pilasters, each with its buttress outside, and tall windows between them
        for (int x : new int[] {2, 18})
            for (int z = 14; z <= 26; z++) {
                boolean pilaster = z % 3 == 2; // 14, 17, 20, 23, 26
                Direction in = x < 10 ? Direction.EAST : Direction.WEST;
                if (pilaster) {
                    p.up(x, 1, ROOF - 1, z, pillar());
                    int by = x - in.getStepX();
                    p.set(by, 1, z, PURPUR);
                    p.set(by, 2, z, stairs(in));
                    p.set(by, ROOF - 1, z, eave(in));
                } else p.up(x, 3, 7, z, GLASS);
            }
        for (int[] c : new int[][] {{2, 13}, {18, 13}, {2, 27}, {18, 27}, {4, 2}, {16, 2}, {4, 13}, {16, 13}}) p.up(c[0], 1, ROOF - 1, c[1], pillar());
        // the end wall's windows, behind the vault: the middle one the tallest
        for (int x = 4; x <= 16; x += 2) {
            int far = Math.abs(x - 10);
            p.up(x, far > 4 ? 3 : 2, far == 0 ? 9 : 8 - far / 2, 27, GLASS);
        }
        for (int x : new int[] {7, 13}) p.up(x, 1, ROOF - 1, 27, pillar());
        // the porch's
        for (int z = 5; z <= 11; z += 3) for (int x : new int[] {4, 16}) p.up(x, 2, 6, z, GLASS);
        for (int x : new int[] {8, 10, 12}) p.up(x, 2, x == 10 ? 8 : 6, 2, GLASS);
        // over the middle of the hall the roof is raised on a band of windows
        p.fill(7, ROOF, 17, 13, ROOF, 25, AIR);
        for (int x = 5; x <= 15; x++)
            for (int z = 15; z <= 27; z++) {
                boolean edge = x == 6 || x == 14 || z == 16 || z == 26, eaves = x == 5 || x == 15 || z == 15 || z == 27;
                if (eaves) p.set(x, LANTERN, z, eave(z == 15 ? Direction.SOUTH : z == 27 ? Direction.NORTH : x == 5 ? Direction.EAST : Direction.WEST));
                else {
                    for (int y = ROOF + 1; y < LANTERN; y++) p.set(x, y, z, !edge ? AIR : (x - 6) % 4 == 0 && (z == 16 || z == 26) || (z - 16) % 5 == 0 && (x == 6 || x == 14) ? pillar() : GLASS);
                    p.set(x, LANTERN, z, PURPUR);
                }
            }
        // its corners stand up over the roof
        for (int[] c : new int[][] {{2, 13}, {18, 13}, {2, 27}, {18, 27}}) {
            p.set(c[0], ROOF + 1, c[1], pillar());
            if (!p.worn) p.set(c[0], ROOF + 2, c[1], rod(Direction.UP));
        }
        // a runner of End Stone from the porch to the dais, cracked where it was walked and fought on
        for (int z = 11; z <= 21; z++)
            for (int x = 9; x <= 11; x++) p.set(x, 0, z, p.roll(x, 0, z, WEAR) < 0.16 ? of(ModEndStone.CRACKED_END_STONE_BRICKS) : BRICK);
    }

    /** What carries it, over nothing: a keel out from the tower, deep where it leaves the wall, and ribs across it. */
    private static void keel(CityPlan p) {
        int[] reach = {27, 25, 22, 19, 17, 15};
        for (int d = 1; d <= KEEL; d++) {
            int to = reach[d - 1], half = d <= 2 ? 1 : 0;
            for (int z = 14; z <= to; z++)
                for (int x = 10 - half; x <= 10 + half; x++) p.set(x, -d, z, z == to ? eave(Direction.NORTH) : x == 10 ? pillar(Direction.Axis.Z) : PURPUR);
        }
        for (int z = 15; z <= 25; z += 5)
            for (int side = -1; side <= 1; side += 2) {
                Direction in = side < 0 ? Direction.EAST : Direction.WEST;
                for (int i = 2; i <= 8; i++) p.set(10 + side * i, -1, z, i == 8 ? eave(in) : pillar(Direction.Axis.X));
                if (z < 25) for (int i = 2; i <= 4; i++) p.set(10 + side * i, -2, z, i == 4 ? eave(in) : PURPUR);
            }
    }

    /** Where the way up comes out, and the wall with the arch between it and the hall. */
    private static void porch(CityPlan p, int quarter) {
        for (int x = 5; x <= 15; x++) for (int y = 1; y < ROOF; y++) p.set(x, y, 13, BRICK);
        p.fill(8, 1, 13, 12, 6, 13, AIR);
        p.up(7, 1, ROOF - 1, 13, pillar());
        p.up(13, 1, ROOF - 1, 13, pillar());
        p.set(8, 6, 13, eave(Direction.WEST));
        p.set(12, 6, 13, eave(Direction.EAST));
        for (int x = 7; x <= 13; x++) p.set(x, 7, 13, x == 10 ? of(ModEndStone.CHISELED_END_STONE_BRICKS) : PURPUR);
        p.fill(9, 8, 13, 11, 8, 13, GLASS);
        // a kerb round the way down, open towards the arch
        for (int x = 9; x <= 11; x++) for (int z = 7; z <= 9; z++) if (x != 10 || z != 8) p.set(x, 0, z, pillar());
        p.set(fromBelow(quarter).getX(), 0, fromBelow(quarter).getZ(), of(io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_LADDER).setValue(net.minecraft.world.level.block.LadderBlock.FACING, facing(quarter)));
        p.set(STORE.getX(), STORE.getY(), STORE.getZ(), chest(Direction.WEST));
        if (!p.worn) {
            p.set(5, 4, 7, rod(Direction.EAST));
            p.set(15, 4, 9, rod(Direction.WEST));
        }
    }

    private static void dais(CityPlan p) {
        p.fill(7, 1, 23, 13, 1, 26, PURPUR);
        for (int x = 7; x <= 13; x++) p.set(x, 1, 22, stairs(Direction.SOUTH));
        for (int z = 23; z <= 26; z++) {
            p.set(6, 1, z, stairs(Direction.EAST));
            p.set(14, 1, z, stairs(Direction.WEST));
        }
        p.set(6, 1, 22, stairs(Direction.EAST));
        p.set(14, 1, 22, stairs(Direction.WEST));
        p.set(10, 1, 23, of(ModEndStone.CHISELED_END_STONE_BRICKS)); // where it stands
        p.set(10, 1, 25, of(ModEndStone.CHISELED_END_STONE_BRICKS));
        p.set(VAULT.getX(), VAULT.getY(), VAULT.getZ(), chest(Direction.NORTH));
        p.topVault = VAULT;
        for (int x : new int[] {8, 12}) {
            p.set(x, 2, 26, pillar());
            p.set(x, 3, 26, p.worn && x == 12 ? AIR : pillar());
            if (!p.worn) p.set(x, 4, 26, rod(Direction.UP));
        }
    }

    /** What was brought in before the vault, and those who came for it and stayed. */
    private static void urns(CityPlan p) {
        int[][] spots = {{3, 16}, {17, 18}, {3, 21}, {17, 24}, {3, 25}, {15, 4}};
        for (int i = 0; i < spots.length; i++) {
            int x = spots[i][0], z = spots[i][1];
            if (p.roll(URNS + 10 + i) < 0.5 && AIR.equals(p.at(x, 1, z)) && p.solid(x, 0, z)) p.set(x, 1, z, of(ModEndStone.FIRST_URN));
        }
    }

    // ---- the three ----

    private static void column(CityPlan p, int x, int z) {
        p.set(x, 1, z, of(ModEndStone.CHISELED_END_STONE_BRICKS));
        p.up(x, 2, 7, z, pillar());
        p.set(x, 8, z, PURPUR);
        for (Direction d : Direction.Plane.HORIZONTAL) p.set(x + d.getStepX(), 8, z + d.getStepZ(), eave(d.getOpposite()));
    }

    /** Two rows of pillars and the beams over them. */
    private static void nave(CityPlan p) {
        int n = 0;
        for (int z = 15; z <= 21; z += 3) {
            for (int x = 3; x <= 17; x++) p.set(x, 9, z, pillar(Direction.Axis.X));
            for (int x : new int[] {6, 14}) column(p, x, z);
            // a light on one of each two only, over a head's height, turned to the middle
            if (!p.worn) p.set(n++ % 2 == 0 ? 7 : 13, 5, z, rod(n % 2 == 1 ? Direction.EAST : Direction.WEST));
        }
        if (!p.worn) for (int z : new int[] {17, 20}) lamp(p, 10, z, LANTERN - 1, 7);
    }

    /** A gallery at half height along both sides and behind the vault, with one stair up to it. */
    private static void galleries(CityPlan p) {
        for (int z = 14; z <= 26; z++)
            for (int i = 0; i < 3; i++) {
                p.set(3 + i, 5, z, PURPUR);
                p.set(17 - i, 5, z, PURPUR);
            }
        p.fill(6, 5, 26, 14, 5, 26, PURPUR);
        for (int z = 14; z <= 25; z++) {
            p.set(6, 5, z, eave(Direction.WEST));
            p.set(14, 5, z, eave(Direction.EAST));
        }
        for (int x = 7; x <= 13; x++) p.set(x, 5, 25, eave(Direction.SOUTH));
        for (int z = 15; z <= 21; z += 3)
            for (int x : new int[] {5, 15}) {
                p.set(x, 1, z, of(ModEndStone.CHISELED_END_STONE_BRICKS));
                p.up(x, 2, 4, z, pillar());
            }
        // a low wall along its edge, with gaps to look down through
        for (int z = 14; z <= 24; z++)
            for (int x : new int[] {5, 15}) if (z % 3 != 1) p.set(x, 6, z, z % 3 == 0 ? PURPUR : slab(false));
        // the stair, along the west wall
        for (int i = 0; i < 5; i++) {
            int z = 15 + i;
            p.set(3, 1 + i, z, stairs(Direction.SOUTH));
            for (int y = 1; y < 1 + i; y++) p.set(3, y, z, PURPUR);
            for (int y = 2 + i; y <= 8; y++) p.set(3, y, z, AIR);
        }
        p.set(3, 5, 14, AIR);
        for (int z : new int[] {15, 18}) p.set(4, 6, z, slab(false)); // so one doesn't step back into the stairwell
        if (!p.worn) {
            lamp(p, 10, 18, LANTERN - 1, 6);
            p.set(4, 4, 23, rod(Direction.DOWN));
            p.set(16, 4, 17, rod(Direction.DOWN));
        }
    }

    /** A ring of pillars, a floor laid in circles, and glass in the roof over its middle. */
    private static void round(CityPlan p) {
        int cx = 10, cz = 18;
        for (int x = 4; x <= 16; x++)
            for (int z = 14; z <= 21; z++) {
                double d = Math.hypot(x - cx, z - cz);
                if (d < 1.2) p.set(x, 0, z, of(ModEndStone.CHISELED_END_STONE_BRICKS));
                else if (d >= 2.3 && d < 3.3) p.set(x, 0, z, pillar());
                else if (d < 4.4) p.set(x, 0, z, p.roll(x, 0, z, WEAR) < 0.16 ? of(ModEndStone.CRACKED_END_STONE_BRICKS) : BRICK);
            }
        int[][] ring = {{7, 15}, {13, 15}, {15, 18}, {13, 21}, {7, 21}, {5, 18}};
        for (int i = 0; i < ring.length; i++) {
            int[] a = ring[i], b = ring[(i + 1) % ring.length];
            for (int k = 0; k <= 8; k++) // the beam from each to the next
                p.set((int) Math.round(a[0] + (b[0] - a[0]) * k / 8.0), 9, (int) Math.round(a[1] + (b[1] - a[1]) * k / 8.0), PURPUR);
        }
        int n = 0;
        for (int[] c : ring) {
            column(p, c[0], c[1]);
            if (!p.worn && n++ % 2 == 0) {
                Direction in = Math.abs(c[0] - cx) > Math.abs(c[1] - cz) ? c[0] < cx ? Direction.EAST : Direction.WEST : c[1] < cz ? Direction.SOUTH : Direction.NORTH;
                p.set(c[0] + in.getStepX(), 5, c[1] + in.getStepZ(), rod(in));
            }
        }
        for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 1; z <= cz + 2; z++) if (Math.abs(x - cx) < 2 || z == cz || z == cz + 1) p.set(x, LANTERN, z, GLASS);
    }

    /** A lamp on a chain: the ceiling's stone, chain, a block of the city's stone with a light on every side of it. */
    private static void lamp(CityPlan p, int x, int z, int from, int y) {
        for (int i = from; i > y; i--) p.set(x, i, z, chain(Direction.Axis.Y));
        p.set(x, y, z, pillar());
        p.set(x, y - 1, z, rod(Direction.DOWN));
        for (Direction d : Direction.Plane.HORIZONTAL) p.set(x + d.getStepX(), y, z + d.getStepZ(), rod(d));
    }

    // ---- what time did ----

    /** The roof has come down over one side, and what carried it there lies on the floor. */
    private static void fallen(CityPlan p, int kind) {
        boolean east = p.roll(SIDE) < 0.5;
        int cx = east ? 17 : 3, cz = 18, in = east ? -1 : 1;
        BlockState stone = of(ModCities.CRUMBLED_PURPUR), half = of(ModCities.CRUMBLED_PURPUR_SLAB);
        for (int x = 0; x < WIDE; x++)
            for (int z = 13; z < LONG; z++)
                for (int y = 4; y <= LANTERN; y++) {
                    if (p.at(x, y, z) == null || kind == GALLERIES && !east && y <= 6 && x <= 5) continue; // the stair's side keeps its gallery
                    double d = Math.hypot((x - cx) * 0.85, Math.hypot(z - cz, Math.max(0, ROOF - y) * 0.75));
                    if (d < 3.6 + 1.6 * p.roll(x / 2, y, z / 2, HEAP)) p.set(x, y, z, AIR);
                }
        if (kind == NAVE || kind == ROUND) {
            // one pillar broke: a stump, and its drums where they rolled to
            int x = kind == NAVE ? east ? 14 : 6 : east ? 15 : 5;
            p.up(x, 3, 9, 18, AIR);
            for (Direction d : Direction.Plane.HORIZONTAL) p.set(x + d.getStepX(), 8, 18 + d.getStepZ(), AIR);
            for (int i = 2; i <= 5; i++) if (i != 4) p.set(x + in * i, 1, i == 5 ? 19 : 18, pillar(Direction.Axis.X));
        } else if (east) p.set(15, 1, 18, AIR);
        // the heap under the hole, against the wall
        for (int x = 3; x <= 17; x++)
            for (int z = 14; z <= 21; z++) {
                double d = Math.hypot(x - cx, (z - cz) * 0.8), h = 3.4 - d + 1.2 * p.roll(x, 0, z, HEAP);
                for (int y = 1; y <= 3 && y <= h + 0.5; y++) {
                    if (!AIR.equals(p.at(x, y, z)) || !p.solid(x, y - 1, z)) break;
                    p.set(x, y, z, h - y < 0.1 ? half : stone);
                    if (h - y < 0.1) break;
                }
            }
        // the great lamp, where it landed
        p.set(10, 1, 17, pillar(Direction.Axis.X));
        p.set(9, 1, 17, chain(Direction.Axis.X));
    }

    // ---- the way ----

    /** What must hold for one to come up, walk in and climb out on the roof. */
    private static void way(CityPlan p, int quarter) {
        BlockPos rung = fromBelow(quarter);
        p.way.add(rung);
        for (int x = 5; x <= 15; x++) for (int z = 3; z <= 12; z++) if (x != rung.getX() || z != rung.getZ()) p.way.add(new BlockPos(x, 0, z));
        for (int x = 8; x <= 12; x++) for (int z = 13; z <= 22; z++) p.way.add(new BlockPos(x, 0, z));
        for (int x = 7; x <= 13; x++) for (int z = 22; z <= 26; z++) p.way.add(new BlockPos(x, 1, z));
        for (int y = 1; y <= ROOF; y++) p.way.add(new BlockPos(LADDER.getX(), y, 2));
        for (int x = 4; x <= 12; x++) for (int z = 2; z <= 15; z++) if (x > 6 || z < 6) p.way.add(new BlockPos(x, ROOF, z));
        for (int z = 6; z <= 8; z++) for (int x = 4; x <= 6; x++) p.way.add(new BlockPos(x, ROOF, z));
    }
}
