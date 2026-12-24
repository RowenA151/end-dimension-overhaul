package io.github.rowena151.endoverhaul.stray;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What still stands of the hall round each platform of a Strayed Hall, as pure maths (docs/21): the outer wall that joined
 * its doors, tall beside each door and broken down between them, and the ribs of the dome over it, some whole up to the
 * crown and some snapped off. Where the hall tore, a side of the wall and its rib are gone, and hang out in the dark a few
 * blocks from where they broke, in pieces. No Minecraft types.
 */
final class StrayShell {
    /** What a block of the shell is. */
    enum Part {
        /** The wall's foot and the crown of the dome. */
        COURSE,
        WALL,
        /** The posts in the wall. */
        POST,
        /** The ribs of the dome. */
        RIB,
        LAMP,
        /** The rock a drifting piece took with it. */
        ROCK,
        /** Under a snapped rib or the crown: what grew there since. */
        TIP
    }

    /** A block of the shell, from its platform's middle; its floor is y 0. A foot is the lowest of what still stands, and needs ground under it. */
    record Bit(int x, int y, int z, Part part, boolean foot) {
        Bit(int x, int y, int z, Part part) {
            this(x, y, z, part, false);
        }
    }

    /** A side the hall tore open at: its bearing and half its width, in radians. */
    private record Tear(double bearing, double half) {}

    /** The round wall of a platform: its middle's z, the wall's radius, and which of the eight ribs it may have (bit k: bearing k * 45 degrees). */
    private record Round(int cz, double r, int ribs, double whole) {}

    /** How high the wall stands beside a door, and the rib's feet over it. */
    private static final double BESIDE = 6;
    private static final int SPRING = 4;

    private StrayShell() {}

    static List<Bit> of(StrayLayout.Plan plan, int room, long seed) {
        StrayLayout.Room r = plan.rooms().get(room);
        List<Bit> out = new ArrayList<>();
        for (Round w : rounds(r)) {
            List<Tear> tears = tears(r, w, seed);
            List<Bit> wall = new ArrayList<>();
            wall(plan, room, w, tears, seed, wall);
            out.addAll(held(wall));
            dome(plan, room, w, tears, seed, out);
        }
        return out;
    }

    private static List<Round> rounds(StrayLayout.Room r) {
        return switch (r.kind()) {
            case ROUND -> List.of(new Round(0, r.r() + 0.8, 0xFF, 0.55));
            case RING -> List.of(new Round(0, r.r() + 0.8, 0xFF, 0.45));
            // an apse behind the top of the steps; none over the side doors, which stand three blocks lower
            case STEPS -> List.of(new Round(0, r.r() + 0.8, 0b00001110, 0.8));
            case SPAN -> List.of(new Round(-8, 5.8, 0b10100000, 0), new Round(8, 6.8, 0xFF, 0.35));
            // the great dome: hardly more than its springing is left, so the fight has the sky
            case ARENA -> List.of(new Round(0, r.r() + 0.8, 0xFF, 0.2));
            case STORE -> List.of();
        };
    }

    /** Between the doors, on a diagonal: two of them round an arena. */
    private static List<Tear> tears(StrayLayout.Room r, Round w, long seed) {
        int first = (int) (StrayHallBuilder.hash(seed, 7, w.cz, 201) * 4);
        double half = r.kind() == StrayLayout.Kind.ARENA ? 0.5 : 0.46;
        // the near lump of a span is torn off where no neck needs the ground: behind whoever arrives
        if (w.cz < 0) return List.of(new Tear(-Math.PI / 4 * (first < 2 ? 1 : 3), half));
        List<Tear> out = new ArrayList<>(List.of(new Tear(Math.PI / 4 + first * Math.PI / 2, half)));
        if (r.kind() == StrayLayout.Kind.ARENA) out.add(new Tear(Math.PI / 4 + (first + 1 + (int) (StrayHallBuilder.hash(seed, 8, w.cz, 202) * 2)) * Math.PI / 2, half));
        return out;
    }

    /** The floor at the edge of a platform where a side of its wall tore away, best first: a step in from the rim, in the middle of the gap. */
    static List<int[]> edge(StrayLayout.Plan plan, int room, long seed) {
        StrayLayout.Room r = plan.rooms().get(room);
        List<Round> rounds = rounds(r);
        Round w = rounds.get(rounds.size() - 1);
        List<Tear> tears = tears(r, w, seed);
        double mid = tears.get(0).bearing;
        List<int[]> out = new ArrayList<>();
        for (int x = -r.r(); x <= r.r(); x++)
            for (int z = -r.r(); z <= r.r(); z++) {
                double in = w.r - Math.hypot(x, z - w.cz);
                if (in >= 0.8 && in < 2.8 && Math.abs(turn(Math.atan2(z - w.cz, x) - mid)) < tears.get(0).half) out.add(new int[] {x, z});
            }
        out.sort(java.util.Comparator.comparingDouble(e -> Math.abs(w.r - Math.hypot(e[0], e[1] - w.cz) - 1.5) + Math.abs(turn(Math.atan2(e[1] - w.cz, e[0]) - mid))));
        return out;
    }

    /** Whether what stood at a column inside the wall went with a side that tore away. */
    static boolean gone(StrayLayout.Plan plan, int room, int x, int z, long seed) {
        StrayLayout.Room r = plan.rooms().get(room);
        for (Round w : rounds(r))
            if (Math.hypot(x, z - w.cz) < w.r && torn(tears(r, w, seed), Math.atan2(z - w.cz, x), new int[1])) return true;
        return false;
    }

    /** Whether bearing {@code t} lies in a tear; which one goes in {@code at[0]}. */
    private static boolean torn(List<Tear> tears, double t, int[] at) {
        for (int i = 0; i < tears.size(); i++)
            if (Math.abs(turn(t - tears.get(i).bearing)) < tears.get(i).half) {
                at[0] = i;
                return true;
            }
        return false;
    }

    private static double turn(double a) {
        return Math.atan2(Math.sin(a), Math.cos(a));
    }

    /** Where the piece at bearing {@code t} of a tear has got to: each tear broke in two. */
    private static int[] drift(Tear tear, int i, double t, double r, long seed) {
        int half = turn(t - tear.bearing) < 0 ? 0 : 1;
        double a = tear.bearing + (half == 0 ? -1 : 1) * tear.half * 0.7, out = 3.5 + Math.min(r, 13) * 0.15 + StrayHallBuilder.hash(seed, i, half, 203) * 3.5;
        return new int[] {(int) Math.round(Math.cos(a) * out), (int) Math.round(StrayHallBuilder.hash(seed, i, half, 204) * 7 - 2.5), (int) Math.round(Math.sin(a) * out)};
    }

    /** How high the wall stands at a column before any of it tore: 0 where there is none. */
    static int tall(StrayLayout.Plan plan, int room, int x, int z, long seed) {
        StrayLayout.Room r = plan.rooms().get(room);
        for (Round w : rounds(r)) {
            double d = Math.hypot(x, z - w.cz), in = w.r - d;
            if (in < 0.2 || in >= 1.4 || clear(plan, room, x, z)) continue;
            // the wall round a lump of a span stops where the other lump or the neck begins
            if (r.kind() == StrayLayout.Kind.SPAN && Math.abs(x) <= 2 && Math.abs(z) <= 6) continue;
            double near = 99;
            for (StrayLayout.Door o : plan.doors()) if (o.room() == room) near = Math.min(near, Math.hypot(x - (o.x() - r.x()), z - (o.z() - r.z())) - 2.5);
            double fall = r.kind() == StrayLayout.Kind.ARENA ? 0.9 : 0.75;
            double h = Math.max(BESIDE - fall * Math.max(0, near), r.kind() == StrayLayout.Kind.ARENA ? 0.4 : 1.8)
                    + (StrayHallBuilder.patch(seed + 51, x, 0, z, 3) - 0.5) * 4;
            return Math.max(0, (int) Math.round(h));
        }
        return 0;
    }

    /** Ground no wall may take: the ways to and through the doors, and where travellers come out. */
    private static boolean clear(StrayLayout.Plan plan, int room, int x, int z) {
        StrayLayout.Room r = plan.rooms().get(room);
        StrayLayout.Spot s = plan.arrival(room);
        if (Math.hypot(x + 0.5 + r.x() - s.x(), z + 0.5 + r.z() - s.z()) < 2) return true;
        for (StrayLayout.Door d : plan.doors()) {
            if (d.room() != room) continue;
            int dx = x - (d.x() - r.x()), dz = z - (d.z() - r.z()), out = dx * d.fx() + dz * d.fz();
            if (out >= -1 && out < 5 && Math.abs(dx * d.fz() + dz * d.fx()) <= StrayFrame.SIDE) return true;
        }
        return false;
    }

    private static void wall(StrayLayout.Plan plan, int room, Round w, List<Tear> tears, long seed, List<Bit> out) {
        int reach = (int) Math.ceil(w.r) + 1;
        int[] at = new int[1];
        int posts = (int) Math.round(w.r * Math.PI * 2 / 5 / 8) * 8;
        for (int x = -reach; x <= reach; x++)
            for (int z = w.cz - reach; z <= w.cz + reach; z++) {
                double d = Math.hypot(x, z - w.cz);
                if (w.r - d < 0.2 || w.r - d >= 1.4) continue;
                int h = tall(plan, room, x, z, seed);
                if (h == 0) continue;
                double t = Math.atan2(z - w.cz, x), k = (t / (Math.PI * 2) + 1) * posts, off = Math.abs(k - Math.round(k)) * Math.PI * 2 * w.r / posts;
                boolean post = off < 0.6, open = off > 1.4;
                int px = 0, py = StrayLayout.lie(plan.rooms().get(room).kind(), x, z), pz = 0;
                boolean torn = torn(tears, t, at);
                if (torn) {
                    int[] o = drift(tears.get(at[0]), at[0], t, w.r, seed);
                    px = o[0];
                    py += o[1];
                    pz = o[2];
                    h = Math.max(h, 2) + 1;
                    // what the piece stands on tore off with it
                    int deep = 1 + (int) (StrayHallBuilder.patch(seed + 53, x, 0, z, 2) * 4);
                    for (int y = 0; y >= -deep; y--) out.add(new Bit(x + px, y + py, z + pz, y == 0 ? Part.COURSE : Part.ROCK));
                } else if (post) h++;
                boolean lit = post && h >= 4 && Math.floorMod(Math.round(k), 2) == 1;
                for (int y = 1; y <= h; y++) {
                    // a window between two posts, where the wall still stands over it
                    if (open && (y == 2 || y == 3) && h >= 4) continue;
                    out.add(new Bit(x + px, y + py, z + pz, lit && y == 3 ? Part.LAMP : y == 1 && !post ? Part.COURSE : post ? Part.POST : Part.WALL, y == 1 && !torn));
                }
            }
    }

    /** What of a wall hangs together with a foot of it or with the rock it drifts on: not what was left over a window when both sides had come down. */
    private static List<Bit> held(List<Bit> wall) {
        Map<List<Integer>, Bit> loose = new HashMap<>();
        ArrayDeque<Bit> next = new ArrayDeque<>();
        for (Bit b : wall) if (b.foot || b.part == Part.ROCK) next.add(b);
            else loose.put(List.of(b.x, b.y, b.z), b);
        while (!next.isEmpty()) {
            Bit b = next.poll();
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                Bit n = loose.remove(List.of(b.x + dx, b.y + dy, b.z + dz));
                if (n != null) next.add(n);
            }
        }
        return wall.stream().filter(b -> !loose.containsKey(List.of(b.x, b.y, b.z))).toList();
    }

    private static void dome(StrayLayout.Plan plan, int room, Round w, List<Tear> tears, long seed, List<Bit> out) {
        double rim = w.r - 0.8, crown = Math.max(1.6, rim * 0.28), rise = rim * 0.75;
        int whole = 0, high = SPRING + (int) Math.round(rise * Math.sqrt(1 - crown / rim * crown / rim));
        int[] at = new int[1];
        StrayLayout.Kind kind = plan.rooms().get(room).kind();
        // over the steps the whole dome springs from the level at their top
        int up = kind == StrayLayout.Kind.STEPS ? 3 : 0;
        for (int k = 0; k < 8; k++) {
            if ((w.ribs >> k & 1) == 0) continue;
            double t = k * Math.PI / 4;
            boolean torn = torn(tears, t, at), full = !torn && StrayHallBuilder.hash(seed, k, w.cz, 205) < w.whole;
            double keep = full ? 1 : 0.22 + 0.33 * StrayHallBuilder.hash(seed, k, w.cz, 206);
            if (full) whole++;
            int[] o = torn ? drift(tears.get(at[0]), at[0], t, w.r, seed) : new int[3];
            o[1] += up;
            // a rib springs from a post of its own; over a door the frame carries it, and only a whole one still hangs there
            int fx = (int) Math.round(Math.cos(t) * rim), fz = w.cz + (int) Math.round(Math.sin(t) * rim);
            boolean door = clear(plan, room, fx, fz);
            int foot = 1 - up + StrayLayout.lie(kind, fx, fz);
            if (!door) for (int y = foot; y <= SPRING; y++) out.add(new Bit(fx + o[0], y + o[1], fz + o[2], Part.RIB, y == foot && !torn));
            if (torn) for (int y = 1; y <= 2; y++) out.add(new Bit(fx + o[0], foot - y + o[1], fz + o[2], Part.ROCK));
            else if (!full) continue;
            double last = Math.acos(crown / rim) * keep;
            int lx = 99, ly = 99, lz = 99;
            for (int i = 0; i <= 60; i++) {
                double a = last * i / 60;
                int x = (int) Math.round(Math.cos(t) * Math.cos(a) * rim), z = w.cz + (int) Math.round(Math.sin(t) * Math.cos(a) * rim), y = SPRING + (door ? 1 : 0) + (int) Math.round(rise * Math.sin(a));
                if (x == lx && y == ly && z == lz) continue;
                out.add(new Bit(x + o[0], y + o[1], z + o[2], Part.RIB));
                lx = x;
                ly = y;
                lz = z;
            }
            if (!full && (lx != fx || lz != fz)) out.add(new Bit(lx + o[0], ly + o[1] - 1, lz + o[2], Part.TIP));
        }
        // the crown still hangs where the ribs met, held up by two of them or by nothing
        if (whole < 2) return;
        int arm = Math.max(1, (int) Math.round(crown) - 1);
        for (int x = -arm; x <= arm; x++) for (int z = -arm; z <= arm; z++) if (x == 0 || z == 0) out.add(new Bit(x, up + high, w.cz + z, x == 0 && z == 0 ? Part.LAMP : Part.RIB));
        int c = (int) Math.ceil(crown) + 1;
        for (int x = -c; x <= c; x++)
            for (int z = -c; z <= c; z++) {
                double d = Math.hypot(x, z);
                if (Math.abs(d - crown) > 0.6 || Math.abs(x) == Math.abs(z) && StrayHallBuilder.hash(seed, x, 208, z) < 0.4) continue;
                out.add(new Bit(x, up + high, w.cz + z, Part.COURSE));
                if (StrayHallBuilder.hash(seed, x, 209, z) < 0.3) out.add(new Bit(x, up + high - 1, w.cz + z, Part.TIP));
            }
    }
}
