package io.github.rowena151.endoverhaul.terrain;

import java.util.concurrent.ConcurrentHashMap;

/**
 * A cache of a pure per-grid-cell result (perf pass, 2026-12-21): world gen asks for the same few cells for every block
 * of a chunk, from many threads at once under C2ME. Each thread first checks its own small direct-mapped table (no
 * locks, no shared writes), then a shared {@link ConcurrentHashMap} keyed by a well mixed cell key; a miss computes the
 * value outside any lock and publishes it with {@code putIfAbsent}, so two threads may both compute a cell but always
 * get the same answer (the value is a pure function of the cell). The shared map is cleared past {@code max} entries.
 *
 * <p>Replaces {@code map.computeIfAbsent(((long) a << 32) ^ b, ...)} with a {@code size()} check per call: that key's
 * {@link Long#hashCode} is {@code a ^ b}, so nearby cells collided into tree bins (each lookup walking a red-black tree
 * and reflecting on {@code Comparable}), {@code size()} summed the counter cells every call, and {@code computeIfAbsent}
 * held a bin lock while it computed. Pure: no Minecraft types.
 */
public final class CellCache<V> {
    /** Computes a cell's value; may return null (cached as such). */
    @FunctionalInterface
    public interface Maker<V> {
        V make(int a, int b);
    }

    private static final Object NULL = new Object();
    /** Front slots per thread (a power of two). */
    private static final int SLOTS = 64;

    private final ConcurrentHashMap<Long, Object> map = new ConcurrentHashMap<>();
    private final int max;
    private final Maker<V> maker;
    private final ThreadLocal<Front> front = ThreadLocal.withInitial(Front::new);

    private static final class Front {
        final long[] keys = new long[SLOTS];
        final Object[] vals = new Object[SLOTS];
    }

    public CellCache(int max, Maker<V> maker) {
        this.max = max;
        this.maker = maker;
    }

    /** A bijective 64-bit mix (splitmix64's finaliser), so distinct cells keep distinct keys. */
    static long key(int a, int b) {
        long z = ((long) a << 32) | (b & 0xFFFFFFFFL);
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    @SuppressWarnings("unchecked")
    public V get(int a, int b) {
        long k = key(a, b);
        Front f = front.get();
        int slot = (int) k & (SLOTS - 1);
        Object v = f.vals[slot];
        if (v == null || f.keys[slot] != k) {
            Long boxed = k;
            v = map.get(boxed);
            if (v == null) {
                V made = maker.make(a, b);
                v = made == null ? NULL : made;
                if (map.size() > max) map.clear();
                Object prev = map.putIfAbsent(boxed, v);
                if (prev != null) v = prev;
            }
            f.keys[slot] = k;
            f.vals[slot] = v;
        }
        return v == NULL ? null : (V) v;
    }
}
