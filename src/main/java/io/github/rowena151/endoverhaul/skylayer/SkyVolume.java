package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.skylayer.SkyShapes.Mat;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * A box of sky blocks round one place, for builds too tangled to write a column at a time: worked out whole, then
 * {@link #pack packed} so that each chunk takes only its own share. Pure, no Minecraft types; one thread fills it, any
 * number read what it packs to.
 */
final class SkyVolume {
    private static final Mat[] MATS = Mat.values();

    /** The box's half width, its lowest and highest height, and its full width. */
    private final int r, low, high, w;
    /** Material ordinal + 1 of every block, 0 for air. */
    private final byte[] vol;

    /** A box {@code r} blocks each way from its middle and from {@code low} to {@code high} (at most 256 tall). */
    SkyVolume(int r, int low, int high) {
        if (high - low > 255) throw new IllegalArgumentException("too tall to pack: " + (high - low));
        this.r = r;
        this.low = low;
        this.high = high;
        w = 2 * r + 1;
        vol = new byte[w * w * (high - low + 1)];
    }

    private boolean in(int x, int h, int z) {
        return Math.abs(x) <= r && Math.abs(z) <= r && h >= low && h <= high;
    }

    private int at(int x, int h, int z) {
        return ((x + r) * w + z + r) * (high - low + 1) + h - low;
    }

    /** What is at (x, z) from the middle and height {@code h}; null for air. */
    Mat get(int x, int h, int z) {
        int m = in(x, h, z) ? vol[at(x, h, z)] & 255 : 0;
        return m == 0 ? null : MATS[m - 1];
    }

    /** Puts {@code m} there, or air for null; nothing outside the box. */
    void set(int x, int h, int z, Mat m) {
        if (in(x, h, z)) vol[at(x, h, z)] = (byte) (m == null ? 0 : m.ordinal() + 1);
    }

    /** The cracked vault that faces along (dx, dz), whichever of the four ways is nearest. */
    static Mat cracked(double dx, double dz) {
        return Math.abs(dx) >= Math.abs(dz) ? dx > 0 ? Mat.CRACKED_VAULT_EAST : Mat.CRACKED_VAULT_WEST : dz > 0 ? Mat.CRACKED_VAULT_SOUTH : Mat.CRACKED_VAULT_NORTH;
    }

    /** Whether it is something kept there for whoever comes: nothing may stand on it. */
    static boolean kept(Mat m) {
        return m == Mat.URN || m == Mat.STAR_URN || m == Mat.RUIN_URN || m != null && m.living() || m == Mat.WYRM_EGG || m != null && m.name().contains("VAULT");
    }

    /** Takes away whatever hangs on by no face to what stands at (x, h, z). */
    void trim(int x, int h, int z) {
        int tall = high - low + 1, from = at(x, h, z);
        boolean[] held = new boolean[vol.length];
        int[] next = new int[vol.length];
        int n = 0;
        if (vol[from] != 0) {
            held[from] = true;
            next[n++] = from;
        }
        for (int k = 0; k < n; k++) {
            int i = next[k], up = i % tall, across = i / tall % w, along = i / tall / w;
            for (int side = 0; side < 6; side++) {
                if (side == 0 && up == 0 || side == 1 && up == tall - 1 || side == 2 && across == 0 || side == 3 && across == w - 1 || side == 4 && along == 0 || side == 5 && along == w - 1) continue;
                int step = side < 2 ? 1 : side < 4 ? tall : tall * w, j = side % 2 == 0 ? i - step : i + step;
                if (vol[j] == 0 || held[j]) continue;
                held[j] = true;
                next[n++] = j;
            }
        }
        for (int i = 0; i < vol.length; i++) if (!held[i]) vol[i] = 0;
    }

    /** How far a fight's floor should rise or sink at (x, z) from the middle. */
    @FunctionalInterface
    interface Lie {
        double at(int x, int z);
    }

    /**
     * Raises and sinks the open floor at height {@code floor} within {@code reach} of the middle by {@code lie}, at most
     * {@code most} blocks, once everything stands on it (Rowen's cyclic order, 2026-12-22: ground of its own). Only bare floor
     * with room to fight over it moves; it comes back level at whatever stands on it and at its edges, a block a step. What the
     * floor is laid in moves with it, over {@code under}.
     */
    void relief(int floor, double reach, int most, Mat under, Lie lie) {
        int q = Math.min(r, (int) Math.ceil(reach)), n = 2 * q + 3;
        boolean[] free = new boolean[n * n];
        int[] rise = new int[n * n];
        for (int x = -q; x <= q; x++)
            for (int z = -q; z <= q; z++) {
                double d = Math.hypot(x, z);
                boolean bare = d <= reach && d > 2.3 && get(x, floor, z) != null;
                for (int y = 1; y <= most + 3 && bare; y++) bare = get(x, floor + y, z) == null;
                // whoever opens a vault stands level with it
                for (int j = 0; j < 9 && bare; j++) bare = !(get(x + j / 3 - 1, floor + 1, z + j % 3 - 1) instanceof Mat m && m.name().contains("VAULT"));
                int i = (x + q + 1) * n + z + q + 1;
                free[i] = bare;
                if (bare) rise[i] = (int) Math.max(-most, Math.min(most, Math.round(lie.at(x, z))));
            }
        for (boolean eased = true; eased; ) {
            eased = false;
            for (int i = n; i < n * (n - 1); i++) {
                if (rise[i] == 0) continue;
                int up = Integer.signum(rise[i]), far = Math.abs(rise[i]);
                // a hollow keeps a lip of level floor along a wall or an edge
                for (int j : new int[] {i - 1, i + 1, i - n, i + n}) far = Math.min(far, free[j] && rise[j] * up >= 0 ? Math.abs(rise[j]) + 1 : up > 0 && !free[j] ? 1 : 0);
                if (far == Math.abs(rise[i])) continue;
                rise[i] = far * up;
                eased = true;
            }
        }
        for (int x = -q; x <= q; x++)
            for (int z = -q; z <= q; z++) {
                int h = rise[(x + q + 1) * n + z + q + 1];
                if (h == 0) continue;
                Mat top = get(x, floor, z);
                for (int y = Math.min(h, 0) - 2; y <= 0; y++) if (y > h) set(x, floor + y, z, null);
                for (int y = Math.min(h, 0) - 2; y < h; y++) {
                    Mat m = get(x, floor + y, z);
                    if (h > 0 && y >= 0 || m == null || m == Mat.VINE || m == Mat.VINE_RIPE || m == Mat.VINE_TIP) set(x, floor + y, z, under);
                }
                set(x, floor + h, z, top);
            }
    }

    /** Its blocks by chunk, standing with its middle at block (mx, mz) and its height 0 at y {@code base}. */
    Packed pack(int mx, int mz, int base) {
        Map<Long, int[]> out = new HashMap<>();
        Map<Long, Integer> sizes = new HashMap<>();
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                for (int h = low; h <= high; h++) {
                    int m = vol[at(x, h, z)] & 255;
                    if (m == 0) continue;
                    int wx = mx + x, wz = mz + z;
                    long k = key(wx >> 4, wz >> 4);
                    int n = sizes.merge(k, 1, Integer::sum);
                    int[] list = out.computeIfAbsent(k, q -> new int[256]);
                    if (n > list.length) out.put(k, list = Arrays.copyOf(list, list.length * 2));
                    list[n - 1] = wx & 15 | (wz & 15) << 4 | (h - low) << 8 | (m - 1) << 16;
                }
        out.replaceAll((k, list) -> Arrays.copyOf(list, sizes.get(k)));
        return new Packed(Map.copyOf(out), base + low);
    }

    private static long key(int cx, int cz) {
        return (long) cx << 32 ^ cz & 0xFFFFFFFFL;
    }

    /** A finished box: per chunk its blocks as x, z (4 bits each), y over {@code low} (8) and material. */
    record Packed(Map<Long, int[]> chunks, int low) {
        /** Writes what stands in the chunk at block (x0, z0). */
        void fill(int x0, int z0, SkyShapes.Sink sink) {
            int[] blocks = chunks.get(key(x0 >> 4, z0 >> 4));
            if (blocks == null) return;
            for (int v : blocks) sink.set(x0 + (v & 15), low + (v >> 8 & 255), z0 + (v >> 4 & 15), MATS[v >> 16]);
        }
    }
}
