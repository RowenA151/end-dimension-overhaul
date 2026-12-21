package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRule;
import io.github.rowena151.endoverhaul.lattice.VerticalBiomeRules;
import java.util.EnumSet;
import java.util.Set;

/**
 * The sky biomes chosen by height (docs/21, docs/22), one rule each, over every surface biome: from
 * {@code skyLayer.biomeBottom} up to the top, a quart is the High Roost over an Eyrie, the Halo round a Fixed Star, the
 * Wyrm Cradle in the top band ({@code cradleBottom} up) over any dragon domain, else the Starward Shoals
 * ({@link SkyLayout#biomeAt}). Pure, thread safe. Their bands lie over every other rule's, so their place in the JSON's
 * {@code "vertical"} order changes nothing; they are listed first (the deep layer stays last).
 */
public final class SkyBiomes {
    private SkyBiomes() {}

    private static final Set<EndZones.Zone> ALL = Set.copyOf(EnumSet.allOf(EndZones.Zone.class));

    /** The rule for sky biome {@code b}. */
    public static VerticalBiomeRule rule(SkyLayout.Biome b) {
        return new VerticalBiomeRule() {
            @Override public String id() { return b.id; }
            @Override public Set<EndZones.Zone> hosts() { return ALL; }
            @Override public int minY() { return b == SkyLayout.Biome.WYRM_CRADLE ? Math.max(SkyConfig.biomeBottom(), SkyConfig.layout().cradleBottom()) : SkyConfig.biomeBottom(); }
            @Override public int maxY() { return 4096; }
            @Override public boolean test(ClusterLattice lattice, int x, int y, int z) { return SkyLayout.biomeAt(lattice, SkyConfig.layout(), x, y, z) == b; }
            @Override public String toString() { return "VerticalBiomeRule[" + b.id + "]"; }
        };
    }

    public static void register() {
        for (SkyLayout.Biome b : SkyLayout.Biome.values()) VerticalBiomeRules.GLOBAL.register(rule(b));
    }
}
