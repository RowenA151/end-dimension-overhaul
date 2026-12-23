package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Which glowing blocks of one section shine for the others ({@link SharedLamps}). Free of Minecraft types so it unit tests.
 * Always the same for the same blocks, whatever order they come in.
 */
public final class LampPick {
    private LampPick() {}

    /** A block's place. */
    public record Spot(int x, int y, int z) implements Comparable<Spot> {
        @Override
        public int compareTo(Spot o) {
            return x != o.x ? Integer.compare(x, o.x) : y != o.y ? Integer.compare(y, o.y) : Integer.compare(z, o.z);
        }

        int far(Spot o) {
            return Math.max(Math.abs(x - o.x), Math.max(Math.abs(y - o.y), Math.abs(z - o.z)));
        }

        int steps(Spot o) {
            return Math.abs(x - o.x) + Math.abs(y - o.y) + Math.abs(z - o.z);
        }
    }

    /** What stands at a place: nothing, ground light shows on, rock so dark that it hardly shows, or a block that may be a lamp. */
    public static final byte OPEN = 0, GROUND = 1, DARK = 2, LAMP = 3;

    /** How far round its section a lamp's light is followed, in blocks: about as far as the packs let crying obsidian shine. */
    public static final int REACH = 11;
    /** Edge of the box {@link #light} looks at: a section and the reach on both sides. */
    public static final int EDGE = 16 + 2 * REACH;
    private static final double END = 11.25;
    /** Ground lit less than this by a whole section (a lamp straight over it at nine blocks gives as much) needs none of it. */
    private static final double FAINT = 0.3;
    /** Ground that has lost all its light counts as having this share left, so that it doesn't outweigh everything else. */
    private static final double LEFT = 0.05;
    /** More crying obsidian than this in a section (a build; the land has at most some hundreds) is thinned out evenly first, to stay quick. */
    static final int MOST = 400;
    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    public static int at(int x, int y, int z) {
        return (x * EDGE + y) * EDGE + z;
    }

    /** What one lamp gives the ground: faces, how much with the blocks round it shining, and how much with them only standing there. */
    private record Beam(int lamp, int[] face, float[] all, float[] alone) {}

    private record Gain(int beam, double worth) implements Comparable<Gain> {
        @Override
        public int compareTo(Gain o) {
            return worth != o.worth ? Double.compare(o.worth, worth) : Integer.compare(beam, o.beam);
        }
    }

    /**
     * Which {@link #LAMP}s of the section in the middle of {@code box} should shine, so that every bit of ground keeps as much
     * as it can of the light it would have from them all: whichever gives most to ground that has lost most is next, until the
     * next would give less than {@code least}. The best one always shines if it lights anything, so a room of obsidian doesn't
     * go dark. Light on {@link #DARK} rock counts {@code dark} of that on ground. Returns places in the box ({@link #at}).
     */
    public static Set<Integer> light(byte[] box, double least, double dark) {
        List<double[]> lamps = new ArrayList<>();
        for (int x = REACH; x < REACH + 16; x++) for (int y = REACH; y < REACH + 16; y++) for (int z = REACH; z < REACH + 16; z++) {
            if (box[at(x, y, z)] != LAMP) continue;
            int open = 0, dx = 0, dy = 0, dz = 0;
            for (int[] d : SIDES) if (box[at(x + d[0], y + d[1], z + d[2])] == OPEN) {
                open++;
                dx += d[0];
                dy += d[1];
                dz += d[2];
            }
            // the packs put a lamp at the middle of the sides that show: one set flush in the ground shines from its top
            if (open > 0) lamps.add(new double[] {x + 0.5 + 0.495 * dx / open, y + 0.5 + 0.495 * dy / open, z + 0.5 + 0.495 * dz / open, at(x, y, z)});
        }
        if (lamps.isEmpty()) return Set.of();
        if (lamps.size() > MOST) {
            List<double[]> some = new ArrayList<>();
            for (int i = 0; i < MOST; i++) some.add(lamps.get((int) ((long) i * lamps.size() / MOST)));
            lamps = some;
        }
        int faces = 0;
        int[] face = new int[1024]; // place * 6 + side
        for (int x = 1; x < EDGE - 1; x++) for (int y = 1; y < EDGE - 1; y++) for (int z = 1; z < EDGE - 1; z++) {
            byte is = box[at(x, y, z)];
            if (is != GROUND && (is != DARK || dark <= 0)) continue;
            for (int i = 0; i < 6; i++) {
                if (box[at(x + SIDES[i][0], y + SIDES[i][1], z + SIDES[i][2])] != OPEN) continue;
                if (faces == face.length) face = Arrays.copyOf(face, faces * 2);
                face[faces++] = at(x, y, z) * 6 + i;
            }
        }
        double[] whole = new double[faces], now = new double[faces];
        List<Beam> beams = new ArrayList<>();
        int[] hit = new int[faces];
        float[] all = new float[faces], alone = new float[faces];
        for (double[] lamp : lamps) {
            int hits = 0;
            for (int f = 0; f < faces; f++) {
                int place = face[f] / 6;
                int[] side = SIDES[face[f] % 6];
                double x = place / EDGE / EDGE + 0.5 + 0.55 * side[0], y = place / EDGE % EDGE + 0.5 + 0.55 * side[1], z = place % EDGE + 0.5 + 0.55 * side[2];
                double dx = lamp[0] - x, dy = lamp[1] - y, dz = lamp[2] - z, up = dx * side[0] + dy * side[1] + dz * side[2];
                if (up <= 0) continue;
                double r = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (r >= REACH || up <= 0.02 * r) continue;
                byte way = way(box, x, y, z, dx, dy, dz, r, (int) lamp[3]);
                if (way == GROUND) continue;
                double far = r / END, t = Math.min((1 - far) / 0.35, 1);
                float light = (float) (up / r * Math.sqrt(1 - far) / (far * far + 0.01) * t * t * (3 - 2 * t));
                whole[f] += light;
                hit[hits] = f;
                all[hits] = light;
                alone[hits++] = way == OPEN ? light : 0;
            }
            if (hits > 0) beams.add(new Beam((int) lamp[3], Arrays.copyOf(hit, hits), Arrays.copyOf(all, hits), Arrays.copyOf(alone, hits)));
        }
        double[] weight = new double[faces];
        for (int f = 0; f < faces; f++) weight[f] = whole[f] <= FAINT ? 0 : Math.sqrt(whole[f]) * (box[face[f] / 6] == DARK ? dark : 1);
        Set<Integer> lit = new HashSet<>();
        PriorityQueue<Gain> next = new PriorityQueue<>();
        for (int i = 0; i < beams.size(); i++) next.add(new Gain(i, worth(beams.get(i), whole, now, weight)));
        while (!next.isEmpty()) {
            Gain best = next.poll();
            Beam beam = beams.get(best.beam);
            double worth = worth(beam, whole, now, weight);
            if (worth < least && !(lit.isEmpty() && worth > 0)) continue;
            if (worth < best.worth) { // others lit its ground meanwhile
                next.add(new Gain(best.beam, worth));
                continue;
            }
            lit.add(beam.lamp);
            for (int i = 0; i < beam.face.length; i++) now[beam.face[i]] += beam.alone[i];
        }
        return lit;
    }

    private static double worth(Beam beam, double[] whole, double[] now, double[] weight) {
        double sum = 0;
        for (int i = 0; i < beam.face.length; i++) {
            int f = beam.face[i];
            if (weight[f] > 0 && beam.alone[i] > 0) sum += weight[f] * Math.log(((now[f] + beam.alone[i]) / whole[f] + LEFT) / (now[f] / whole[f] + LEFT));
        }
        return sum;
    }

    /** What a line meets on its way to the lamp {@code own}: nothing, only other lamps, or ({@link #GROUND}) something that always stops light. */
    private static byte way(byte[] box, double x, double y, double z, double dx, double dy, double dz, double r, int own) {
        int steps = (int) (r * 4) + 1;
        byte met = OPEN;
        for (int k = 1; k < steps; k++) {
            double t = (double) k / steps;
            int at = at((int) (x + dx * t), (int) (y + dy * t), (int) (z + dz * t));
            if (at == own || box[at] == OPEN) continue;
            if (box[at] != LAMP) return GROUND;
            met = LAMP;
        }
        return met;
    }

    /** How many without a lamp one at {@code at} would serve; the most first, and of those a glowing block before empty air. */
    private record Reach(Spot at, int many, boolean glows) implements Comparable<Reach> {
        @Override
        public int compareTo(Reach o) {
            return many != o.many ? o.many - many : glows != o.glows ? glows ? -1 : 1 : at.compareTo(o.at);
        }
    }

    /**
     * Shares lamps among glowing blocks of one kind, {@code open} giving the open sides of each (a bit a side, down up north
     * south west east): every block to the place whose lamp it uses, itself, another beside it or an open place between them
     * ({@code air}); corners too, as far as Iris can tell a pack. Two share a block's only when open to a common side or
     * touching, and that of an open place only with a side open towards it, else one could light a cave and the other
     * the ground above it.
     */
    public static Map<Spot, Spot> share(Map<Spot, Integer> open, Predicate<Spot> air) {
        Map<Spot, List<Spot>> serves = new HashMap<>();
        Map<Spot, Boolean> empty = new HashMap<>();
        int blocks = 0;
        for (Spot p : open.keySet()) {
            int mine = open.get(p);
            if (mine == 0) continue; // walled in, it would light nothing
            blocks++;
            for (int i = 0; i < 27; i++) {
                int dx = i % 3 - 1, dy = i / 3 % 3 - 1, dz = i / 9 - 1;
                Spot q = new Spot(p.x + dx, p.y + dy, p.z + dz);
                Integer its = open.get(q);
                boolean may = its != null ? its != 0 && (q.equals(p) || (its & mine) != 0 || p.steps(q) == 1) : (mine & towards(dx, dy, dz)) != 0 && empty.computeIfAbsent(q, air::test);
                if (may) serves.computeIfAbsent(q, k -> new ArrayList<>()).add(p);
            }
        }
        // whichever reaches the most that still have none becomes the next lamp
        Map<Spot, Spot> lamp = new HashMap<>();
        PriorityQueue<Reach> next = new PriorityQueue<>();
        serves.forEach((q, its) -> next.add(new Reach(q, its.size(), open.containsKey(q))));
        while (lamp.size() < blocks) {
            Reach r = next.poll();
            int now = 0;
            for (Spot p : serves.get(r.at)) if (!lamp.containsKey(p)) now++;
            if (now == 0) continue;
            if (now < r.many) { // others took some of them meanwhile
                next.add(new Reach(r.at, now, r.glows));
                continue;
            }
            if (r.glows) lamp.put(r.at, r.at); // it may have used another's until now; a lamp uses its own
            for (Spot p : serves.get(r.at)) lamp.putIfAbsent(p, r.at);
        }
        return lamp;
    }

    /**
     * Gathers the lamps of a sheet of glowing blocks into fewer, stronger ones: each lamp kept, and how many it stands for,
     * itself among them. The others need no lamp. {@code lamp} is what {@link #share} gave. A lamp takes over others within
     * {@code reach} blocks, at most {@code most} in all, that shine out of a common side, so light under a cap stays under it.
     */
    public static Map<Spot, Integer> gather(Map<Spot, Spot> lamp, Map<Spot, Integer> open, int reach, int most) {
        Map<Spot, Integer> sides = new HashMap<>();
        lamp.forEach((p, l) -> sides.merge(l, open.get(p), (a, b) -> a | b));
        Map<Spot, List<Spot>> takes = new HashMap<>();
        PriorityQueue<Reach> next = new PriorityQueue<>();
        for (Spot q : sides.keySet()) {
            List<Spot> its = new ArrayList<>();
            for (int dx = -reach; dx <= reach; dx++) for (int dy = -reach; dy <= reach; dy++) for (int dz = -reach; dz <= reach; dz++) {
                Spot p = new Spot(q.x + dx, q.y + dy, q.z + dz);
                if (!p.equals(q) && (sides.getOrDefault(p, 0) & sides.get(q)) != 0) its.add(p);
            }
            its.sort(java.util.Comparator.comparingInt(q::steps).thenComparing(java.util.Comparator.naturalOrder()));
            takes.put(q, its);
            next.add(new Reach(q, Math.min(most, its.size() + 1), true));
        }
        Map<Spot, Integer> kept = new HashMap<>();
        Set<Spot> done = new HashSet<>();
        while (!next.isEmpty()) {
            Reach r = next.poll();
            if (done.contains(r.at)) continue;
            List<Spot> left = takes.get(r.at).stream().filter(p -> !done.contains(p)).limit(most - 1).toList();
            if (left.size() + 1 < r.many) { // others took some of them meanwhile
                next.add(new Reach(r.at, left.size() + 1, true));
                continue;
            }
            done.add(r.at);
            done.addAll(left);
            kept.put(r.at, left.size() + 1);
        }
        return kept;
    }

    /** The strongest light a gathered lamp is told. The packs know up to 20, but at that a cap's step beside the lamp stood out white. */
    private static final int STRONGEST = 18;

    /**
     * The block light under which one lamp shines as strongly as {@code many} of light {@code light}, at most {@link #STRONGEST}: there a lamp's light on what is near it grows with the fourth power of it.
     */
    public static int asOne(int light, int many) {
        return (int) Math.min(STRONGEST, Math.round(light * Math.pow(many, 0.25)));
    }

    /** As many of light {@code light} as one lamp can stand for ({@link #asOne}). */
    public static int most(int light) {
        return Math.max(1, (int) Math.pow((double) STRONGEST / light, 4));
    }

    private static int towards(int dx, int dy, int dz) {
        return (dy < 0 ? 1 : dy > 0 ? 2 : 0) | (dz < 0 ? 4 : dz > 0 ? 8 : 0) | (dx < 0 ? 16 : dx > 0 ? 32 : 0);
    }
}
