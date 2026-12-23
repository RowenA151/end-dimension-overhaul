package io.github.rowena151.endoverhaul.terrain;

import java.util.ArrayDeque;
import java.util.SplittableRandom;

/**
 * A wave of ground that melted, broke and froze (the Obsidian Wastes): a crest that rises out of the ground at one end, curls over with its
 * lip in the air, hollow underneath, and is broken off at the other end, where the curl shows from the side. Its back is the stone it was, burnt at the crest; its inside is glass. Pure maths in blocks from the middle of its foot; it never reaches
 * farther than {@link #REACH} sideways, so it stays inside one chunk.
 *
 * @param half   half its length along the crest
 * @param radius radius of the curl in the middle; it stands about twice that high
 * @param way    the way it breaks, radians
 */
public record GlassWave(double half, double radius, double way) {
    /** Farthest a block of it may lie from its middle along x or z. */
    public static final int REACH = 7;

    public enum Part { NONE, /** the back, still stone */ STONE, /** the back where it curls over */ BURNT, GLASS, /** the lip, and the back of the hollow near the ground: what cooled last */ HOT, /** the glassy floor of the hollow */ FLOOR }

    public static GlassWave roll(long seed, double way, double minHeight, double maxHeight) {
        SplittableRandom r = new SplittableRandom(seed);
        double height = minHeight + (maxHeight - minHeight) * r.nextDouble();
        return new GlassWave(5 + r.nextDouble(), height / 2, way + (r.nextDouble() - 0.5) * 0.6);
    }

    /** Highest block a wave of this radius may have. */
    public int top() {
        return (int) Math.ceil(2 * radius + 1);
    }

    /**
     * The whole wave, by [dx + REACH][h][dz + REACH]: every block of it that hangs together, face to face, with what stands on
     * the ground. The curl's edge would otherwise leave a few blocks joined by a corner only.
     */
    public Part[][][] shape() {
        int n = 2 * REACH + 1, tall = top() + 1;
        Part[][][] out = new Part[n][tall][n];
        for (Part[][] a : out) for (Part[] b : a) java.util.Arrays.fill(b, Part.NONE);
        ArrayDeque<int[]> next = new ArrayDeque<>();
        for (int x = 0; x < n; x++)
            for (int z = 0; z < n; z++) {
                out[x][0][z] = at(x - REACH, 0, z - REACH);
                grow(out, next, x, 1, z);
            }
        while (!next.isEmpty()) {
            int[] b = next.poll();
            grow(out, next, b[0] + 1, b[1], b[2]);
            grow(out, next, b[0] - 1, b[1], b[2]);
            grow(out, next, b[0], b[1] + 1, b[2]);
            grow(out, next, b[0], b[1] - 1, b[2]);
            grow(out, next, b[0], b[1], b[2] + 1);
            grow(out, next, b[0], b[1], b[2] - 1);
        }
        return out;
    }

    private void grow(Part[][][] out, ArrayDeque<int[]> next, int x, int h, int z) {
        if (x < 0 || z < 0 || h < 1 || x >= out.length || z >= out.length || h >= out[0].length || out[x][h][z] != Part.NONE) return;
        Part p = at(x - REACH, h, z - REACH);
        if (p == Part.NONE) return;
        out[x][h][z] = p;
        next.add(new int[] {x, h, z});
    }

    /** What the block {@code h} over the ground's top block (1: standing on it) at (dx, dz) from the middle is. */
    private Part at(int dx, int h, int dz) {
        if (Math.abs(dx) > REACH || Math.abs(dz) > REACH || h < 0) return Part.NONE;
        double c = Math.cos(way), s = Math.sin(way), u = -dx * s + dz * c, v = dx * c + dz * s;
        if (Math.abs(u) >= half) return Part.NONE;
        double r = radius * Math.min(1, Math.sqrt((u + half) / (1.3 * half)));
        if (u > half - 1.2 && (h + Math.floorMod(dx * 3 + dz * 5, 3)) % 3 == 0) return Part.NONE; // the break is ragged
        double up = h - r, d = Math.hypot(v, up);
        if (h == 0) return Math.abs(v) <= r ? Part.FLOOR : Part.NONE;
        // the back of the wave slopes down to the ground behind it
        if (v < 0 && up <= 0 && d > r) return v > -(r + 1 - 1.8 * up / Math.max(1, r)) ? Part.STONE : Part.NONE;
        if (Math.abs(d - r) > 0.9) return Part.NONE;
        if (v > 0 && up < r * 0.3 && r >= 2) return Part.NONE; // open: the lip never came down
        boolean lip = v > 0 && up < r * 0.62 && r >= 2, root = v < 0 && up < -r * 0.45 && d < r;
        if (lip || root) return Part.HOT;
        return d <= r ? Part.GLASS : up > r * 0.55 ? Part.BURNT : Part.STONE;
    }
}
