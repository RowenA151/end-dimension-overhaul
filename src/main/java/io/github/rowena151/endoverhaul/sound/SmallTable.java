package io.github.rowena151.endoverhaul.sound;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The small sounds each creature makes between its calls (Rowen 2026-12-22: "they are just so dead between"): what it has,
 * how often, how far they carry and which bone is its mouth. The sounds are {@code entity.<creature>.<kind>}, made by
 * scripts/mob-sounds.py; client/SmallSounds plays them. Pure data (no Minecraft types).
 */
public final class SmallTable {
    private SmallTable() {}

    /** The last part of the sound's name, in lower case. */
    public enum Kind {
        /** A breath out, as the drawn chest falls. */
        BREATH,
        /** The same asleep, in its place: slower, and a snore where it has the nose for it. */
        SLEEP,
        /** An antenna, a fang, a frill or a finger stirs, in time with that twitch on the model. */
        FIDGET,
        /** Its body settles: coils, plates, feet, folded wings. As it comes to rest or turns about, and now and then. */
        SHIFT,
        /** Its own voice, under its breath. */
        MURMUR,
        /** A few notes of welcome, as its greeting clip lifts its head ({@link ClipTable}); one without murmurs instead. */
        GREET;

        public final String id = name().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * @param reach  blocks the sounds carry (the attenuation distance in sounds.json)
     * @param mouth  the bone its breath and voice come from, or null for its middle
     * @param breath seconds a breath takes while the model isn't there to show it
     * @param sleep  whether it sleeps
     * @param fidget least seconds from one stir to the next
     * @param shift  mean seconds between two shifts of a creature that stays as it is
     * @param murmur mean seconds between two murmurs. 0 in any of the four: it has none
     * @param greet  whether it has a greeting of its own
     */
    public record Row(int reach, String mouth, float breath, boolean sleep, float fidget, float shift, float murmur, boolean greet) {
        public boolean has(Kind k) {
            return k == Kind.SLEEP ? sleep : k == Kind.GREET ? greet : every(k) > 0;
        }

        public float every(Kind k) {
            return switch (k) {
                case BREATH, SLEEP -> breath;
                case FIDGET -> fidget;
                case SHIFT -> shift;
                case MURMUR, GREET -> murmur;
            };
        }
    }

    private static final java.util.Set<String> GREETS = java.util.Set.of("stilled", "wick", "yoked", "knucklebone", "eggshell_knucklebone", "rasp", "tideray", "bellfish", "deepwisp", "reedlance");
    private static final Map<String, Row> ROWS = new LinkedHashMap<>();

    /** Whether {@code creature} has a greeting of its own, heard with its clip. */
    public static boolean greets(String creature) {
        return GREETS.contains(creature);
    }

    private static void row(String creature, int reach, String mouth, double breath, boolean sleep, double fidget, double shift, double murmur) {
        ROWS.put(creature, new Row(reach, mouth, (float) breath, sleep, (float) fidget, (float) shift, (float) murmur, GREETS.contains(creature)));
    }

    static {
        // with lungs
        row("breath_grazer", 14, "mouth", 5, false, 5, 11, 9);
        row("the_first", 11, "head", 5.5, false, 6, 11, 10);
        row("hollow", 12, "head", 4.5, false, 7, 12, 0);
        row("peeled", 12, "jaw", 2.6, false, 4, 9, 8);
        row("hushed_peeled", 12, "jaw", 2.9, false, 4, 9, 9);
        row("aberrant", 12, "head", 2.8, false, 5, 9, 8);
        row("stilled", 12, "jaw", 3.6, false, 5, 10, 11);
        row("yoked", 14, "jaw", 4, false, 5, 9, 11);
        row("wick", 10, "head", 3, false, 5, 10, 9);
        row("vaulter", 11, "head", 3.6, true, 4, 9, 7);
        row("shardmole", 9, "snout", 3, true, 3, 8, 6);
        row("storm_shardmole", 9, "snout", 3, true, 3, 8, 6);
        row("shellless_shulker", 9, null, 3.2, true, 4, 8, 7);
        row("end_brewer", 10, "head", 3, true, 5, 10, 8);
        row("ingestor", 12, "mouth", 3.2, false, 5, 11, 8);
        row("tear_frog", 9, "jaw", 0, false, 4, 8, 6);
        row("puffwisp", 11, null, 2.8, true, 5, 0, 9);
        // dragons and their like
        row("cluster_dragon", 40, "jaw", 5, false, 7, 10, 13);
        row("wild_dragon", 40, "jaw", 5, false, 7, 10, 13);
        row("sky_dragon", 36, "jaw", 5, false, 7, 10, 12);
        row("young_dragon", 20, "jaw", 1.9, false, 5, 9, 7);
        row("wyrm", 20, "jaw", 3.2, false, 5, 8, 10);
        row("elder_wyrm", 26, "jaw", 4.2, false, 6, 9, 12);
        row("wyrm_shadow", 14, "jaw", 2.8, false, 5, 0, 9);
        row("void_drifter", 16, "jaw", 3.2, false, 4, 8, 9);
        // Crawlers and other small shells
        row("seam_crawler", 10, "head", 1.6, true, 3, 8, 7);
        row("chorus_crawler", 10, "head", 2.2, true, 3, 8, 6);
        row("chime_crawler", 10, "head", 2.4, true, 3, 8, 7);
        row("chainbound_crawler", 11, "head", 0, false, 3, 8, 8);
        row("knucklebone", 9, "head", 3.4, false, 3, 7, 7);
        row("eggshell_knucklebone", 9, "head", 3.4, false, 3, 7, 7);
        row("great_crab", 30, "head", 4.6, false, 5, 9, 9);
        row("the_gathered", 26, "neck", 5.6, false, 4, 8, 8);
        row("true_wyrm", 48, "jaw", 6.4, false, 6, 10, 11);
        row("scutter", 9, "head", 2.6, true, 3, 7, 6);
        row("gale_scutter", 9, "head", 2.4, true, 3, 7, 6);
        row("hushed_scutter", 9, "head", 3, true, 2.5, 8, 8);
        row("chorus_moth", 8, "head", 4, true, 3, 4, 0);
        // in the air
        row("skyray", 14, "head", 0, false, 4, 6, 8);
        row("moonfish", 13, "mouth", 0, false, 4, 6, 8);
        row("rasp", 9, "head", 1.6, false, 3, 6, 6);
        row("skylance", 11, "jaw", 0, false, 4, 5, 8);
        row("gloamfish", 11, "jaw", 0, false, 4, 6, 7);
        row("tideray", 14, "body", 0, false, 4, 6, 8);
        row("bellfish", 13, "mouth", 0, false, 4, 6, 8);
        row("deepwisp", 12, "bell", 1.6, false, 5, 0, 9);
        row("reedlance", 11, "jaw", 0, false, 4, 6, 8);
        row("void_mote", 8, null, 0, false, 4, 0, 7);
        row("onlooker", 13, null, 0, false, 4, 8, 9);
        // stone, iron and jelly
        row("threshold_keeper", 20, "head", 0, false, 5, 10, 0);
        row("custodian", 18, "head", 0, false, 5, 10, 0);
        row("shellward", 12, "head", 0, false, 4, 9, 9);
        row("lith", 22, null, 0, false, 6, 10, 0);
        row("tear_cube", 10, null, 0, false, 0, 5, 8);
    }

    /** The creature's row, or null. A wild dragon goes by {@code wild_dragon}. */
    public static Row of(String creature) {
        return ROWS.get(creature);
    }

    public static Map<String, Row> all() {
        return Collections.unmodifiableMap(ROWS);
    }

    /** The creature an entity type of the mod is, by the name its sounds go by. */
    public static String creature(String type, boolean wild) {
        return switch (type) {
            case "aberrant_enderman" -> "aberrant";
            case "cluster_dragon" -> wild ? "wild_dragon" : type;
            default -> type;
        };
    }

    /** One creature that could be heard: which, what kind of creature, and how far off. */
    public record Near<T>(T who, String creature, double distance) {}

    /**
     * Who of those near may make small sounds, and how loud, so a herd is a few animals close to you and never a wall of
     * noise: the nearest {@code all}, at most {@code perKind} of one kind, each further one of its kind {@code fade} times
     * as loud as the one before.
     */
    public static <T> Map<T, Float> heard(List<Near<T>> near, int all, int perKind, float fade) {
        List<Near<T>> sorted = new ArrayList<>(near);
        sorted.sort(java.util.Comparator.comparingDouble(Near::distance));
        Map<String, Integer> kinds = new HashMap<>();
        Map<T, Float> out = new java.util.IdentityHashMap<>();
        for (Near<T> n : sorted) {
            if (out.size() >= all) break;
            int before = kinds.getOrDefault(n.creature, 0);
            if (before >= perKind) continue;
            kinds.put(n.creature, before + 1);
            out.put(n.who, (float) Math.pow(fade, before));
        }
        return out;
    }
}
