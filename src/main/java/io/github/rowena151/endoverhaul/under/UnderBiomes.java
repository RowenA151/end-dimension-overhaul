package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRule;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRules;
import java.util.EnumSet;
import java.util.Set;

/**
 * The underground's biomes chosen by height (docs/21), registered in this order (the first rule that claims a quart
 * wins, so the cave biomes go before the deep layer that lies under everything): {@code endoverhaul:deep_shelf} under
 * every surface biome from {@code deepLayer.biomeBottom} to {@code deepLayer.biomeTop}.
 */
public final class UnderBiomes {
    private UnderBiomes() {}

    public static final String DEEP_SHELF = "endoverhaul:deep_shelf";

    private static final Set<EndZones.Zone> ALL = Set.copyOf(EnumSet.allOf(EndZones.Zone.class));

    /** The deep layer: every quart in its band, under any surface biome. */
    public static final VerticalBiomeRule DEEP = new VerticalBiomeRule() {
        @Override public String id() { return DEEP_SHELF; }
        @Override public Set<EndZones.Zone> hosts() { return ALL; }
        @Override public int minY() { return UnderConfig.biomeBottom(); }
        @Override public int maxY() { return UnderConfig.biomeTop(); }
        @Override public boolean test(ClusterLattice lattice, int x, int y, int z) { return true; }
        @Override public String toString() { return "VerticalBiomeRule[" + DEEP_SHELF + "]"; }
    };

    /** Registers the rules (mod construction). */
    public static void register() {
        VerticalBiomeRules.GLOBAL.register(DEEP);
    }
}
