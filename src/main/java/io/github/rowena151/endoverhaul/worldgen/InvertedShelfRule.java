package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.InvertedShelfConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRule;
import io.github.rowena151.endoverhaul.terrain.InvertedShelf;
import java.util.EnumSet;
import java.util.Set;

/**
 * The Inverted Shelf as a vertical, cave-like biome (change plan 2026-12-20, docs/21): it no longer takes its own patches
 * on the map. Where the (unchanged, pure) Inverted Shelf placement noise says a hanging range grows, the biome is the band
 * under the island, from just below where the hanging rock meets the island down to {@code invertedShelf.biomeFloor};
 * the island's top keeps its own biome (Wastes, Fen, Obsidian...). Pure and thread safe: the per-thread cache holds the
 * last few columns' answers only.
 */
public final class InvertedShelfRule implements VerticalBiomeRule {
    public static final String ID = "endoverhaul:inverted_shelf";
    private static final Set<EndZones.Zone> HOSTS = Set.copyOf(EnumSet.of(EndZones.Zone.WASTES, EndZones.Zone.SHELF, EndZones.Zone.DEEP,
            EndZones.Zone.RIBBON, EndZones.Zone.OBSIDIAN, EndZones.Zone.MUSHROOM, EndZones.Zone.FEN));

    /** The last columns asked on this thread: key (seed, x, z) to the highest y the biome claims there (or MIN_VALUE). */
    private static final class Cache {
        final long[] seeds = new long[16];
        final int[] xs = new int[16], zs = new int[16], tops = new int[16];
        final boolean[] used = new boolean[16];
        int next;
        final InvertedShelf.Column col = new InvertedShelf.Column();
    }

    private static final ThreadLocal<Cache> CACHE = ThreadLocal.withInitial(Cache::new);

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Set<EndZones.Zone> hosts() {
        return HOSTS;
    }

    @Override
    public int minY() {
        return InvertedShelfConfig.biomeFloor();
    }

    @Override
    public int maxY() {
        return 160;
    }

    @Override
    public boolean test(ClusterLattice lattice, int x, int y, int z) {
        return y <= top(lattice, x, z);
    }

    /** The highest block y the biome claims in End column (x, z): under a hanging range, below the island; MIN_VALUE where none hangs. */
    public static int top(ClusterLattice lattice, int x, int z) {
        Cache c = CACHE.get();
        long seed = lattice.seed();
        for (int i = 0; i < 16; i++)
            if (c.used[i] && c.xs[i] == x && c.zs[i] == z && c.seeds[i] == seed) return c.tops[i];
        int top = Integer.MIN_VALUE;
        if (EndBiomes.invertedDepth(lattice, x, z) > 0) {
            TallTerrainDensity.hangingColumn(lattice, x, z, c.col);
            if (c.col.any()) top = (int) Math.floor(c.col.top - InvertedShelfConfig.shape().reachUp()) - InvertedShelfConfig.biomeBelowIsland();
        }
        int i = c.next;
        c.next = (i + 1) & 15;
        c.used[i] = true;
        c.seeds[i] = seed;
        c.xs[i] = x;
        c.zs[i] = z;
        c.tops[i] = top;
        return top;
    }
}
