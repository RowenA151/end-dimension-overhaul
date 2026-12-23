package io.github.rowena151.endoverhaul.dungeon;

import java.util.ArrayList;
import java.util.List;

/**
 * The repeatable dungeons' theme table (change plan, Dec 21: "themes from a more dynamic system that ties into biomes and
 * life, not three fixed layouts"). Each theme names the biomes it belongs to and whether it is the alive or the quiet
 * look; a run picks among the themes for the biome under its Trial Core and the dragon life there. Themes come from data
 * ({@code data/<ns>/dungeon_themes/*.json}, {@link DungeonThemes}); this is the pure choosing, no Minecraft types.
 *
 * <p>Cave themes (the Chime Warren's Crystal Hollow, the Lantern Crypt's Lantern Hollow, the Upturned's Inverted Shelf,
 * the Drowned Reliquary's Deep Breach) name underground biomes, which no Trial Core stands in: every core stands on a
 * surface island. They come up through the caves round the island instead ({@link #pick(List, String, List, boolean,
 * double, double)}): where such a cave lies under or near the dungeon's island, a share of its runs take the cave's
 * theme. A theme whose biomes are nowhere near any core is simply never chosen.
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

    /** Where in the arena a squad comes in: each wave is laid out, not scattered. */
    public enum From {
        /** Anywhere on the ring. */
        ANY,
        /** Evenly all round the core. */
        RING,
        /** By the way in, behind a fighter who has just walked up to the core. */
        GATE,
        /** From the arena's far side, where its great piece stands behind the vault. */
        BACK,
        /** In two halves, from the left and the right of the way in. */
        FLANKS,
        /** Close round the core. */
        CORE;

        public static From parse(String s) {
            try {
                return valueOf(s.toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("no such squad place: " + s);
            }
        }

        /**
         * Where creature {@code i} of {@code n} comes in: {bearing, distance} from the core. {@code gate} is the bearing of
         * the way in, {@code u} and {@code v} in [0, 1) the roll for each, {@code min} and {@code max} the ring's distances.
         */
        public double[] spot(int i, int n, double gate, double u, double v, double min, double max) {
            double far = min + (0.55 + 0.45 * v) * (max - min), spread = n <= 1 ? 0 : (i / (double) (n - 1) - 0.5) * Math.min(1.8, 0.45 * n), jitter = (u - 0.5) * 0.25;
            return switch (this) {
                case ANY -> new double[] {u * Math.PI * 2, min + v * (max - min)};
                case RING -> new double[] {gate + Math.PI / Math.max(1, n) + i * Math.PI * 2 / Math.max(1, n) + jitter, far};
                case GATE -> new double[] {gate + spread + jitter, far};
                case BACK -> new double[] {gate + Math.PI + spread + jitter, far};
                case FLANKS -> new double[] {gate + (i % 2 == 0 ? 1 : -1) * (Math.PI / 2 + (i / 2) * 0.4 - 0.2) + jitter, far};
                case CORE -> new double[] {gate + i * Math.PI * 2 / Math.max(1, n) + jitter, min};
            };
        }
    }

    /**
     * One squad in a wave.
     *
     * @param entity the creature's id
     * @param count  how many
     * @param from   where in the arena they come in
     * @param after  ticks after the wave begins that their marks show (sooner, if the squads before them are already down)
     * @param lead   whether the squad's first is the wave's leader: bigger and tougher, and the rest lose heart when it falls
     * @param fixed  whether the squad keeps its count, whatever {@code dungeons.mobFactor} says (a key still adds to it)
     */
    public record Spawn(String entity, int count, From from, int after, boolean lead, boolean fixed) {
        public Spawn(String entity, int count) {
            this(entity, count, From.ANY, 0, false, false);
        }

        public Spawn(String entity, int count, From from, int after, boolean lead) {
            this(entity, count, from, after, lead, false);
        }
    }

    /**
     * The arena's traps while a run is fought (plan, Chorus Grove 23:51Z: the quiet Hollow Pith keeps a few blink traps,
     * plus pushing beams that sweep players toward the drop). Blink traps lie on the floor all run; the rest take turns, one
     * volley at a time, so two kinds never land together.
     *
     * @param blinkTraps blink traps on the floor
     * @param beams      pushing beams in a volley
     * @param pulses     waves of heaving floor that run out from the core in a volley, to be jumped
     * @param falls      loose blocks that shake overhead and come down in a volley
     * @param lifts      spots whose grit floats up before they throw whoever stands on them into the air in a volley
     * @param fall       the block id {@code falls} drops
     */
    public record Hazards(int blinkTraps, int beams, int pulses, int falls, int lifts, String fall) {
        public static final Hazards NONE = new Hazards(0, 0);

        public Hazards(int blinkTraps, int beams) {
            this(blinkTraps, beams, 0, 0, 0, "");
        }

        public Hazards {
            blinkTraps = Math.max(0, blinkTraps);
            beams = Math.max(0, beams);
            pulses = Math.max(0, pulses);
            falls = Math.max(0, falls);
            lifts = Math.max(0, lifts);
        }

        public boolean any() {
            return blinkTraps > 0 || volleys();
        }

        /** Whether it has any of the kinds that come in volleys. */
        public boolean volleys() {
            return beams > 0 || pulses > 0 || falls > 0 || lifts > 0;
        }
    }

    /**
     * One theme.
     *
     * @param id       its id ({@code endoverhaul:hollow_pith_alive})
     * @param biomes   biome ids it belongs to; empty: any biome (a fallback, chosen only where no theme names the biome)
     * @param life     the alive or the quiet look, or either
     * @param weight   its weight among the themes that fit
     * @param waves    its waves in order, each a list of creatures
     * @param loot     the loot table each fighter's vault opening rolls
     * @param hazards  the arena's traps during a run ({@link Hazards#NONE}: none)
     */
    public record Theme(String id, List<String> biomes, Life life, int weight, List<List<Spawn>> waves, String loot, Hazards hazards) {
        public Theme {
            biomes = List.copyOf(biomes);
            waves = waves.stream().map(List::copyOf).toList();
            if (hazards == null) hazards = Hazards.NONE;
        }

        /** A theme with no traps. */
        public Theme(String id, List<String> biomes, Life life, int weight, List<List<Spawn>> waves, String loot) {
            this(id, biomes, life, weight, waves, loot, Hazards.NONE);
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
        return byWeight(candidates(all, biome, alive), u);
    }

    /**
     * A run's theme in an arena world gen dressed for the ground {@code biome}: one naming that ground whose life fits, else
     * one naming it whatever its life (the arena is built for it), else (or with {@code biome} empty) a fallback.
     */
    public static Theme pickFor(List<Theme> all, String biome, boolean alive, double u) {
        List<Theme> own = all.stream().filter(t -> t.weight() > 0 && !t.waves().isEmpty() && t.biomes().contains(biome)).toList();
        if (own.isEmpty()) return pick(all, biome, alive, u);
        List<Theme> fit = own.stream().filter(t -> t.life().fits(alive)).toList();
        return byWeight(fit.isEmpty() ? own : fit, u);
    }

    /**
     * The themes of the caves round a dungeon: those naming any of {@code caves} (underground biomes found under or near
     * the island) whose life fits; with none, those naming them whatever their life. Fallbacks never count here.
     */
    public static List<Theme> caveCandidates(List<Theme> all, List<String> caves, boolean alive) {
        List<Theme> out = new ArrayList<>();
        if (caves.isEmpty()) return out;
        List<Theme> usable = all.stream().filter(t -> t.weight() > 0 && !t.waves().isEmpty() && !t.fallback()).toList();
        for (Theme t : usable) if (t.life().fits(alive) && t.biomes().stream().anyMatch(caves::contains)) out.add(t);
        if (!out.isEmpty()) return out;
        for (Theme t : usable) if (t.biomes().stream().anyMatch(caves::contains)) out.add(t);
        return out;
    }

    /**
     * A run's theme where the core stands in {@code biome} with cave biomes {@code caves} under or near its island: with
     * cave themes to hand, {@code caveShare} of the runs (by {@code u}) take one of them, the rest the biome's own; with
     * none, as {@link #pick(List, String, boolean, double)}. {@code u} in [0, 1) weighs both the split and the pick.
     */
    public static Theme pick(List<Theme> all, String biome, List<String> caves, boolean alive, double caveShare, double u) {
        List<Theme> cave = caveCandidates(all, caves, alive);
        List<Theme> own = candidates(all, biome, alive);
        double share = Math.max(0, Math.min(1, caveShare));
        u = Math.max(0, Math.min(0.999999, u));
        if (cave.isEmpty() || share <= 0) return byWeight(own, u);
        if (own.isEmpty() || share >= 1) return byWeight(cave, u);
        return u < share ? byWeight(cave, u / share) : byWeight(own, (u - share) / (1 - share));
    }

    private static Theme byWeight(List<Theme> c, double u) {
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

    /**
     * How many creatures a squad brings: its count times {@code mobs} (and {@code keyed}, 1 in a plain run), rounded up. A leader always comes
     * alone, only the others with it grow; a {@code fixed} squad keeps its count in a plain run (rounding up makes two of every one).
     */
    public static int squadSize(Spawn s, double mobs, double keyed) {
        double factor = s.fixed() ? keyed : mobs * keyed;
        return s.lead() ? 1 + grown(s.count() - 1, factor) : grown(s.count(), factor);
    }

    /**
     * How many of a squad of {@code size} come for a group: {@code each} (0.5: half as many again) more for every player past the first,
     * rounded to the nearest (a {@code fixed} squad's down: its few are meant to be few), up to {@code most} players. A leader still comes alone.
     */
    public static int partySize(Spawn s, int size, int players, double each, int most) {
        double more = 1 + Math.max(0, each) * (Math.max(1, Math.min(players, most)) - 1);
        int lead = s.lead() ? 1 : 0;
        double all = (size - lead) * more;
        return lead + (int) (s.fixed() ? Math.floor(all + 1.0e-9) : Math.round(all));
    }

    /** Takes creatures off the biggest squads, one at a time, until {@code sizes} add up to {@code cap}: no squad falls out of a wave because a bigger one came first. */
    public static void fit(int[] sizes, int cap) {
        int total = 0;
        for (int n : sizes) total += n;
        for (; total > cap; total--) {
            int most = 0;
            for (int i = 1; i < sizes.length; i++) if (sizes[i] > sizes[most]) most = i;
            if (sizes[most] <= 1) return;
            sizes[most]--;
        }
    }

    /** {@code count} times {@code factor}, rounded up, at least the count. */
    public static int grown(int count, double factor) {
        return Math.max(count, (int) Math.ceil(count * Math.max(1.0, factor) - 1.0e-9));
    }
}
