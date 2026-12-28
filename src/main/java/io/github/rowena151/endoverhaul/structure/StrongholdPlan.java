package io.github.rowena151.endoverhaul.structure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import javax.annotation.Nullable;

/**
 * Which rooms a Threshold Stronghold has off its main hall, and where. The hall (stair, corridor, library, storeroom,
 * portal room) never changes; the four side rooms change sides, turn round, go to another part of the hall or are left
 * out. Every room is drawn at one place of its own ({@link Room}) and moved from there by its {@link Placed}. Pure.
 *
 * <p>The hall is its own mirror image about x = {@link #AXIS}, so a side is only a sign.
 */
public final class StrongholdPlan {
    /** The hall's middle column: a room moves to the other side by being mirrored about it. */
    public static final int AXIS = 11;

    private StrongholdPlan() {}

    /** A side room as it is drawn: on which side, its outer walls (x, y, z from and to) and the row its passage runs in. */
    public enum Room {
        GUARDROOM(false, -9, 3, 0, 6, 12, 20, 16),
        CISTERN(false, -13, -1, -3, 6, 21, 31, 24),
        MAP_ROOM(true, 23, 33, 0, 6, 21, 31, 28),
        CELLS(true, 21, 33, 0, 5, 31, 43, 34);

        final boolean east;
        final int x0, x1, y0, y1, z0, z1, door;

        Room(boolean east, int x0, int x1, int y0, int y1, int z0, int z1, int door) {
            this.east = east;
            this.x0 = x0;
            this.x1 = x1;
            this.y0 = y0;
            this.y1 = y1;
            this.z0 = z0;
            this.z1 = z1;
            this.door = door;
        }

        /** How far the wall its passage goes through is from the axis, as drawn. */
        int near() {
            return east ? x0 - AXIS : AXIS - x1;
        }
    }

    /** A part of the hall a side room may open off: how far its wall and the room's are from the axis, the rows the room may take and the rows its passage may. */
    public enum Slot {
        CORRIDOR(2, 8, 0, 20, 16, 17),
        LIBRARY(8, 12, 21, 31, 23, 29),
        STOREROOM(5, 10, 31, 49, 33, 35);

        final int hall, near, z0, z1, door0, door1;

        Slot(int hall, int near, int z0, int z1, int door0, int door1) {
            this.hall = hall;
            this.near = near;
            this.z0 = z0;
            this.z1 = z1;
            this.door0 = door0;
            this.door1 = door1;
        }

        /** Whether a passage may open in row {@code z} (the library's middle column stands in one of them). */
        boolean opens(int z) {
            return z >= door0 && z <= door1 && !(this == LIBRARY && z == 26);
        }
    }

    /** Where something is built instead of where it is drawn: moved, and mirrored from side to side or front to back. */
    public interface Frame {
        int x(int x);

        int z(int z);

        boolean mirrored();

        boolean turned();
    }

    /** The hall seen in a mirror: the storeroom, when its passage opens to the west. */
    static final Frame MIRROR = new Frame() {
        @Override
        public int x(int x) {
            return 2 * AXIS - x;
        }

        @Override
        public int z(int z) {
            return z;
        }

        @Override
        public boolean mirrored() {
            return true;
        }

        @Override
        public boolean turned() {
            return false;
        }
    };

    /** A room where it stands: which part of the hall, which side, turned front to back or not, and its first row. */
    public record Placed(Room room, Slot slot, boolean east, boolean turned, int z0) implements Frame {
        @Override
        public boolean mirrored() {
            return east != room.east;
        }

        @Override
        public int x(int x) {
            int out = Math.abs(x - AXIS) - room.near() + slot.near;
            return east ? AXIS + out : AXIS - out;
        }

        @Override
        public int z(int z) {
            return turned ? z0 + room.z1 - z : z0 + z - room.z0;
        }

        /** The row its passage runs in. */
        public int door() {
            return z(room.door);
        }

        /** Its outer walls: x0, y0, z0, x1, y1, z1. */
        public int[] walls() {
            int a = x(room.x0), b = x(room.x1);
            return new int[] {Math.min(a, b), room.y0, z0, Math.max(a, b), room.y1, z0 + room.z1 - room.z0};
        }

        /** Its passage from wall to wall, one block wide: x0, x1. */
        public int[] passage() {
            return east ? new int[] {AXIS + slot.hall, AXIS + slot.near} : new int[] {AXIS - slot.near, AXIS - slot.hall};
        }

        int[] save() {
            return new int[] {room.ordinal(), slot.ordinal(), east ? 1 : 0, turned ? 1 : 0, z0};
        }
    }

    /** The room a kind can't do without: the hold's barracks, the study's cells. */
    @Nullable
    static Room needed(StrongholdKind kind) {
        return switch (kind) {
            case HOLD -> Room.GUARDROOM;
            case STUDY -> Room.CELLS;
            default -> null;
        };
    }

    /**
     * The side rooms of one stronghold. Each is there with {@code chance}, at least {@code least} of them and always the
     * one its kind needs; no two overlap, and the storeroom opens to one side at most (its stores stand along the other).
     */
    public static List<Placed> of(long seed, StrongholdKind kind, double chance, int least) {
        SplittableRandom r = new SplittableRandom(seed);
        List<Room> all = shuffled(r, List.of(Room.values()));
        Set<Room> rooms = EnumSet.noneOf(Room.class);
        if (needed(kind) != null) rooms.add(needed(kind));
        for (Room q : all) if (r.nextDouble() < chance) rooms.add(q);
        for (Room q : all) if (rooms.size() < least) rooms.add(q);
        List<Placed> out = new ArrayList<>();
        List<Room> left = new ArrayList<>(rooms);
        // the one that fits in the fewest places first, so what is left always has a place
        left.sort((a, b) -> Boolean.compare(b == Room.CELLS, a == Room.CELLS));
        if (!place(r, left, 0, out)) throw new IllegalStateException("no place for " + rooms);
        return List.copyOf(out);
    }

    private static boolean place(SplittableRandom r, List<Room> rooms, int i, List<Placed> out) {
        if (i == rooms.size()) return true;
        for (Placed p : shuffled(r, spots(rooms.get(i)))) {
            if (out.stream().anyMatch(o -> o.slot == p.slot && (o.east == p.east || p.slot == Slot.STOREROOM))) continue;
            out.add(p);
            if (place(r, rooms, i + 1, out)) return true;
            out.removeLast();
        }
        return false;
    }

    /** Everywhere a room can stand. */
    static List<Placed> spots(Room room) {
        List<Placed> out = new ArrayList<>();
        int long_ = room.z1 - room.z0;
        for (Slot s : Slot.values())
            for (boolean east : new boolean[] {false, true})
                for (boolean turned : new boolean[] {false, true})
                    for (int z = s.z0; z + long_ <= s.z1; z++) {
                        Placed p = new Placed(room, s, east, turned, z);
                        if (s.opens(p.door())) out.add(p);
                    }
        return out;
    }

    private static <T> List<T> shuffled(SplittableRandom r, List<T> in) {
        List<T> out = new ArrayList<>(in);
        for (int i = out.size() - 1; i > 0; i--) Collections.swap(out, i, r.nextInt(i + 1));
        return out;
    }

    static int[] save(List<Placed> rooms) {
        return rooms.stream().flatMapToInt(p -> java.util.Arrays.stream(p.save())).toArray();
    }

    static List<Placed> load(int[] saved) {
        List<Placed> out = new ArrayList<>();
        for (int i = 0; i + 4 < saved.length; i += 5)
            out.add(new Placed(Room.values()[saved[i]], Slot.values()[saved[i + 1]], saved[i + 2] == 1, saved[i + 3] == 1, saved[i + 4]));
        return List.copyOf(out);
    }
}
