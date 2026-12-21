package io.github.rowena151.endoverhaul.lattice;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * The registered {@link VerticalBiomeRule}s. The End's biome source asks them in its dimension JSON's {@code "vertical"}
 * order ({@link #pickInOrder}); {@link #pick} asks them in registration order. The first rule that claims a quart wins. Register
 * during mod construction (before any world loads), e.g. from a track's own registry class:
 * {@code VerticalBiomeRules.GLOBAL.register(VerticalBiomeRule.of("endoverhaul:weeping_grotto", EnumSet.of(Zone.WASTES), 10, 40, Grotto::inside))}.
 *
 * <p>Pure and thread safe: registration swaps an immutable list, and {@link #pick} reads one snapshot. No Minecraft types.
 */
public final class VerticalBiomeRules {
    /** The rules the End's biome source asks. */
    public static final VerticalBiomeRules GLOBAL = new VerticalBiomeRules();

    private volatile List<VerticalBiomeRule> rules = List.of();

    /** Adds a rule after every rule so far; a second rule with the same id replaces the first in place. */
    public synchronized void register(VerticalBiomeRule rule) {
        var next = new ArrayList<>(rules);
        for (int i = 0; i < next.size(); i++)
            if (next.get(i).id().equals(rule.id())) {
                next.set(i, rule);
                rules = List.copyOf(next);
                return;
            }
        next.add(rule);
        rules = List.copyOf(next);
    }

    /** Removes the rule with this id, if any (game tests clean up their test rule). */
    public synchronized void unregister(String id) {
        rules = rules.stream().filter(r -> !r.id().equals(id)).toList();
    }

    /** Every rule, in the order they are asked. */
    public List<VerticalBiomeRule> rules() {
        return rules;
    }

    /**
     * The id of the first rule, in the order {@code order} lists them (the dimension JSON's {@code "vertical"} list), that
     * claims End block (x, y, z) in a column of zone {@code host}, or null: the column's 2D biome stands. Ids no code
     * registered are skipped. This is what the End's biome source asks, so the data, not mod construction order, decides
     * which of two overlapping rules wins (cave biomes, then the Inverted Shelf, then the deep layer under everything).
     */
    public String pickInOrder(ClusterLattice lattice, EndZones.Zone host, int x, int y, int z, List<String> order) {
        List<VerticalBiomeRule> now = rules;
        for (String id : order) {
            VerticalBiomeRule r = null;
            for (VerticalBiomeRule q : now)
                if (q.id().equals(id)) {
                    r = q;
                    break;
                }
            if (r == null || y < r.minY() || y > r.maxY() || !r.hosts().contains(host)) continue;
            if (r.test(lattice, x, y, z)) return id;
        }
        return null;
    }

    /**
     * The id of the first rule that claims End block (x, y, z) in a column of zone {@code host}, among the rules
     * {@code present} accepts (the ids the world's biome source pairs with a biome), or null: the column's 2D biome stands.
     */
    public String pick(ClusterLattice lattice, EndZones.Zone host, int x, int y, int z, Predicate<String> present) {
        for (VerticalBiomeRule r : rules) {
            if (y < r.minY() || y > r.maxY() || !r.hosts().contains(host) || !present.test(r.id())) continue;
            if (r.test(lattice, x, y, z)) return r.id();
        }
        return null;
    }
}
