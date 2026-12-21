package io.github.rowena151.endoverhaul.lattice;

import java.util.Set;

/**
 * A biome chosen by height inside or under a host biome (a cave biome, the deep layer), like vanilla's Lush Caves:
 * the End's biome source ({@code worldgen/ClusterBiomeSource}) asks the registered rules ({@link VerticalBiomeRules})
 * for every quart (4x4x4 block cell) before it falls back to the 2D biome of the column.
 *
 * <p>Pure and thread safe: no Minecraft types, no live state, no level. C2ME calls it from many world-gen threads at
 * once, so {@link #test} may only read its arguments, immutable fields and config values; any cache must be per thread.
 * The same (seed, position) must always give the same answer.
 *
 * <p>A rule only matters where the End's dimension JSON ({@code data/minecraft/dimension/the_end.json}, the biome
 * source's {@code "vertical"} list) pairs its {@link #id} with a biome: registering a rule alone changes no world.
 */
public interface VerticalBiomeRule {
    /** The rule's id, as the dimension JSON's {@code "vertical"} list names it, e.g. {@code "endoverhaul:weeping_grotto"}. */
    String id();

    /** The 2D zones (surface biomes) this rule may replace below or inside; outside them it is never asked. */
    Set<EndZones.Zone> hosts();

    /** Lowest block y the rule may claim (inclusive). Read each call, so it may come from a config value. */
    int minY();

    /** Highest block y the rule may claim (inclusive). */
    int maxY();

    /**
     * Whether the quart centred on End block (x, y, z) belongs to this rule's biome. Only asked when the column's zone
     * is one of {@link #hosts} and {@code minY() <= y <= maxY()}. Pure: same lattice (seed) and position, same answer.
     */
    boolean test(ClusterLattice lattice, int x, int y, int z);

    /** A rule from its parts: a fixed band, and a predicate. */
    static VerticalBiomeRule of(String id, Set<EndZones.Zone> hosts, int minY, int maxY, Where where) {
        Set<EndZones.Zone> h = Set.copyOf(hosts);
        return new VerticalBiomeRule() {
            @Override public String id() { return id; }
            @Override public Set<EndZones.Zone> hosts() { return h; }
            @Override public int minY() { return minY; }
            @Override public int maxY() { return maxY; }
            @Override public boolean test(ClusterLattice lattice, int x, int y, int z) { return where.test(lattice, x, y, z); }
            @Override public String toString() { return "VerticalBiomeRule[" + id + "]"; }
        };
    }

    /** A pure per-position predicate (see {@link #test}). */
    @FunctionalInterface
    interface Where {
        boolean test(ClusterLattice lattice, int x, int y, int z);
    }
}
