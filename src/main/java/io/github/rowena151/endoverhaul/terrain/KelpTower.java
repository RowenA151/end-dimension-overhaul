package io.github.rowena151.endoverhaul.terrain;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * A tall stalk of the Void Kelp Forest (Dec 23): it bends over the way the End's wind blows, as kelp does in a current,
 * blades stream off it on alternate sides with tendrils hanging from them, and a long ragged crown trails downwind at
 * its head. One tendril runs from over the crown, through a hole in it, to within a jump of the ground, clear of every
 * blade: by it one climbs onto the crown. Pure maths (no Minecraft types): the same roll gives the same stalk on any
 * world-gen thread.
 */
public final class KelpTower {
    /** A block of the stalk, a blade or the crown, from the foot's own column; y 1 is the first block over the ground. */
    public record At(int x, int y, int z) {}

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    /** How far over the hole in the crown the strand hangs from: a climber's head and shoulders, and a step. */
    private static final int HOOD = 3;

    public final int tall;
    /** The solid blocks, foot first. */
    public final Set<At> mat = new LinkedHashSet<>();
    /** Where a tendril hangs, by its top block, and how long it is. */
    public final Map<At, Integer> strands = new HashMap<>();
    /** The strand to climb by: its top block, over the crown; null on the rare stalk with no room for one. */
    public final At ladder;
    /** The farthest any of it reaches from the foot's column. */
    public final int minX, maxX, minZ, maxZ;

    public KelpTower(long roll, int tall, double wind) {
        this.tall = tall;
        SplittableRandom r = new SplittableRandom(roll);
        double dx = Math.cos(wind), dz = Math.sin(wind), far = 2 + tall * 0.09 + r.nextDouble(), sway = r.nextDouble() * Math.PI * 2;
        int[][] stalk = new int[tall + 1][2];
        for (int y = 1; y <= tall; y++) {
            double t = y / (double) tall, along = far * Math.pow(t, 1.5), side = 0.9 * t * Math.sin(t * 4.5 + sway);
            int x = (int) Math.round(along * dx - side * dz), z = (int) Math.round(along * dz + side * dx), px = stalk[y - 1][0], pz = stalk[y - 1][1];
            // each block touches the last by a face
            if (x != px && z != pz) mat.add(new At(x, y - 1, pz));
            if (x != px || z != pz) mat.add(new At(x, y - 1, z));
            mat.add(new At(x, y, z));
            stalk[y] = new int[] {x, z};
        }
        mat.removeIf(a -> a.y < 1);
        for (int k = 0; k < 4; k++) { // a swollen foot
            int high = r.nextInt(tall / 5 + 1);
            for (int y = 1; y <= high; y++) mat.add(new At(k == 0 ? 1 : k == 1 ? -1 : 0, y, k == 2 ? 1 : k == 3 ? -1 : 0));
        }
        // the blades, from a third of the way up, longest in the middle
        int hand = r.nextBoolean() ? 1 : -1;
        for (int y = tall * 3 / 10 + r.nextInt(2); y <= tall - 4; y += 3 + r.nextInt(2), hand = -hand) {
            double a = wind + hand * (0.5 + 0.5 * r.nextDouble()), long_ = 2.6 + 1.6 * Math.sin(Math.PI * y / tall) * r.nextDouble();
            blade(r, stalk[y], y, a, long_);
        }
        // the crown trails downwind of the stalk's head
        double a = 3 + tall * 0.03, b = 1.8 + tall * 0.025, lobe = r.nextDouble() * Math.PI * 2;
        int reach = (int) Math.ceil(a) + 2;
        Set<At> crown = new LinkedHashSet<>();
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) {
                double u = (x * dx + z * dz - 1.2) / a, v = (-x * dz + z * dx) / b, d = Math.hypot(u, v), edge = 0.9 + 0.16 * Math.sin(3 * Math.atan2(v, u) + lobe);
                if (d > edge) continue;
                int y = tall + (u > 0.55 ? 0 : 1); // its trailing end droops
                At at = new At(stalk[tall][0] + x, y, stalk[tall][1] + z);
                crown.add(at);
                if (d < 0.45) mat.add(new At(at.x, y + 1, at.z));
                if (d > 0.3 && r.nextDouble() < (d > edge - 0.35 ? 0.7 : 0.25)) hang(at, 2 + r.nextInt(Math.max(2, tall * 2 / 5)));
            }
        mat.addAll(crown);
        prune();
        crown.retainAll(mat);
        ladder = way(crown, stalk[tall]);
        if (ladder != null) strands.put(ladder, ladder.y - 1); // its tip at y 2, a jump off the ground
        int x0 = 0, x1 = 0, z0 = 0, z1 = 0;
        for (At m : mat) {
            x0 = Math.min(x0, m.x);
            x1 = Math.max(x1, m.x);
            z0 = Math.min(z0, m.z);
            z1 = Math.max(z1, m.z);
        }
        minX = x0;
        maxX = x1;
        minZ = z0;
        maxZ = z1;
    }

    /**
     * Opens the way up, as near the stalk as there is one: a hole through the crown with nothing under it, and over it a
     * frond that curls out of the crown, for the climbing strand to hang from high enough that one steps off it onto the
     * crown. Returns the strand's top block, or null.
     */
    private At way(Set<At> crown, int[] head) {
        List<At> near = new ArrayList<>(crown);
        near.sort(Comparator.comparingDouble(c -> Math.hypot(c.x - head[0], c.z - head[1])));
        for (At c : near) {
            if (mat.stream().anyMatch(m -> m.x == c.x && m.z == c.z && m.y != c.y)) continue;
            At from = null, off = null;
            for (int[] d : SIDES) {
                At n = new At(c.x + d[0], c.y, c.z + d[1]);
                if (!mat.contains(n)) continue;
                boolean open = !mat.contains(new At(n.x, n.y + 1, n.z)) && !mat.contains(new At(n.x, n.y + 2, n.z));
                if (open && off == null) off = n; // here one steps off
                else if (from == null || !open) from = n; // here the frond rises, out of the thick of it if it can
            }
            if (from == null || off == null) continue;
            Set<At> before = new LinkedHashSet<>(mat);
            Map<At, Integer> hung = new HashMap<>(strands);
            mat.remove(c);
            prune();
            if (mat.size() < before.size() - 1) { // the hole would cut a piece of the crown off
                mat.addAll(before);
                strands.putAll(hung);
                continue;
            }
            for (int up = 1; up <= HOOD; up++) mat.add(new At(from.x, c.y + up, from.z));
            mat.add(new At(c.x, c.y + HOOD, c.z));
            strands.remove(new At(c.x, c.y - 1, c.z));
            return new At(c.x, c.y + HOOD - 1, c.z);
        }
        return null;
    }

    /** Drops what the rounding left loose: everything not joined to the foot by faces, and the tendrils on it. */
    private void prune() {
        Set<At> held = new HashSet<>();
        ArrayDeque<At> todo = new ArrayDeque<>();
        todo.add(new At(0, 1, 0));
        while (!todo.isEmpty()) {
            At a = todo.poll();
            if (!mat.contains(a) || !held.add(a)) continue;
            todo.add(new At(a.x + 1, a.y, a.z));
            todo.add(new At(a.x - 1, a.y, a.z));
            todo.add(new At(a.x, a.y + 1, a.z));
            todo.add(new At(a.x, a.y - 1, a.z));
            todo.add(new At(a.x, a.y, a.z + 1));
            todo.add(new At(a.x, a.y, a.z - 1));
        }
        mat.retainAll(held);
        strands.keySet().removeIf(s -> !mat.contains(new At(s.x, s.y + 1, s.z)));
    }

    private void blade(SplittableRandom r, int[] from, int y, double way, double length) {
        double dx = Math.cos(way), dz = Math.sin(way);
        int reach = (int) Math.ceil(length) + 1;
        for (int x = -reach; x <= reach; x++)
            for (int z = -reach; z <= reach; z++) {
                double u = x * dx + z * dz, v = Math.abs(-x * dz + z * dx);
                if (u < -0.3 || u > length || v > 0.55 + 0.75 * Math.sin(Math.PI * u / length)) continue;
                At at = new At(from[0] + x, y, from[1] + z);
                mat.add(at);
                if (r.nextDouble() < 0.6) hang(at, 1 + r.nextInt(5));
            }
    }

    private void hang(At from, int length) {
        strands.put(new At(from.x, from.y - 1, from.z), length);
    }
}
