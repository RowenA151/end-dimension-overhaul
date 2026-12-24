package io.github.rowena151.endoverhaul.dungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The plan of a small trial dungeon (Rowen 2026-12-22: "small jigsaw dungeons that can spawn with 1 to 2 chambers, generally
 * one"): rooms joined door to door, grown from an entrance on the surface down to one Trial chamber, now and then a second,
 * with side rooms off the way that hold its lesser vaults. Free of Minecraft types: every number comes from the seed.
 *
 * <p>Each room is told in its own frame: {@code v} runs into the room from its way in (the first cell inside is v 0),
 * {@code u} across it (0 in the doorway's middle), y over the floor of that doorway. {@link Room#dir} is how many quarter
 * turns clockwise (seen from above) that frame is turned from u = +x, v = +z, the order of vanilla's rotations.
 */
public final class TrialHalls {
    private TrialHalls() {}

    /** How far under the entrance's floor the halls lie. */
    public static final int DEPTH = 15;
    /** The same under an End City's base floor. */
    public static final int CITY_DEPTH = 13;
    /** Doorways: half their width and their height. */
    public static final int DOOR_HALF = 1, DOOR_HIGH = 4;
    /** No room lies this far out from the entrance: the game builds a structure only in the chunks near its start. */
    public static final int REACH = 108;
    /** What {@link #floor} gives where a room's box is solid rock. */
    public static final int ROCK = Integer.MAX_VALUE;

    /** A kind of room: half its width, its length, its height over its door's floor and how far under that floor it goes. */
    public enum Kind {
        /** A straight stair down from the surface. */
        FLIGHT(1, DEPTH + 2, 5, DEPTH),
        /** A stair winding down round a pier. */
        WELL(3, 7, 5, DEPTH),
        HALLWAY(1, 7, 5, 0), GALLERY(2, 11, 6, 0), STEPS(1, 8, 5, 4), JUNCTION(4, 9, 6, 0),
        /** Where the thing the place was made for was done ({@link HallsPurpose}): on the way in, open along its middle. */
        WORK(4, 11, 6, 0),
        /** Where whoever lives here now has settled. */
        DEN(3, 8, 5, 0),
        SHRINE(2, 8, 5, 0), STORE(3, 6, 4, 0), POOL(3, 8, 5, 1), CELLS(3, 9, 4, 0), FALLEN(1, 6, 4, 0),
        /** The tuners' own store, walled up: it opens to a tune ({@link WarrenTune}). Always off a side of the work room. */
        VOICE(2, 5, 4, 0),
        /** Under an End City: the stair down through its base floor, round a post. */
        STAIR(1, 3, 3, CITY_DEPTH),
        /** Under an End City: niches a Shulker's wide, one of them still slept in. */
        ROOST(3, 8, 5, 0),
        /** Under an End City: planters of chorus, and a Chorus Moth's cocoon on the wall. */
        NURSERY(3, 7, 5, 0),
        CHAMBER(12, 25, 10, 3);

        public final int half, len, high, low;

        Kind(int half, int len, int high, int low) {
            this.half = half;
            this.len = len;
            this.high = high;
            this.low = low;
        }

        /** A side room: a dead end. */
        public boolean side() {
            return this == SHRINE || this == STORE || this == POOL || this == CELLS || this == FALLEN || this == DEN || this == ROOST || this == NURSERY || this == VOICE;
        }

        /** Holds a lesser vault. */
        public boolean vault() {
            return this == SHRINE || this == STORE || this == CELLS || this == ROOST;
        }
    }

    /** A kind of Trial chamber: its floor's shape decides how it is fought. {@code reach}: how far from the core creatures come in. */
    public enum Chamber {
        /** A sunken floor under a gallery, a stair in each side. */
        PIT(12, 25, 8, 3, 8),
        /** A raised platform in a deep hall, a bridge to it from either end. */
        PLATFORM(11, 23, 10, 2, 9),
        /** A long hall between two rows of pillars, the vault on a dais at its end. */
        NAVE(8, 27, 10, 0, 7),
        /** A round, domed bowl in rings of steps. */
        ROTUNDA(12, 25, 10, 3, 9),
        /** Two broad halls crossing, a pillar in each corner. */
        CROSSING(12, 25, 8, 0, 9),
        /** One side a terrace three blocks over the other. */
        TERRACE(11, 23, 9, 0, 8),
        /** The hall's walls came down and let the rock's own cave in: rough, uneven, no corner square. */
        CAVERN(12, 25, 9, 1, 9),
        /** Under an End City: four pillars, purple windows down both sides, the vault on a dais. */
        HALL(7, 17, 7, 0, 6),
        /** Under an End City: a basin with an End Ship half built in it, fought over from its deck, the quay and the floor under it. */
        DRYDOCK(10, 27, 8, 3, 8),
        /** Under an End City: raised beds of chorus under a glass ceiling, aisles between them. */
        GARDEN(9, 23, 8, 0, 8);

        public final int half, len, high, low, reach;

        Chamber(int half, int len, int high, int low, int reach) {
            this.half = half;
            this.len = len;
            this.high = high;
            this.low = low;
            this.reach = reach;
        }

        /** The core's v (its u is 0). */
        public int coreV() {
            return this == HALL ? 7 : len / 2;
        }

        /** The Trial Vault's v (its u is 0): on the far side from the way in. */
        public int vaultV() {
            return len - 2;
        }
    }

    /** A box of blocks, both ends in it. */
    public record Box(int x0, int y0, int z0, int x1, int y1, int z1) {
        public boolean near(Box o, int gap) {
            return x0 - gap <= o.x1 && x1 + gap >= o.x0 && y0 - gap <= o.y1 && y1 + gap >= o.y0 && z0 - gap <= o.z1 && z1 + gap >= o.z0;
        }

        public boolean holds(int x, int y, int z) {
            return x >= x0 && x <= x1 && y >= y0 && y <= y1 && z >= z0 && z <= z1;
        }
    }

    /** A doorway out of a room, in the room's frame: in the wall at (u, v), its floor at y, turned {@code turn} quarter turns from the room's own way. */
    public record Exit(int u, int v, int y, int turn) {}

    /**
     * One room. (x, y, z): its way in's first cell, at its floor, from the entrance's. {@code parent}: the index of the room its
     * way in opens from (-1: the surface); {@code chamber} null but for a CHAMBER; {@code exits}: the doorways really open.
     */
    public record Room(Kind kind, Chamber chamber, int dir, int x, int y, int z, int parent, int salt, List<Exit> exits) {
        public int half() {
            return chamber == null ? kind.half : chamber.half;
        }

        public int len() {
            return chamber == null ? kind.len : chamber.len;
        }

        public int high() {
            return chamber == null ? kind.high : chamber.high;
        }

        public int low() {
            return chamber == null ? kind.low : chamber.low;
        }

        /** A spot of this room's frame, from the entrance. */
        public int[] at(int u, int y, int v) {
            int[] t = turn(dir, u, v);
            return new int[] {x + t[0], this.y + y, z + t[1]};
        }

        private Box box(int u0, int y0, int v0, int u1, int y1, int v1) {
            int[] a = at(u0, y0, v0), b = at(u1, y1, v1);
            return new Box(Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.min(a[2], b[2]), Math.max(a[0], b[0]), Math.max(a[1], b[1]), Math.max(a[2], b[2]));
        }

        /** The room's inside: every cell of it lies in here, floor blocks not counted in. */
        public Box inside() {
            return box(-half(), 1 - low(), 0, half(), high(), len() - 1);
        }

        /** Its way in, cut through the wall it shares with the room before it. */
        public Box door() {
            return box(-DOOR_HALF, 1, -1, DOOR_HALF, DOOR_HIGH, -1);
        }
    }

    /** (u, v) turned {@code dir} quarter turns: {x, z}. */
    public static int[] turn(int dir, int u, int v) {
        return switch (Math.floorMod(dir, 4)) {
            case 0 -> new int[] {u, v};
            case 1 -> new int[] {-v, u};
            case 2 -> new int[] {-u, -v};
            default -> new int[] {v, -u};
        };
    }

    // ---------------------------------------------------------------- growing

    /**
     * How a dungeon grows. {@code second}: the chance of a second chamber; side rooms between {@code minSides} and
     * {@code maxSides}; {@code purpose}: what it was made for, which picks its side rooms and chambers. Under an End City it goes
     * down the stair in its base floor and has a shorter way.
     */
    public record Rules(double second, int minSides, int maxSides, HallsPurpose purpose) {
        boolean city() {
            return purpose == HallsPurpose.YARDS;
        }
    }

    /**
     * Grows the halls of {@code seed} from an entrance whose stair leads off {@code dir}. Always whole: an entrance, at least
     * one chamber, no two rooms touching but where a doorway joins them.
     */
    public static List<Room> grow(long seed, int dir, Rules rules) {
        SplittableRandom r = new SplittableRandom(seed * 0x9E3779B97F4A7C15L ^ 0x7121A1L);
        for (int tries = 0; tries < 40; tries++) {
            List<Room> out = attempt(r, dir, rules);
            if (out != null) return out;
        }
        List<Room> plain = new ArrayList<>();
        for (Kind k : new Kind[] {rules.city() ? Kind.STAIR : Kind.FLIGHT, Kind.WORK, Kind.CHAMBER})
            join(plain, plain.size() - 1, k, k == Kind.CHAMBER ? rules.purpose().chambers.get(0) : null, 0, dir, 1);
        if (rules.purpose() == HallsPurpose.TUNING) voice(plain, r);
        return plain;
    }

    private static List<Room> attempt(SplittableRandom r, int dir, Rules rules) {
        List<Room> out = new ArrayList<>();
        join(out, -1, rules.city() ? Kind.STAIR : r.nextBoolean() ? Kind.FLIGHT : Kind.WELL, null, 0, dir, r.nextInt());
        // the way to the chamber: a hall or gallery first, then crossings, steps and halls in any order, and last the room where the work was done
        List<Kind> way = new ArrayList<>(List.of(r.nextInt(3) == 0 ? Kind.GALLERY : Kind.HALLWAY, Kind.JUNCTION));
        if (rules.city()) {
            if (r.nextInt(2) == 0) way.add(Kind.STEPS);
        } else switch (r.nextInt(4)) {
            case 0 -> way.add(Kind.STEPS);
            case 1 -> way.add(Kind.HALLWAY);
            case 2 -> way.addAll(List.of(Kind.JUNCTION, Kind.STEPS));
            default -> way.addAll(List.of(Kind.STEPS, Kind.HALLWAY));
        }
        way.add(Kind.WORK);
        for (Kind k : way) if (!lead(out, r, k, null)) return null;
        List<Chamber> chambers = rules.purpose().chambers;
        Chamber first = chambers.get(r.nextInt(chambers.size()));
        if (!lead(out, r, Kind.CHAMBER, first)) return null;
        if (r.nextDouble() < rules.second()) {
            // out through one of the first chamber's sides, if there is room for it
            Chamber other = chambers.get((chambers.indexOf(first) + 1 + r.nextInt(chambers.size() - 1)) % chambers.size());
            int before = out.size(), chamber = before - 1;
            if (!join(out, chamber, r) || !lead(out, r, Kind.CHAMBER, other)) while (out.size() > before) drop(out);
        }
        if (rules.purpose() == HallsPurpose.TUNING && !voice(out, r)) return null;
        // the side rooms, off whatever ways are left
        int sides = rules.minSides() + r.nextInt(Math.max(1, rules.maxSides() - rules.minSides() + 1)), made = 0;
        // one that holds a lesser vault, whoever lives here now, and then whatever else the place needed
        HallsPurpose use = rules.purpose();
        List<Kind> kinds = new ArrayList<>(), rest = new ArrayList<>(use.sides);
        int one = r.nextInt(use.vaults.size());
        for (int i = 0; i < use.vaults.size(); i++) (i == one ? kinds : rest).add(use.vaults.get(i));
        if (!rules.city()) kinds.add(Kind.DEN); // a city's is its roost
        for (int n = rest.size() - 1; n > 0; n--) java.util.Collections.swap(rest, n, r.nextInt(n + 1));
        kinds.addAll(rest);
        List<int[]> free = new ArrayList<>();
        for (int i = 0; i < out.size(); i++) for (int e = 0; e < ways(out.get(i)).size(); e++) free.add(new int[] {i, e});
        for (int n = free.size() - 1; n > 0; n--) java.util.Collections.swap(free, n, r.nextInt(n + 1));
        for (int[] f : free) {
            if (made >= sides) break;
            if (made >= kinds.size()) break; // no two alike
            Kind k = kinds.get(made);
            if (join(out, f[0], k, null, f[1], dir, r.nextInt())) made++;
        }
        return made < Math.min(1, rules.minSides()) ? null : out;
    }

    /** The walled-up store, off either side of the work room. */
    private static boolean voice(List<Room> out, SplittableRandom r) {
        int work = 0;
        while (out.get(work).kind() != Kind.WORK) work++;
        int first = r.nextInt(2);
        for (int i = 0; i < 2; i++) if (join(out, work, Kind.VOICE, null, 1 + (first + i) % 2, 0, r.nextInt())) return true;
        return false;
    }

    /** A second chamber's hall, out of a side of the first. */
    private static boolean join(List<Room> out, int chamber, SplittableRandom r) {
        int n = ways(out.get(chamber)).size(), first = n == 0 ? 0 : r.nextInt(n);
        for (int i = 0; i < n; i++) if (join(out, chamber, Kind.HALLWAY, null, (first + i) % n, 0, r.nextInt())) return true;
        return false;
    }

    /** The next room of the way, out of the last one: any of its ways that has the space. */
    private static boolean lead(List<Room> out, SplittableRandom r, Kind k, Chamber c) {
        int last = out.size() - 1, n = ways(out.get(last)).size(), first = r.nextInt(n);
        for (int i = 0; i < n; i++) if (join(out, last, k, c, (first + i) % n, 0, r.nextInt())) return true;
        return false;
    }

    private static void drop(List<Room> out) {
        Room gone = out.remove(out.size() - 1);
        Room from = out.get(gone.parent());
        from.exits().remove(from.exits().size() - 1);
    }

    /** The same halls less side room {@code i}, its doorway never opened. */
    public static List<Room> without(List<Room> rooms, int i) {
        Room gone = rooms.get(i);
        List<Room> out = new ArrayList<>(rooms);
        Room from = rooms.get(gone.parent());
        List<Exit> exits = new ArrayList<>(from.exits());
        exits.removeIf(x -> {
            int[] wall = from.at(x.u(), x.y(), x.v()), step = turn(from.dir() + x.turn(), 0, 1);
            return wall[0] + step[0] == gone.x() && wall[1] == gone.y() && wall[2] + step[1] == gone.z();
        });
        out.set(gone.parent(), new Room(from.kind(), from.chamber(), from.dir(), from.x(), from.y(), from.z(), from.parent(), from.salt(), exits));
        out.remove(i);
        return out;
    }

    /** Builds a {@code k} on way {@code e} of room {@code parent}, if nothing else is in its place. */
    private static boolean join(List<Room> out, int parent, Kind k, Chamber c, int e, int dir, int salt) {
        if (parent < 0) return out.add(new Room(k, c, dir, 0, 0, 0, -1, salt, new ArrayList<>()));
        Room from = out.get(parent);
        Exit x = ways(from).get(e);
        if (from.exits().contains(x)) return false;
        int d = Math.floorMod(from.dir() + x.turn(), 4);
        int[] wall = from.at(x.u(), x.y(), x.v()), step = turn(d, 0, 1);
        Room room = new Room(k, c, d, wall[0] + step[0], wall[1], wall[2] + step[1], parent, salt, new ArrayList<>());
        Box in = room.inside();
        if (Math.max(Math.max(-in.x0(), in.x1()), Math.max(-in.z0(), in.z1())) >= REACH) return false;
        for (int i = 0; i < out.size(); i++) if (in.near(out.get(i).inside(), i == parent ? 0 : 3)) return false;
        // the entrance's court stands over the way in
        if (out.get(0).kind() != Kind.STAIR && in.near(new Box(-7, -4, -12, 7, 12, 12), 0) && in.y1() > -4) return false;
        out.add(room);
        from.exits().add(x);
        return true;
    }

    /** Every doorway a room could have besides its way in. */
    public static List<Exit> ways(Room r) {
        int side = r.half() + 1, len = r.len();
        return switch (r.kind()) {
            case FLIGHT, WELL -> List.of(new Exit(0, len, -DEPTH, 0));
            case STAIR -> List.of(new Exit(0, len, -CITY_DEPTH, 0));
            case HALLWAY -> List.of(new Exit(0, len, 0, 0));
            case STEPS -> List.of(new Exit(0, len, -4, 0));
            case GALLERY, JUNCTION, WORK -> List.of(new Exit(0, len, 0, 0), new Exit(side, len / 2, 0, 3), new Exit(-side, len / 2, 0, 1));
            case CHAMBER -> switch (r.chamber()) {
                case PLATFORM -> List.of(new Exit(side, len / 2, -2, 3), new Exit(-side, len / 2, -2, 1));
                case TERRACE -> List.of(new Exit(side, len / 2, 3, 3), new Exit(-side, len / 2, 0, 1));
                default -> List.of(new Exit(side, len / 2, 0, 3), new Exit(-side, len / 2, 0, 1));
            };
            default -> List.of();
        };
    }

    // ---------------------------------------------------------------- floors

    /** The floor block's y at (u, v) of a room's frame, or {@link #ROCK} where it is not open. The {@link Kind#WELL} winds over itself: its own builder knows it. */
    public static int floor(Room r, int u, int v) {
        if (Math.abs(u) > r.half() || v < 0 || v >= r.len()) return ROCK;
        return switch (r.kind()) {
            case FLIGHT -> -Math.min(v, DEPTH);
            case STEPS -> -Math.max(0, Math.min(4, v - 1));
            case POOL -> Math.abs(u) <= 1 && v >= 3 && v <= 5 ? -1 : 0;
            case CHAMBER -> chamber(r.chamber(), u, v, r.salt());
            default -> 0;
        };
    }

    private static int chamber(Chamber c, int u, int v, int salt) {
        int w = v - c.coreV(), au = Math.abs(u), aw = Math.abs(w), far = Math.max(au, aw);
        return switch (c) {
            // a gallery three wide; the stairs run in from it, three wide
            case PIT -> far >= 10 ? 0 : Math.min(au, aw) <= 1 && far >= 7 ? far - 10 + 1 : -3;
            // ledges at both ends, the platform's top two over them, the floor two under
            case PLATFORM -> aw >= 9 ? stairEnd(au, aw) : far <= 4 ? 2 : au <= 1 ? Math.max(0, Math.min(2, 7 - aw)) : aw <= 1 ? Math.max(-2, Math.min(2, 7 - au)) : -2;
            case NAVE -> aw >= 10 && w > 0 ? 1 : 0;
            case ROTUNDA -> {
                double d = Math.hypot(u, w);
                yield d > 12.5 ? ROCK : d > 9.6 ? 0 : d > 8.0 ? -1 : d > 6.4 ? -2 : -3;
            }
            case CROSSING -> au <= 4 || aw <= 4 || au + aw <= 13 ? 0 : ROCK;
            case HALL -> w >= 7 && au <= 3 ? 1 : 0;
            // quays all round a basin three deep, a stair down in each corner; the hull lies along it, a plank at either end
            case DRYDOCK -> au >= 8 || aw >= 11 || au <= hull(aw) ? 0 : au >= 6 && aw >= 9 ? aw - 11 : -3;
            case GARDEN -> au >= 3 && au <= 7 && aw >= 3 && aw <= 8 ? 1 : 0;
            // the terrace fills the right-hand side; a stair at each end of its edge
            case TERRACE -> u >= 5 ? 3 : u >= 2 && (aw >= 5 && aw <= 7) ? u - 1 : 0;
            case CAVERN -> {
                double t = Math.atan2(w, u), p = (salt & 1023) / 163.0;
                double edge = 11.3 + 0.8 * Math.sin(3 * t + p) + 0.6 * Math.sin(7 * t + p * 2);
                boolean way = au <= 1 || aw <= 1; // to its doors
                if (Math.hypot(u, w) > (way ? 13 : edge)) yield ROCK;
                double lie = Math.sin(u * 0.45 + p) + Math.cos(w * 0.5 - p);
                yield way || Math.hypot(u, w) < 3 || w > 8 && au < 4 ? 0 : lie > 1.0 ? 1 : lie < -1.0 ? -1 : 0;
            }
        };
    }

    /** The PLATFORM's ledges: at the door's height in the middle, down to the low floor at their ends. */
    private static int stairEnd(int au, int aw) {
        return au <= 7 ? 0 : au == 8 ? 0 : au == 9 ? -1 : -2;
    }

    /** Half the ship's width in the {@link Chamber#DRYDOCK} this far from its middle, planks at either end counted in; -1 past them. */
    public static int hull(int along) {
        return along <= 6 ? 3 : along <= 8 ? 2 : along <= 10 ? 1 : -1;
    }

    /** Which way the stair at (u, v) climbs, in quarter turns from +v; -1 where the floor is no stair. */
    public static int climbs(Room r, int u, int v) {
        int here = floor(r, u, v);
        if (here == ROCK) return -1;
        if (r.kind() == Kind.FLIGHT) return v < DEPTH ? 2 : -1;
        if (r.kind() == Kind.STEPS) return v >= 1 && v <= 4 ? 2 : -1;
        if (r.kind() != Kind.CHAMBER) return -1;
        Chamber c = r.chamber();
        int w = v - c.coreV(), au = Math.abs(u), aw = Math.abs(w);
        int out = au > aw ? u > 0 ? 3 : 1 : w > 0 ? 0 : 2, in = (out + 2) % 4;
        return switch (c) {
            case PIT -> Math.min(au, aw) <= 1 && Math.max(au, aw) >= 7 && Math.max(au, aw) <= 9 ? out : -1;
            case PLATFORM -> aw >= 9 ? au == 8 ? u > 0 ? 1 : 3 : au == 9 ? u > 0 ? 1 : 3 : -1
                    : Math.max(au, aw) > 4 && Math.min(au, aw) <= 1 && here > (au <= 1 ? 0 : -2) ? in : -1;
            case NAVE -> w == 10 ? 0 : -1;
            case ROTUNDA -> -1;
            case HALL -> w == 7 && au <= 2 ? 0 : w >= 7 && au == 3 ? u > 0 ? 1 : 3 : -1;
            case DRYDOCK -> here == -1 || here == -2 ? w > 0 ? 0 : 2 : -1;
            case TERRACE -> u >= 2 && u <= 4 && aw >= 5 && aw <= 7 ? 3 : -1;
            default -> -1;
        };
    }

    /** The ceiling's lowest block over the door's floor at (u, v): the room is open up to one under it. */
    public static int ceiling(Room r, int u, int v) {
        int top = r.high() + 1;
        if (r.kind() == Kind.FLIGHT || r.kind() == Kind.STEPS) return floor(r, u, v) + top;
        if (r.kind() != Kind.CHAMBER) return top;
        Chamber c = r.chamber();
        int w = v - c.coreV();
        return switch (c) {
            case ROTUNDA -> 5 + (int) Math.round(6 * Math.sqrt(Math.max(0, 1 - (u * u + w * w) / 165.0)));
            case NAVE -> Math.abs(u) > 5 ? top - 4 : Math.abs(u) == 5 ? top - 3 : top;
            case CROSSING -> Math.abs(u) > 4 && Math.abs(w) > 4 ? top - 2 : top;
            case CAVERN -> Math.max(5, 10 - (int) Math.round(Math.hypot(u, w) * 0.35 + Math.abs(Math.sin(u * 1.3 + w * 0.7 + (r.salt() & 63))) * 1.4));
            default -> top;
        };
    }

    /**
     * A bay of a room: three blocks along a wall with nothing in its way, where some of the place's work stands. (u, v): its
     * middle at the wall; {@code into}: which way that wall lies, in quarter turns from +v; {@code cut}: whether the wall may be cut into;
     * {@code deep}: whether a second row fits before it.
     */
    public record Bay(int u, int v, int into, boolean cut, boolean deep) {
        /** The cell {@code along} its wall (-1 to 1) and {@code out} from it (0 at the wall, -1 in it): {u, v}. */
        public int[] at(int along, int out) {
            int[] w = turn(into, 0, 1), a = turn(into, 1, 0);
            return new int[] {u + a[0] * along - w[0] * out, v + a[1] * along - w[1] * out};
        }
    }

    /** The bays of a room: a {@link Kind#WORK}'s, and those of a chamber's walls that its pillars, stairs and doors leave free. */
    public static List<Bay> bays(Room r) {
        List<Bay> out = new ArrayList<>();
        for (int s = -1; s <= 1; s += 2) {
            int in = s > 0 ? 3 : 1;
            if (r.kind() == Kind.WORK) {
                for (int v = 2; v <= 8; v += 3) if (v != 5 || !r.exits().contains(new Exit(5 * s, 5, 0, in))) out.add(new Bay(4 * s, v, in, v != 5 || wall(r, s), true));
                continue;
            }
            if (r.kind() != Kind.CHAMBER) continue;
            int m = r.chamber().coreV();
            switch (r.chamber()) {
                case PIT -> { for (int w : new int[] {-8, -3, 3, 8}) out.add(new Bay(12 * s, m + w, in, true, false)); }
                case PLATFORM -> { for (int w : new int[] {-6, 6}) out.add(new Bay(11 * s, m + w, in, true, true)); }
                case NAVE -> { for (int w : new int[] {-11, -6, 6}) out.add(new Bay(8 * s, m + w, in, true, true)); }
                case ROTUNDA -> { for (int w : new int[] {-8, 8}) out.add(new Bay(8 * s, m + w, in, false, false)); }
                case CROSSING -> { for (int o = -1; o <= 1; o += 2) out.add(new Bay(10 * s, m + 4 * o, o > 0 ? 0 : 2, true, true)); }
                case TERRACE -> { for (int w : new int[] {-6, 6}) out.add(new Bay(11 * s, m + w, in, true, s < 0)); }
                case CAVERN -> { for (int w : new int[] {-4, 4}) out.add(new Bay(8 * s, m + w, in, false, true)); }
                default -> {}
            }
        }
        return out;
    }

    /** Whether nothing opens out of the middle of this side wall. */
    private static boolean wall(Room r, int s) {
        return r.exits().stream().noneMatch(x -> x.u() * s > 0);
    }

    /** The core's floor over the way in's. */
    public static int coreFloor(Chamber c) {
        return switch (c) {
            case PIT, ROTUNDA -> -3;
            case PLATFORM -> 2;
            default -> 0;
        };
    }

    /** The Trial Vault's floor over the way in's. */
    public static int vaultFloor(Chamber c) {
        return c == Chamber.NAVE || c == Chamber.HALL ? 1 : 0;
    }
}
