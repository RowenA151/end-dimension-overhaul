package io.github.rowena151.endoverhaul.dungeon;

import java.util.ArrayList;
import java.util.List;

/**
 * The repeatable dungeons' theme table (change plan, Dec 21: "themes from a more dynamic system that ties into biomes and
 * life, not three fixed layouts"). Each theme names the biomes it belongs to and whether it is the alive or the quiet
 * look; a run picks among the themes for the biome under its Trial Core and the dragon life there. Themes come from data
 * ({@code data/<ns>/dungeon_themes/*.json}, {@link DungeonThemes}); this is the pure choosing, no Minecraft types.
 *
 * <p>A theme whose biomes are all missing from the world (the Drowned Reliquary's deep layer, the Chime Warren's Crystal
 * Hollow, before those biomes exist) is simply never chosen: that is its hook.
 */
public final class ThemeTable {
    private ThemeTable() {}

    /** Which life a theme is for. */
    public enum Life {
        ALIVE, QUIET, ANY;

        public boolean fits(boolean alive) {
            return this == ANY || (this == ALIVE) == alive;
        }

        public static Life parse(String s) {
            return switch (s == null ? "any" : s.toLowerCase(java.util.Locale.ROOT)) {
                case "alive" -> ALIVE;
                case "quiet" -> QUIET;
                default -> ANY;
            };
        }
    }

    /** One creature in a wave: an entity id and how many. */
    public record Spawn(String entity, int count) {}

    /**
     * One theme.
     *
     * @param id       its id ({@code endoverhaul:hollow_pith_alive})
     * @param biomes   biome ids it belongs to; empty: any biome (a fallback, chosen only where no theme names the biome)
     * @param life     the alive or the quiet look, or either
     * @param weight   its weight among the themes that fit
     * @param waves    its waves in order, each a list of creatures
     * @param loot     the loot table each fighter's vault opening rolls
     */
    public record Theme(String id, List<String> biomes, Life life, int weight, List<List<Spawn>> waves, String loot) {
        public Theme {
            biomes = List.copyOf(biomes);
            waves = waves.stream().map(List::copyOf).toList();
        }

        public boolean fallback() {
            return biomes.isEmpty();
        }
    }

    /**
     * The themes a run in {@code biome} with life {@code alive} may take: those naming the biome whose life fits; with
     * none, the fallbacks whose life fits; with none, those naming the biome whatever their life; with none, every
     * fallback. Themes with no waves or no weight never count.
     */
    public static List<Theme> candidates(List<Theme> all, String biome, boolean alive) {
        List<Theme> usable = all.stream().filter(t -> t.weight() > 0 && !t.waves().isEmpty()).toList();
        List<Theme> out = new ArrayList<>();
        for (Theme t : usable) if (t.biomes().contains(biome) && t.life().fits(alive)) out.add(t);
        if (!out.isEmpty()) return out;
        for (Theme t : usable) if (t.fallback() && t.life().fits(alive)) out.add(t);
        if (!out.isEmpty()) return out;
        for (Theme t : usable) if (t.biomes().contains(biome)) out.add(t);
        if (!out.isEmpty()) return out;
        for (Theme t : usable) if (t.fallback()) out.add(t);
        return out;
    }

    /** One of {@link #candidates} by weight, {@code u} in [0, 1); null when there is none. */
    public static Theme pick(List<Theme> all, String biome, boolean alive, double u) {
        List<Theme> c = candidates(all, biome, alive);
        if (c.isEmpty()) return null;
        int total = 0;
        for (Theme t : c) total += t.weight();
        double at = Math.max(0, Math.min(0.999999, u)) * total;
        for (Theme t : c) {
            at -= t.weight();
            if (at < 0) return t;
        }
        return c.get(c.size() - 1);
    }

    /** How many of a wave's creature come in a keyed run: {@code count} times {@code factor}, rounded up, at least the count. */
    public static int keyedCount(int count, double factor) {
        return Math.max(count, (int) Math.ceil(count * Math.max(1.0, factor) - 1.0e-9));
    }
}
