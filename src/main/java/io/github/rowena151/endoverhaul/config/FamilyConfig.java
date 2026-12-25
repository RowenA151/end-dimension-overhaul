package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Young ones of the small creatures, the skyfish and the water kin ({@code family/}, Rowen 2026-12-25), and the young that a fed
 * Brood Heart brings ({@code home/BroodGifts}). In {@link EndOverhaulConfig}'s STARTUP spec under {@code family}.
 */
public final class FamilyConfig {
    private FamilyConfig() {}

    private static ModConfigSpec.BooleanValue ENABLED;
    private static ModConfigSpec.IntValue GROW_TICKS, REST_TICKS, LOVE_TICKS, RANGE, CROWD, WAIT_TICKS, XP_MIN, XP_MAX, TEMPT_RANGE, FOLLOW_RANGE, HEART_FOOD, HEART_TICKS, HEART_REST, WYRM_CROWD, CROWD_RANGE, WYRM_CROWD_RANGE, WYRM_MATE_RANGE, WYRM_LAY_REACH;
    private static ModConfigSpec.DoubleValue FEED_SHARE, HEAD;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Young ones: two of a kind that are fed have one, as cows do.").push("family");
        ENABLED = b.comment("Whether Shardmoles, Chorus Moths, Knucklebones, Rasps, skyfish and water kin can be bred, and Brood Hearts fed.").define("enabled", true);
        GROW_TICKS = b.comment("Ticks a young one takes to grow up (24000: 20 minutes).").defineInRange("growTicks", 24000, 1, 10000000);
        FEED_SHARE = b.comment("Share of the time it still has to grow that one meal saves.").defineInRange("feedShare", 0.1, 0.0, 1.0);
        REST_TICKS = b.comment("Ticks after a young one before its parents can have another.").defineInRange("restTicks", 6000, 0, 10000000);
        LOVE_TICKS = b.comment("Ticks a fed one looks for a mate.").defineInRange("loveTicks", 600, 20, 72000);
        RANGE = b.comment("Blocks from which two that were fed find each other.").defineInRange("mateRange", 12, 1, 32);
        WAIT_TICKS = b.comment("Ticks after which two that can't get to each other have their young one all the same.").defineInRange("mateWaitTicks", 160, 1, 72000);
        CROWD = b.comment("With this many of its kind within crowdRange blocks, one takes no food for breeding.").defineInRange("crowd", 24, 2, 1000);
        CROWD_RANGE = b.comment("Blocks round one in which its kind is counted for crowd.").defineInRange("crowdRange", 16, 1, 64);
        XP_MIN = b.comment("Least experience a young one brings.").defineInRange("xpMin", 1, 0, 100);
        XP_MAX = b.comment("Most experience a young one brings.").defineInRange("xpMax", 7, 0, 100);
        TEMPT_RANGE = b.comment("Blocks from which one comes to its food in a hand.").defineInRange("temptRange", 10, 0, 32);
        FOLLOW_RANGE = b.comment("Blocks within which a young one keeps after a grown one.").defineInRange("followRange", 14, 0, 32);
        HEAD = b.comment("How large a young one's head is drawn for its body, times a grown one's.").defineInRange("headSize", 1.35, 0.5, 3.0);
        HEART_FOOD = b.comment("Pieces of raw meat or fish (item tag endoverhaul:young_dragon_food) laid on the Brood Heart of a living Ragwing, Veilwing or Elder Wyrm before a young one comes (0: never).").defineInRange("heartFood", 6, 0, 64);
        HEART_TICKS = b.comment("Ticks from the last piece until the young one is there (24000: one in-game day).").defineInRange("heartTicks", 24000, 1, 10000000);
        HEART_REST = b.comment("Ticks after a young one before its nest's heart takes food again (72000: three in-game days).").defineInRange("heartRestTicks", 72000, 0, 100000000);
        WYRM_CROWD = b.comment("With this many tended Wyrms within tendedWyrmCrowdRange blocks, a tended pair that is fed lays no more eggs (0: tended Wyrms never lay).").defineInRange("tendedWyrmCrowd", 8, 0, 256);
        WYRM_CROWD_RANGE = b.comment("Blocks round one in which tended Wyrms are counted for tendedWyrmCrowd.").defineInRange("tendedWyrmCrowdRange", 32, 1, 128);
        WYRM_MATE_RANGE = b.comment("Blocks from which two tended Wyrms that were fed find each other.").defineInRange("tendedWyrmMateRange", 24, 1, 64);
        WYRM_LAY_REACH = b.comment("Blocks round their home, or else round themselves, in which such a pair looks for a place for its egg.").defineInRange("tendedWyrmLayReach", 4, 1, 16);
        b.pop();
    }

    public static boolean enabled() {
        return ENABLED.get();
    }

    public static int growTicks() {
        return GROW_TICKS.get();
    }

    public static double feedShare() {
        return FEED_SHARE.get();
    }

    public static int restTicks() {
        return REST_TICKS.get();
    }

    public static int loveTicks() {
        return LOVE_TICKS.get();
    }

    public static int range() {
        return RANGE.get();
    }

    /** Always over before a fed one gives up. */
    public static int waitTicks() {
        return Math.min(WAIT_TICKS.get(), Math.max(1, LOVE_TICKS.get() - 40));
    }

    public static int crowdRange() {
        return CROWD_RANGE.get();
    }

    public static int wyrmCrowdRange() {
        return WYRM_CROWD_RANGE.get();
    }

    public static int wyrmMateRange() {
        return WYRM_MATE_RANGE.get();
    }

    public static int wyrmLayReach() {
        return WYRM_LAY_REACH.get();
    }

    public static int crowd() {
        return CROWD.get();
    }

    public static int xpMin() {
        return XP_MIN.get();
    }

    public static int xpMax() {
        return Math.max(XP_MIN.get(), XP_MAX.get());
    }

    public static int temptRange() {
        return TEMPT_RANGE.get();
    }

    public static int followRange() {
        return FOLLOW_RANGE.get();
    }

    public static float head() {
        return HEAD.get().floatValue();
    }

    /** 0 while breeding is off. */
    public static int heartFood() {
        return ENABLED.get() ? HEART_FOOD.get() : 0;
    }

    public static int heartTicks() {
        return HEART_TICKS.get();
    }

    public static int heartRest() {
        return HEART_REST.get();
    }

    /** 0 while breeding is off. */
    public static int wyrmCrowd() {
        return ENABLED.get() ? WYRM_CROWD.get() : 0;
    }
}
