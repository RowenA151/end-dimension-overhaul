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
        int m = in(x, h, z) ? vol[at(x, h, z)] : 0;
        return m == 0 ? null : MATS[m - 1];
    }

    /** Puts {@code m} there, or air for null; nothing outside the box. */
    void set(int x, int h, int z, Mat m) {
        if (in(x, h, z)) vol[at(x, h, z)] = (byte) (m == null ? 0 : m.ordinal() + 1);
    }

    /** Its blocks by chunk, standing with its middle at block (mx, mz) and its height 0 at y {@code base}. */
    Packed pack(int mx, int mz, int base) {
        Map<Long, int[]> out = new HashMap<>();
        Map<Long, Integer> sizes = new HashMap<>();
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++)
                for (int h = low; h <= high; h++) {
                    int m = vol[at(x, h, z)];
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
