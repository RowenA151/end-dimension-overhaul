package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.structure.StrongholdKind;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The kinds of Threshold Stronghold (docs/03, docs/23): how often each comes, who holds it and which side rooms it has.
 * In {@link EndOverhaulConfig}'s STARTUP spec under {@code stronghold}; world gen reads it.
 */
public final class StrongholdConfig {
    private StrongholdConfig() {}

    private static ModConfigSpec.DoubleValue CAMP, SEALED, HOLD, STUDY, ROOM_CHANCE;
    private static ModConfigSpec.IntValue ROOMS_MIN, VINDICATORS_MIN, VINDICATORS_MAX, PILLAGERS_MIN, PILLAGERS_MAX, EVOKERS, GUARDS, ALLAYS;

    /** Defines the kinds; called inside the {@code stronghold} section while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("How often each kind of Threshold Stronghold comes: its share of the four together (world gen).").push("kinds");
        CAMP = b.comment("A survey camp: Pillagers inside, their camp round the stair.").defineInRange("surveyCampShare", 40.0, 0.0, 1000.0);
        SEALED = b.comment("A sealed ruin nobody found: far underground, unlit and decayed, silverfish and no illagers.").defineInRange("sealedRuinShare", 25.0, 0.0, 1000.0);
        HOLD = b.comment("A Vindicators' hold: broken doors, barricades, a smaller camp.").defineInRange("vindicatorHoldShare", 25.0, 0.0, 1000.0);
        STUDY = b.comment("An Evoker's study: better stores, an abandoned camp. An Evoker drops a Totem of Undying, so this share is how rare one is before the End.")
                .defineInRange("evokerStudyShare", 10.0, 0.0, 1000.0);
        b.pop();
        b.comment("The rooms off the main hall (guardroom, cistern, map room, cells): they change places from one stronghold to the next.").push("rooms");
        ROOM_CHANCE = b.comment("Chance each of the four is there. A hold always has its guardroom, a study its cells.").defineInRange("chance", 0.8, 0.0, 1.0);
        ROOMS_MIN = b.comment("At least this many of them.").defineInRange("least", 2, 0, 4);
        b.pop();
        b.comment("Who holds a Vindicators' hold (persistent).").push("hold");
        VINDICATORS_MIN = b.comment("Fewest Vindicators inside.").defineInRange("vindicatorsMin", 3, 0, 5);
        VINDICATORS_MAX = b.comment("Most Vindicators inside.").defineInRange("vindicatorsMax", 5, 0, 5);
        PILLAGERS_MIN = b.comment("Fewest Pillagers at its camp.").defineInRange("pillagersMin", 1, 0, 8);
        PILLAGERS_MAX = b.comment("Most Pillagers at its camp.").defineInRange("pillagersMax", 2, 0, 8);
        b.pop();
        b.comment("Who is in an Evoker's study (persistent).").push("study");
        EVOKERS = b.comment("Evokers in its library.").defineInRange("evokers", 1, 0, 2);
        GUARDS = b.comment("Vindicators that guard it.").defineInRange("vindicators", 2, 0, 4);
        ALLAYS = b.comment("Allays shut up in its cells; a lever by each door lets them out.").defineInRange("allays", 2, 0, 2);
        b.pop();
    }

    private static int i(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double d(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    /** The kind at {@code roll} in [0, 1) by the shares set here. */
    public static StrongholdKind kind(double roll) {
        return StrongholdKind.pick(roll, d(CAMP, 40), d(SEALED, 25), d(HOLD, 25), d(STUDY, 10));
    }

    public static double roomChance() { return d(ROOM_CHANCE, 0.8); }
    public static int roomsLeast() { return i(ROOMS_MIN, 2); }
    /** Vindicators in the hold that rolled {@code roll} in [0, 1). */
    public static int holdVindicators(double roll) { return between(i(VINDICATORS_MIN, 3), i(VINDICATORS_MAX, 5), roll); }
    public static int holdPillagers(double roll) { return between(i(PILLAGERS_MIN, 1), i(PILLAGERS_MAX, 2), roll); }
    public static int studyEvokers() { return i(EVOKERS, 1); }
    public static int studyVindicators() { return i(GUARDS, 2); }
    public static int studyAllays() { return i(ALLAYS, 2); }

    private static int between(int least, int most, double roll) {
        return least + (int) (roll * (Math.max(least, most) - least + 1));
    }
}
