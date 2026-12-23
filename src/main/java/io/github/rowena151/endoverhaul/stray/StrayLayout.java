package io.github.rowena151.endoverhaul.stray;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The plan of one Strayed Hall (docs/21), as pure maths: torn platforms hang apart in the void, and only doorways join
 * them. One to three platforms lie on the way, then an arena, now and then a second; up to two side rooms with a small vault
 * hang off the way. Every platform on the way holds three doors. One draws the air in and leads on; the other two are still:
 * most lead back to the first platform, a few to a side room. An arena has a pair of doors that lead to each other.
 *
 * <p>All places are blocks from the hall's middle, which is the middle of the first platform's floor. No Minecraft types.
 */
public final class StrayLayout {
    private StrayLayout() {}

    /** What was torn out to make a platform. */
    public enum Kind {
        /** A round floor. */
        ROUND,
        /** A ring round a hole. */
        RING,
        /** Two lumps with a narrow neck between them. */
        SPAN,
        /** A floor that climbs three steps to its far half. */
        STEPS,
        /** A storeroom: broken walls round a cracked vault. */
        STORE,
        /** The floor of a trial. */
        ARENA
    }

    /** Where a doorway leads. */
    public enum To {
        /** The next platform. */
        ON,
        /** Back to the first platform. */
        BACK,
        /** To a side room. */
        ASIDE,
        /** Out of a side room, to the door that led there. */
        RETURN,
        /** Across the arena, to the door opposite. */
        ACROSS,
        /** Out of the hall, to the cave. */
        OUT
    }

    /** How much there is to a hall: the arenas' radius, platforms on the way, side rooms, arenas. Kept with the hall, so it never changes once made. */
    public record Shape(int arena, int ways, int sides, int arenas) {
        /** Most platforms on the way, side rooms and arenas a hall has ground for. */
        public static final int WAYS = 3, SIDES = 2, ARENAS = 2;

        public Shape {
            ways = Math.clamp(ways, 1, WAYS);
            sides = Math.clamp(sides, 0, SIDES);
            arenas = Math.clamp(arenas, 1, ARENAS);
        }

        /** A new hall's, from its seed. */
        public static Shape roll(long seed, int arena, int minWays, int maxWays, int minSides, int maxSides, double secondArena) {
            SplittableRandom r = new SplittableRandom(seed ^ 0x5A4BEL);
            return new Shape(arena, r.nextInt(minWays, Math.max(minWays, maxWays) + 1), r.nextInt(minSides, Math.max(minSides, maxSides) + 1), r.nextDouble() < secondArena ? 2 : 1);
        }
    }

    /** A platform: its floor's middle, how far that reaches, and its shape. */
    public record Room(int x, int y, int z, int r, Kind kind) {}

    /** A doorway in {@code room}: the middle block at the foot of its opening, the way it faces (into the room), and the room it leads to (its own if none). */
    public record Door(int room, int x, int y, int z, int fx, int fz, To to, int into) {
        /** Whether it draws the air in: every door but the still ones. */
        public boolean draws() {
            return to == To.ON || to == To.ACROSS || to == To.OUT;
        }
    }

    /** Where a traveller comes out: feet position (block middle) and the way they face. */
    public record Spot(double x, double y, double z, float yaw) {}

    /** A whole hall: the platforms on the way in the order they are walked, then its arenas, then its side rooms. */
    public record Plan(Shape shape, List<Room> rooms, List<Door> doors) {
        /** The first arena's index; those before it are the platforms on the way. */
        public int arena() {
            return shape.ways();
        }

        /** The last arena's index; those after it are side rooms. */
        public int lastArena() {
            return shape.ways() + shape.arenas() - 1;
        }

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
            for (Door o : doors) if (o.to == To.ACROSS && o.room == d.room && o != d) return o;
            return d;
        }

        /** Where a doorway inside the hall leads; null for the way out. */
        public Spot leads(Door d) {
            return switch (d.to) {
                case ON, BACK, ASIDE -> arrival(d.into);
                case ACROSS -> before(across(d));
                case RETURN -> {
                    for (Door o : doors) if (o.to == To.ASIDE && o.into == d.room) yield before(o);
                    yield arrival(0);
                }
                case OUT -> null;
            };
        }

        /** Where the vault of an arena or a side room stands, in line with the arrival, and faces: {x, y, z}. */
        public int[] vault(int room) {
            Room a = rooms.get(room);
            return new int[] {a.x, a.y + 1, a.z + (a.kind == Kind.STORE ? 3 : a.r - 5)};
        }
    }

    static float yaw(int fx, int fz) {
        return fz > 0 ? 0 : fz < 0 ? 180 : fx > 0 ? -90 : 90;
    }

    /** The sideways reach of the two columns platforms hang in, and the blocks from one row of them to the next. */
    private static final int COLUMN = 26, ROWS = 38;

    /** The hall of a seed. */
    public static Plan plan(long seed, Shape shape) {
        SplittableRandom r = new SplittableRandom(seed ^ 0x57A7EDL);
        int ways = shape.ways(), arenas = shape.arenas(), sides = shape.sides(), hung = ways - 1 + sides, rows = (hung + 1) / 2;
        // each hangs in a slot of its own, left or right of the hall's middle, in no order: the next door may lead anywhere
        List<int[]> slots = new ArrayList<>();
        for (int i = 0; i < rows * 2; i++) slots.add(new int[] {(i % 2 == 0 ? -COLUMN : COLUMN) + r.nextInt(-3, 4), r.nextInt(-5, 9), 28 + i / 2 * ROWS + r.nextInt(-2, 3)});
        if (hung % 2 == 1) slots.remove(slots.size() - 1 - r.nextInt(2));
        shuffle(slots, r);
        List<Kind> kinds = new ArrayList<>(List.of(Kind.RING, Kind.SPAN, Kind.STEPS, Kind.ROUND));
        shuffle(kinds, r);
        List<Room> rooms = new ArrayList<>();
        rooms.add(new Room(0, 0, 0, reach(Kind.ROUND), Kind.ROUND));
        for (int i = 1; i < ways; i++) rooms.add(hang(slots.get(i - 1), kinds.get(i - 1)));
        int z = (rows == 0 ? 0 : 28 + (rows - 1) * ROWS) + 20 + shape.arena();
        for (int i = 0; i < arenas; i++) rooms.add(new Room(i == 0 ? 0 : r.nextInt(-8, 9), -12 - 6 * i, z + i * (2 * shape.arena() + 14), shape.arena(), Kind.ARENA));
        for (int i = 0; i < sides; i++) rooms.add(hang(slots.get(ways - 1 + i), Kind.STORE));

        List<Door> doors = new ArrayList<>();
        doors.add(door(0, rooms.get(0), 0, -1, To.OUT, 0));
        int[][] walls = {{-1, 0}, {0, 1}, {1, 0}};
        List<Integer> still = new ArrayList<>(); // the still doors, any of which may lead to a side room
        for (int i = 0; i < ways; i++) {
            int on = r.nextInt(3);
            for (int k = 0; k < 3; k++) {
                if (k != on) still.add(doors.size());
                doors.add(door(i, rooms.get(i), walls[k][0], walls[k][1], k == on ? To.ON : To.BACK, k == on ? i + 1 : 0));
            }
        }
        shuffle(still, r);
        for (int i = 0; i < sides; i++) {
            int at = still.get(i), store = ways + arenas + i;
            Door d = doors.get(at);
            doors.set(at, new Door(d.room, d.x, d.y, d.z, d.fx, d.fz, To.ASIDE, store));
            doors.add(door(store, rooms.get(store), 0, -1, To.RETURN, d.room));
        }
        for (int i = ways; i < ways + arenas; i++) {
            Room a = rooms.get(i);
            doors.add(door(i, a, -1, 0, To.ACROSS, i));
            doors.add(door(i, a, 1, 0, To.ACROSS, i));
            doors.add(i == ways + arenas - 1 ? door(i, a, 0, 1, To.OUT, i) : door(i, a, 0, 1, To.ON, i + 1));
        }
        return new Plan(shape, List.copyOf(rooms), List.copyOf(doors));
    }

    private static Room hang(int[] slot, Kind k) {
        return new Room(slot[0], slot[1], slot[2], reach(k), k);
    }

    private static <T> void shuffle(List<T> l, SplittableRandom r) {
        for (int i = l.size() - 1; i > 0; i--) java.util.Collections.swap(l, i, r.nextInt(i + 1));
    }

    /** How far a platform reaches from its middle; an arena's is the hall's own. */
    static int reach(Kind k) {
        return switch (k) {
            case ROUND -> 7;
            case RING -> 9;
            case SPAN -> 14;
            case STEPS -> 8;
            case STORE -> 6;
            case ARENA -> 12;
        };
    }

    /** The door on the side (sx, sz) of a platform, facing its middle. */
    private static Door door(int i, Room r, int sx, int sz, To to, int into) {
        int x = sx * (r.r - 1), z = sz * (r.r - 1);
        if (sx != 0 && r.kind == Kind.SPAN) { // on the far lump
            x = sx * 5;
            z = 8;
        } else if (sx != 0 && r.kind == Kind.STEPS) z = -2; // at the foot of the steps
        return new Door(i, r.x + x, r.y + 1 + lie(r.kind, x, z), r.z + z, -sx, -sz, to, into);
    }

    // ---- the shapes: x and z from a platform's middle ----

    /** How high a platform's floor stands over its middle's level; an arena's is {@link StrayGround}'s. */
    static int lie(Kind k, int x, int z) {
        return k == Kind.STEPS ? Math.clamp(z, 0, 3) : 0;
    }

    /** How far inside a platform's edge a column lies; below 0 it is outside. */
    static double in(Kind k, int r, int x, int z) {
        double d = Math.hypot(x, z), rim = r + 0.8 - d;
        return switch (k) {
            case RING -> Math.min(rim, d - 3.2);
            case SPAN -> Math.max(Math.max(5.8 - Math.hypot(x, z + 8), 6.8 - Math.hypot(x, z - 8)), Math.abs(z) <= 5 ? 1.8 - Math.abs(x) : -9);
            default -> rim;
        };
    }

    /** The most {@link #in} gets, in the middle of the floor. */
    static double thick(Kind k, int r) {
        return switch (k) {
            case RING -> (r + 0.8 - 3.2) / 2;
            case SPAN -> 6.8;
            default -> r + 0.8;
        };
    }

    /** Whether a column is walked on however ragged the edge is: the neck between two lumps. */
    static boolean neck(Kind k, int x, int z) {
        return k == Kind.SPAN && Math.abs(x) <= 1 && Math.abs(z) <= 5;
    }

    /** Where lamps are let into a platform's floor. */
    static int[][] lamps(Kind k) {
        return switch (k) {
            case RING -> new int[][] {{4, 4}, {-4, 4}, {-4, -4}, {4, -4}};
            case SPAN -> new int[][] {{-3, -6}, {3, -6}, {-3, 5}, {3, 5}, {0, 0}};
            case STEPS -> new int[][] {{-3, -4}, {3, -4}, {-3, 4}, {3, 4}};
            case STORE -> new int[][] {{3, 0}, {-3, 0}};
            default -> new int[][] {{3, 3}, {-3, 3}, {-3, -3}, {3, -3}};
        };
    }

    /** Where a platform's broken pillars stand, clear of its doors; a storeroom has walls instead. */
    static int[][] pillars(Kind k) {
        return switch (k) {
            case RING -> new int[][] {{5, 5}, {-5, 5}, {-5, -5}, {5, -5}};
            case SPAN -> new int[][] {{4, -9}, {-4, -9}, {-4, 4}, {4, 4}};
            case STEPS -> new int[][] {{5, 5}, {-5, 5}, {-5, -5}, {5, -5}};
            case STORE -> new int[0][];
            default -> new int[][] {{4, 4}, {-4, 4}, {-4, -4}, {4, -4}};
        };
    }

    // ---- where halls lie: their own rows on the far side of the Dead Lattice's pockets (z below 0) ----

    /** Halls in a row. */
    public static final int ROW = 256;
    /** Blocks the longest hall reaches along z past its middle, at the widest arenas, and along x each way. */
    public static final int LENGTH = 190, WIDTH = 48;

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
