package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.skylayer.SkyObservatory;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The Halo's dungeon ({@link SkyObservatory}), in {@link SkyConfig}'s section under {@code skyLayer.observatory}. */
final class SkyObservatoryConfig {
    private SkyObservatoryConfig() {}

    private static final SkyObservatory.Params D = SkyObservatory.Params.DEFAULT;
    private static ModConfigSpec.DoubleValue CHANCE, WATCHER;
    private static ModConfigSpec.IntValue URNS, RELIEF, CELLS_MIN, CELLS_MAX, CHART, AMONG;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The Starward Observatory (docs/22): a Trial Core dungeon hanging under a Halo's Fixed Star.").push("observatory");
        CHANCE = b.comment("Chance a Halo has a Starward Observatory.").defineInRange("observatoryChance", D.chance(), 0.0, 1.0);
        URNS = b.comment("The First's Urns with loot in an Observatory.").defineInRange("observatoryUrns", D.urns(), 0, 6);
        RELIEF = b.comment("Most blocks the arena floor of an Observatory rises or sinks (0: flat).").defineInRange("observatoryRelief", D.relief(), 0, 3);
        CELLS_MIN = b.comment("Fewest side rooms cut into an Observatory's bowl: the chart room with a cracked vault, the room its watchers stood in, and a fallen star with Hoard Crystal, in that order.").defineInRange("observatoryMinRooms", D.minCells(), 0, 3);
        CELLS_MAX = b.comment("Most of them.").defineInRange("observatoryMaxRooms", D.maxCells(), 0, 3);
        WATCHER = b.comment("Chance one of the Stilled still stands in the watchers' room of an Observatory that has one.").defineInRange("observatoryWatcherChance", D.watcher(), 0.0, 1.0);
        CHART = b.comment("How far a Star Chart from its vault reaches: a map's scale, 0 (64 blocks each way) to 4 (1,024).").defineInRange("starChartScale", 3, 0, 4);
        AMONG = b.comment("A Star Chart leads to any of this many nearest Elder Aeries (1: always the nearest).").defineInRange("starChartAmong", 2, 1, 8);
        b.pop();
    }

    static SkyObservatory.Params params() {
        return new SkyObservatory.Params(d(CHANCE, D.chance()), i(URNS, D.urns()), i(RELIEF, D.relief()), i(CELLS_MIN, D.minCells()), i(CELLS_MAX, D.maxCells()), d(WATCHER, D.watcher()));
    }

    static int chartScale() {
        return i(CHART, 3);
    }

    static int chartAmong() {
        return i(AMONG, 2);
    }

    private static int i(ModConfigSpec.IntValue v, int d) {
        try {
            return v == null ? d : v.get();
        } catch (IllegalStateException e) {
            return d;
        }
    }

    private static double d(ModConfigSpec.DoubleValue v, double d) {
        try {
            return v == null ? d : v.get();
        } catch (IllegalStateException e) {
            return d;
        }
    }
}
