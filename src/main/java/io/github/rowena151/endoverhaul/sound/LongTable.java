package io.github.rowena151.endoverhaul.sound;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The long sound that lies under a creature's calls and small sounds (Rowen 2026-12-23: "longer ambient sounds that get
 * layered over others for some of these creatures"): {@code entity.<creature>.bed}, made by scripts/long_sounds.py and
 * looped by client/LongSounds. Only for those with something going on in them all the time; a small dry animal has none,
 * and its short sounds suit it. Pure data (no Minecraft types).
 */
public final class LongTable {
    private LongTable() {}

    /**
     * @param reach  blocks it carries (the attenuation distance in sounds.json)
     * @param still  how loud it is while the creature stays where it is, 0 to 1
     * @param moving and at {@code pace}; a wing that only sounds in flight has little {@code still}
     * @param pace   blocks a second at which it counts as moving fully
     * @param asleep how much of it is left asleep
     */
    public record Bed(int reach, float still, float moving, float pace, float asleep) {
        /** How loud, 0 to 1, for one that goes {@code speed} blocks a second. */
        public float loud(double speed, boolean sleeps) {
            float share = (float) Math.clamp(speed / pace, 0, 1);
            return (still + (moving - still) * share) * (sleeps ? asleep : 1);
        }

        /** Its pitch: a little higher the faster it goes. */
        public float pitch(double speed) {
            return 1 + 0.08F * (float) Math.clamp(speed / pace, 0, 1);
        }
    }

    private static final Map<String, Bed> BEDS = new LinkedHashMap<>();

    private static void bed(String creature, int reach, double still, double moving, double pace, double asleep) {
        BEDS.put(creature, new Bed(reach, (float) still, (float) moving, (float) pace, (float) asleep));
    }

    static {
        // dragons and their like: a furnace, a storm, a hillside
        bed("cluster_dragon", 44, 0.85, 1, 10, 0.8);
        bed("wild_dragon", 44, 0.8, 1, 10, 0.8);
        bed("sky_dragon", 40, 0.6, 1, 10, 0.7);
        bed("young_dragon", 14, 0.9, 1, 5, 0.9);
        bed("wyrm", 18, 0.45, 1, 4, 0.5);
        bed("elder_wyrm", 30, 0.7, 1, 5, 0.6);
        bed("wyrm_shadow", 16, 0.7, 1, 6, 0.7);
        bed("void_drifter", 22, 0.8, 1, 6, 0.8);
        // stone, iron and crystal
        bed("threshold_keeper", 24, 0.85, 1, 3, 0.85);
        bed("custodian", 22, 0.85, 1, 3, 0.85);
        bed("lith", 24, 1, 1, 2, 1);
        bed("chime_crawler", 10, 0.6, 1, 4, 0.4);
        bed("onlooker", 14, 0.9, 1, 4, 0.6);
        bed("void_mote", 8, 1, 1, 3, 1);
        bed("storm_shardmole", 10, 0.8, 1, 4, 0.5);
        // pots, bellies and jelly
        bed("ingestor", 14, 0.9, 1, 4, 0.8);
        bed("end_brewer", 10, 0.9, 1, 4, 0.7);
        bed("breath_grazer", 15, 0.9, 1, 4, 0.8);
        bed("tear_cube", 10, 0.6, 1, 3, 0.6);
        // fliers and swimmers: mostly their speed
        bed("skyray", 18, 0.35, 1, 6, 0.4);
        bed("tideray", 16, 0.4, 1, 5, 0.4);
        bed("moonfish", 13, 0.7, 1, 5, 0.6);
        bed("bellfish", 14, 0.8, 1, 5, 0.6);
        bed("puffwisp", 12, 0.8, 1, 4, 0.6);
        bed("deepwisp", 13, 0.8, 1, 4, 0.6);
        bed("chorus_moth", 9, 0.12, 1, 2.5, 0);
        // those that were people, and those that carry something
        bed("the_first", 11, 0.9, 0.7, 3, 0.8);
        bed("hollow", 13, 0.7, 1, 3, 0.7);
        bed("peeled", 13, 0.9, 1, 5, 0.7);
        bed("hushed_peeled", 13, 0.9, 1, 5, 0.7);
        bed("aberrant", 14, 0.9, 1, 5, 0.7);
        bed("stilled", 13, 0.7, 1, 3, 0.7);
        bed("wick", 12, 0.9, 1, 4, 0.8);
        bed("yoked", 15, 0.5, 1, 3, 0.5);
    }

    /** The long sound of {@code creature} (by its name in {@link SmallTable}), or null if it has none. */
    public static Bed of(String creature) {
        return BEDS.get(creature);
    }

    public static Map<String, Bed> all() {
        return Collections.unmodifiableMap(BEDS);
    }
}
