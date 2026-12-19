package io.github.rowena151.endoverhaul.lattice;

/**
 * Keys for the lattice's per-cell caches. A packed (i, j) cell key hashes as {@code i ^ j} under {@link Long#hashCode},
 * so every cell on a diagonal (and many more) lands in one hash bin: the caches' maps turned into trees, larger and
 * slower. {@link #spread} mixes the packed key with MurmurHash3's 64-bit finaliser, a bijection, so two cells still
 * never share a key while their hashes scatter.
 */
public final class CacheKeys {
    private CacheKeys() {}

    /** The cache key of cell (i, j): unique per cell, well spread under {@link Long#hashCode}. */
    public static long of(int i, int j) {
        return spread(((long) i << 32) | (j & 0xFFFFFFFFL));
    }

    /** MurmurHash3's fmix64: a bijection on longs, so distinct keys stay distinct. */
    public static long spread(long k) {
        k ^= k >>> 33;
        k *= 0xff51afd7ed558ccdL;
        k ^= k >>> 33;
        k *= 0xc4ceb9fe1a85ec53L;
        k ^= k >>> 33;
        return k;
    }
}
