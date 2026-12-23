package io.github.rowena151.endoverhaul.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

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

    /** What light meets on its way: nothing, ground it shows on, or rock so dark that it hardly shows. */
    public enum Way { OPEN, GROUND, DARK }

    @FunctionalInterface
    public interface Around {
        Way at(int x, int y, int z);
    }

    private static final int RAYS = 40;
    /** How far the light is followed, and where it ends, in blocks. */
    private static final int REACH = 10;
    private static final double END = 11.25;
    private static final double[][] RAY = new double[RAYS][];
    private static final double[] SEEN = new double[REACH + 1];

    static {
        double turn = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < RAYS; i++) { // spread evenly over the ball
            double y = 1 - (2 * i + 1) / (double) RAYS, r = Math.sqrt(1 - y * y);
            RAY[i] = new double[] {r * Math.cos(turn * i), y, r * Math.sin(turn * i)};
        }
        for (int k = 1; k <= REACH; k++) {
            double x = k / END, t = Math.min((1 - x) / 0.35, 1);
            SEEN[k] = x * x / (x * x + 0.01) * Math.sqrt(1 - x) * t * t * (3 - 2 * t);
        }
    }

    /** How much of a lamp's light at {@code lamp} is seen on the ground round it, 0 to 1; dark rock shows {@code dark} of what ground does. */
    public static double seen(Spot lamp, double dark, Around around) {
        double sum = 0;
        for (double[] ray : RAY) {
            boolean open = false;
            for (int k = 1; k <= REACH; k++) {
                int x = (int) Math.floor(lamp.x + 0.5 + ray[0] * k), y = (int) Math.floor(lamp.y + 0.5 + ray[1] * k), z = (int) Math.floor(lamp.z + 0.5 + ray[2] * k);
                if (x == lamp.x && y == lamp.y && z == lamp.z) continue;
                Way way = around.at(x, y, z);
                if (way != Way.OPEN) {
                    if (open) sum += way == Way.DARK ? dark * SEEN[k] : SEEN[k];
                    break;
                }
                open = true;
            }
        }
        return sum / RAYS;
    }

    /** Of blocks that light {@code seen} much, those to keep as lamps: at most the best {@code most} within {@code near} blocks of each. */
    public static Set<Spot> best(Map<Spot, Double> seen, double least, int most, double near) {
        Set<Spot> kept = new HashSet<>();
        for (var a : seen.entrySet()) {
            if (a.getValue() < least) continue;
            int better = 0;
            for (var b : seen.entrySet()) {
                Spot p = a.getKey(), q = b.getKey();
                int dx = p.x - q.x, dy = p.y - q.y, dz = p.z - q.z;
                if (dx * dx + dy * dy + dz * dz > near * near || p.equals(q)) continue;
                int by = Double.compare(b.getValue(), a.getValue());
                if ((by > 0 || by == 0 && q.compareTo(p) < 0) && ++better >= most) break;
            }
            if (better < most) kept.add(a.getKey());
        }
        return kept;
    }

    /** How many without a lamp one at {@code at} would serve; the most first. */
    private record Reach(Spot at, int many) implements Comparable<Reach> {
        @Override
        public int compareTo(Reach o) {
            return many != o.many ? o.many - many : at.compareTo(o.at);
        }
    }

    /**
     * Shares lamps among glowing blocks of one kind, {@code open} giving the open sides of each (a bit a side): every block to
     * the block whose lamp it uses, itself or one beside it (corners too, as far as Iris can tell a pack). Two share only when
     * open to a common side or touching, else one could light a cave and the other the ground above it.
     */
    public static Map<Spot, Spot> share(Map<Spot, Integer> open) {
        Map<Spot, List<Spot>> beside = new HashMap<>();
        for (Spot p : open.keySet()) {
            if (open.get(p) == 0) continue; // walled in, it would light nothing
            List<Spot> with = new ArrayList<>();
            for (int i = 0; i < 27; i++) {
                Spot q = new Spot(p.x + i % 3 - 1, p.y + i / 3 % 3 - 1, p.z + i / 9 - 1);
                Integer its = open.get(q);
                if (its != null && its != 0 && !q.equals(p) && ((its & open.get(p)) != 0 || p.steps(q) == 1)) with.add(q);
            }
            beside.put(p, with);
        }
        // whoever reaches the most that still have none becomes the next lamp
        Map<Spot, Spot> lamp = new HashMap<>();
        PriorityQueue<Reach> next = new PriorityQueue<>();
        beside.forEach((p, with) -> next.add(new Reach(p, with.size() + 1)));
        while (lamp.size() < beside.size()) {
            Reach r = next.poll();
            int now = lamp.containsKey(r.at) ? 0 : 1;
            for (Spot q : beside.get(r.at)) if (!lamp.containsKey(q)) now++;
            if (now == 0) continue;
            if (now < r.many) { // others took some of them meanwhile
                next.add(new Reach(r.at, now));
                continue;
            }
            lamp.put(r.at, r.at); // it may have used another's until now; a lamp uses its own
            for (Spot q : beside.get(r.at)) lamp.putIfAbsent(q, r.at);
        }
        return lamp;
    }
}
