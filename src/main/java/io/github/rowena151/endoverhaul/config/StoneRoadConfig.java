package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.lattice.WellCauseways;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The stone road from each arrival room to the dungeon its gate leads to (docs/06, Dec 30, 2026). In {@link EndOverhaulConfig}'s
 * STARTUP spec under {@code roads} (world gen); kept in its own class so the big config file only gains a line.
 */
public final class StoneRoadConfig {
    private StoneRoadConfig() {}

    private static final WellCauseways.Params D = new WellCauseways.Params(0, 0, 17, 18, 0.15, 0.1, 6.5, 11, 0.04, 1.6, 0.25, 55);
    private static final double STOP_R = 15;
    private static ModConfigSpec.BooleanValue ON;
    private static ModConfigSpec.DoubleValue SPACING, END_GAP, STRAY, BOW, R_MIN, R_MAX, GAP, STRETCH, PEBBLE, PEAK, STOP;
    private static ModConfigSpec.IntValue CITY, RELAY, ROOM, WELL, LAND;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The builders' stone roads: a chain of stepping stones from the waystone of each arrival room's dungeon gate to that dungeon, so it can be",
                "reached on foot the first time (its gate sleeps until then). Halfway stands a bigger stone with lamps and an urn. World gen, new chunks only.").push("roads");
        ON = b.comment("Lay the roads at all.").define("enabled", true);
        SPACING = b.comment("Blocks between stones along a road.").defineInRange("spacing", D.spacing(), 4.0, 256.0);
        END_GAP = b.comment("Blocks a stone's ragged edge keeps from the gate at either end.").defineInRange("endGap", D.courtGap(), 0.0, 128.0);
        STRAY = b.comment("Most a stone is pushed off its road sideways, as a share of the spacing.").defineInRange("stray", D.stray(), 0.0, 4.0);
        BOW = b.comment("Most a road bows to one side at its middle, as a share of its length. It tries several bows and keeps the one with the smallest gaps.").defineInRange("bow", D.bow(), 0.0, 0.5);
        R_MIN = b.comment("Least stone radius, blocks.").defineInRange("radiusMin", D.radiusMin(), 1.0, 64.0);
        R_MAX = b.comment("Greatest stone radius, blocks.").defineInRange("radiusMax", D.radiusMax(), 1.0, 64.0);
        GAP = b.comment("Chance a stone is left out, a break to pearl or bridge.").defineInRange("gapChance", D.gapChance(), 0.0, 1.0);
        STRETCH = b.comment("Greatest ratio of a stone's long axis to its short one (1: round stones).").defineInRange("stretch", D.stretch(), 1.0, 4.0);
        PEBBLE = b.comment("Chance a stone has a small pebble island beside it.").defineInRange("pebbleChance", D.pebbleChance(), 0.0, 1.0);
        PEAK = b.comment("Least peak of a stone's island value (80: a full flat-topped plateau; lower: a thinner, domed stone).").defineInRange("peakMin", D.peakMin(), 1.0, 80.0);
        STOP = b.comment("Radius of the stone halfway, with its lamps and urn (0: none).").defineInRange("stopRadius", STOP_R, 0.0, 48.0);
        CITY = b.comment("Chunks a stone keeps from an End City placement chunk (so no city ever starts on one).").defineInRange("cityClear", 3, 0, 32);
        RELAY = b.comment("Chunks a stone keeps from an Ender Relay placement chunk.").defineInRange("relayClear", 2, 0, 32);
        ROOM = b.comment("Blocks a stone keeps from the centre of any other arrival room.").defineInRange("roomClear", 64, 0, 512);
        WELL = b.comment("Blocks a stone keeps from a First well's Heart.").defineInRange("wellClear", 64, 0, 512);
        LAND = b.comment("Blocks either side of a road where the land is not lifted into tall islands, so it never runs into a cliff (0: no matter).").defineInRange("landClear", 24, 0, 512);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean on() { return get(ON, true); }
    public static WellCauseways.Params params() {
        return new WellCauseways.Params(0, 0, get(SPACING, D.spacing()), get(END_GAP, D.courtGap()), get(STRAY, D.stray()), get(BOW, D.bow()), get(R_MIN, D.radiusMin()),
                get(R_MAX, D.radiusMax()), get(GAP, D.gapChance()), get(STRETCH, D.stretch()), get(PEBBLE, D.pebbleChance()), get(PEAK, D.peakMin()));
    }
    public static double stopRadius() { return get(STOP, STOP_R); }
    public static int cityClear() { return get(CITY, 3); }
    public static int relayClear() { return get(RELAY, 2); }
    public static int roomClear() { return get(ROOM, 64); }
    public static int landClear() { return get(LAND, 24); }
    public static int wellClear() { return get(WELL, 64); }
}
