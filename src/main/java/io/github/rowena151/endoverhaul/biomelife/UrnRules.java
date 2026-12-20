package io.github.rowena151.endoverhaul.biomelife;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The wayfarers' urns' rules (docs/11, 2026-12-20), pure: which biomes hold urns and how often ({@code biomeLife.urns},
 * "biome=chance"), and the loot table path an urn in a biome draws from. No Minecraft types, so it unit tests.
 */
public final class UrnRules {
    private UrnRules() {}

    /** The default {@code biomeLife.urns}: the Ribbons, the Void Kelp Forest, the Duskcap Forest and the First Margin. */
    public static final List<String> DEFAULTS = List.of("endoverhaul:ribbons=0.05", "endoverhaul:void_kelp_forest=0.03",
            "endoverhaul:duskcap_forest=0.04", "endoverhaul:first_margin=0.03");

    /** Biome id to the share of its island chunks that hold an urn; bad entries are skipped, chances clamped to 0..1. */
    public static Map<String, Double> parse(List<String> entries) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (String e : entries) {
            int eq = e.lastIndexOf('=');
            if (eq <= 0 || eq == e.length() - 1) continue;
            String biome = e.substring(0, eq).trim();
            if (!biome.contains(":")) continue;
            try {
                double c = Double.parseDouble(e.substring(eq + 1).trim());
                if (Double.isNaN(c)) continue;
                out.put(biome, Math.max(0, Math.min(1, c)));
            } catch (NumberFormatException ignored) {
                // a typo in the config: that biome gets no urns
            }
        }
        return Collections.unmodifiableMap(out);
    }

    /** The loot table path (in the biome's namespace) an urn in {@code biome} uses: pots/wayfarer_&lt;biome path&gt;. */
    public static String lootPath(String biome) {
        int c = biome.indexOf(':');
        return "pots/wayfarer_" + (c < 0 ? biome : biome.substring(c + 1));
    }

    /** The loot table's namespace for {@code biome} (the biome's own; minecraft when it has none). */
    public static String lootNamespace(String biome) {
        int c = biome.indexOf(':');
        return c < 0 ? "minecraft" : biome.substring(0, c);
    }
}
