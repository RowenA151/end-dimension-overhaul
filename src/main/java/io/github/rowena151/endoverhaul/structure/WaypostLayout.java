package io.github.rowena151.endoverhaul.structure;

/**
 * A Waypost's plan (Ribbons landmark, change plan Dec 21): pure maths, no Minecraft types, so it unit tests. The
 * tower is 5×5 round its middle column (relative x, z from -2 to 2): a wall ring, and inside it a stair that winds
 * round the middle column through the eight cells of the 3×3 core, one block up per cell, from the lower strip's
 * walk ({@code y = 0}) to the lantern's floor ({@link #lantern}). Two doors: one at the bottom, one where the stair
 * passes the upper strip's walk ({@code upper}). Every height is relative to the lower walk.
 */
public final class WaypostLayout {
    /** The core's eight cells in walking order (clockwise seen from above, north is -z): edges at even indices. */
    public static final int[][] RING = {{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};

    /** Where the stair starts round the ring (an edge cell, so the bottom door sits mid-wall). */
    public final int start;
    /** Height of the upper strip's walk over the lower one. */
    public final int upper;
    /** The lantern's floor: where the stair ends and the anchor stands. */
    public final int lantern;
    /** Index of the stair step beside the upper door (an edge cell); its top is the door's sill. */
    public final int upperStep;

    /**
     * @param start  0..3: which wall the bottom door is in (north, east, south, west)
     * @param upper  height of the upper strip's walk over the lower one (at least 4)
     * @param lift   blocks the lantern's floor stands over the upper walk (at least 4: the upper door stands under it)
     */
    public WaypostLayout(int start, int upper, int lift) {
        this.start = Math.floorMod(start, 4) * 2;
        this.upper = Math.max(4, upper);
        this.lantern = this.upper + Math.max(4, lift);
        // the step whose top is nearest the upper walk, on an edge cell (index parity of start + k even)
        int k = this.upper - 1;
        if ((k & 1) != 0) k++;
        this.upperStep = Math.min(k, lantern - 4);
    }

    /** Number of stair steps: one per block from the lower walk up to the lantern's floor. */
    public int steps() {
        return lantern;
    }

    /** The core cell (x, z) of step {@code k}. */
    public int[] cell(int k) {
        return RING[Math.floorMod(start + k, 8)];
    }

    /** The y of step {@code k}'s stair block (its top is {@code k + 1}). */
    public int stepY(int k) {
        return k;
    }

    /** The way (dx, dz) from step {@code k}'s cell to the next one's: the stair faces it. */
    public int[] heading(int k) {
        int[] a = cell(k), b = cell(k + 1);
        return new int[] {b[0] - a[0], b[1] - a[1]};
    }

    /** The outward way (dx, dz) from an edge cell: through the wall beside it. */
    public static int[] outward(int[] cell) {
        return new int[] {cell[0], cell[1]};
    }

    /** The bottom door's way out (dx, dz); the door is the wall cell at twice that, rows 0..2. */
    public int[] lowerDoor() {
        return outward(cell(0));
    }

    /** The upper door's way out (dx, dz); its sill is {@link #upperSill}. */
    public int[] upperDoor() {
        return outward(cell(upperStep));
    }

    /** The y the upper door's floor is at (one under the walker's feet: the step's own block). */
    public int upperSill() {
        return stepY(upperStep);
    }

    /**
     * Whether the core cell (x, z) at height y holds the lantern's floor: everywhere at {@code lantern - 1} but over the
     * last four steps (whose walkers need the headroom, also while they rise onto the next step).
     */
    public boolean lanternFloor(int x, int z, int y) {
        if (y != lantern - 1 || x == 0 && z == 0) return false;
        for (int k = steps() - 4; k < steps(); k++) {
            int[] c = cell(k);
            if (c[0] == x && c[1] == z) return false;
        }
        return true;
    }

    /**
     * The wall lamps, {x, y, z}: one at head height beside every {@code every}th step, in the wall that step runs along,
     * clear of both doorways. With 6 they turn with the stair, a wall further each time.
     */
    public java.util.List<int[]> lamps(int every) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        if (every < 2) return out;
        int[] lo = lowerDoor(), up = upperDoor();
        for (int k = 2; k < steps(); k += every / 2 * 2) {
            int[] c = cell(k);
            int y = stepY(k) + 2;
            if (y >= lantern - 1) break;
            if (c[0] == lo[0] && c[1] == lo[1] && y <= 3) continue;
            if (c[0] == up[0] && c[1] == up[1] && y >= upperSill() - 1 && y <= upperSill() + 4) continue;
            out.add(new int[] {c[0] * 2, y, c[1] * 2});
        }
        return out;
    }

    /**
     * Whether step {@code k} leaves a walker room: two blocks of air on it, and a third while there is a step after it, because
     * they rise onto that one before they are out from under what hangs over this one.
     */
    public boolean headroom(int k) {
        int[] c = cell(k);
        int feet = stepY(k) + 1, high = k + 1 < steps() ? 3 : 2;
        for (int j = k + 1; j < steps(); j++) {
            int[] d = cell(j);
            if (d[0] == c[0] && d[1] == c[1] && stepY(j) >= feet && stepY(j) < feet + high) return false;
        }
        for (int up = 0; up < high; up++) if (lanternFloor(c[0], c[1], feet + up)) return false;
        return true;
    }
}
