package io.github.rowena151.endoverhaul.stray;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The plan of one Strayed Hall (docs/21), as pure maths: three torn platforms and an arena hang apart in the void, and
 * only doorways join them. Every platform holds three doors. One draws the air in and leads on; the other two are still
 * and lead back to the first platform. The arena has a pair of doors that lead to each other, and the way out.
 *
 * <p>All places are blocks from the hall's middle, which is the middle of the first platform's floor. No Minecraft types.
 */
public final class StrayLayout {
    private StrayLayout() {}

    /** The platforms, in the order they are walked; the last is the arena. */
    public static final int ROOMS = 4, ARENA = 3;

    /** Where a doorway leads. */
    public enum To {
        /** The next platform. */
        ON,
        /** Back to the first platform. */
        BACK,
        /** Across the arena, to the door opposite. */
        ACROSS,
        /** Out of the hall, to the cave. */
        OUT
    }

    /** A platform: its floor's middle and radius. */
    public record Room(int x, int y, int z, int r) {}

    /** A doorway in {@code room}: the middle block at the foot of its opening, and the way it faces (into the room). */
    public record Door(int room, int x, int y, int z, int fx, int fz, To to) {
        /** Whether it draws the air in: every door but the still ones. */
        public boolean draws() {
            return to != To.BACK;
        }
    }

    /** Where a traveller comes out: feet position (block middle) and the way they face. */
    public record Spot(double x, double y, double z, float yaw) {}

    /** A whole hall. */
    public record Plan(List<Room> rooms, List<Door> doors) {
        /** The doorway whose opening is nearest to a block. */
        public Door doorAt(int x, int y, int z) {
            Door best = null;
            long near = Long.MAX_VALUE;
            for (Door d : doors) {
                long dx = d.x - x, dy = d.y + 1 - y, dz = d.z - z, q = dx * dx + dy * dy + dz * dz;
                if (q < near) {
                    near = q;
                    best = d;
                }
            }
            return best;
        }

        /** Where a traveller arrives in {@code room}: near its -z edge, looking over it. */
        public Spot arrival(int room) {
            Room r = rooms.get(room);
            return new Spot(r.x + 0.5, r.y + 1, r.z + 0.5 - (r.r - 3), 0);
        }

        /** Just in front of a doorway, the way it faces. */
        public static Spot before(Door d) {
            return new Spot(d.x + 0.5 + d.fx * 1.5, d.y, d.z + 0.5 + d.fz * 1.5, yaw(d.fx, d.fz));
        }

        /** The door opposite an {@link To#ACROSS} one. */
        public Door across(Door d) {
            for (Door o : doors) if (o.to == To.ACROSS && o != d) return o;
            return d;
        }

        /** Where a doorway inside the hall leads; null for the way out. */
        public Spot leads(Door d) {
            return switch (d.to) {
                case ON -> arrival(d.room + 1);
                case BACK -> arrival(0);
                case ACROSS -> before(across(d));
                case OUT -> null;
            };
        }

        /** Where the arena's vault stands, in line with the core and the arrival, and faces: {x, y, z}. */
        public int[] vault() {
            Room a = rooms.get(ARENA);
            return new int[] {a.x, a.y + 1, a.z + a.r - 5};
        }
    }

    static float yaw(int fx, int fz) {
        return fz > 0 ? 0 : fz < 0 ? 180 : fx > 0 ? -90 : 90;
    }

    /** The hall of a seed, its arena of radius {@code arena}. */
    public static Plan plan(long seed, int arena) {
        SplittableRandom r = new SplittableRandom(seed ^ 0x57A7EDL);
        int m = r.nextBoolean() ? 1 : -1;
        List<Room> rooms = List.of(new Room(0, 0, 0, 7), new Room(-30 * m, 5, 26, 7), new Room(30 * m, 2, 34, 7), new Room(0, -12, 50 + arena, arena));
        List<Door> doors = new ArrayList<>();
        doors.add(door(0, rooms.get(0), 0, -1, To.OUT));
        int[][] sides = {{-1, 0}, {0, 1}, {1, 0}};
        for (int i = 0; i < ARENA; i++) {
            int on = r.nextInt(3);
            for (int k = 0; k < 3; k++) doors.add(door(i, rooms.get(i), sides[k][0], sides[k][1], k == on ? To.ON : To.BACK));
        }
        Room a = rooms.get(ARENA);
        doors.add(door(ARENA, a, -1, 0, To.ACROSS));
        doors.add(door(ARENA, a, 1, 0, To.ACROSS));
        doors.add(door(ARENA, a, 0, 1, To.OUT));
        return new Plan(rooms, List.copyOf(doors));
    }

    /** The door on the side (sx, sz) of a platform, facing its middle. */
    private static Door door(int i, Room r, int sx, int sz, To to) {
        return new Door(i, r.x + sx * (r.r - 1), r.y + 1, r.z + sz * (r.r - 1), -sx, -sz, to);
    }

    // ---- where halls lie: their own rows on the far side of the Dead Lattice's pockets (z below 0) ----

    /** Halls in a row. */
    public static final int ROW = 256;
    /** Blocks a hall reaches along z past its middle, at the widest arena; along x it reaches 40 each way. */
    public static final int LENGTH = 96;

    /** The middle of hall {@code index}: {x, z}. */
    public static int[] middle(int index, int spacing) {
        return new int[] {(index % ROW) * spacing + 8, -(index / ROW + 1) * spacing + 8};
    }

    /** The hall whose ground holds column (x, z), or -1 on the pockets' side. */
    public static int indexAt(int x, int z, int spacing) {
        int col = Math.floorDiv(x - 8 + spacing / 2, spacing), row = -Math.floorDiv(z - 8 - LENGTH / 2 + spacing / 2, spacing) - 1;
        return col < 0 || col >= ROW || row < 0 || row > Integer.MAX_VALUE / ROW - 1 ? -1 : row * ROW + col;
    }
}
