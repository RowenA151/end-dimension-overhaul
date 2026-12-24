package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class WaterKinConfig {
    private WaterKinConfig() {}

    private static ModConfigSpec.IntValue INTERVAL, TRIES, RANGE, FLOP_REACH, RAY_CAP, RAY_GROUP, WISP_CAP, WISP_GROUP, LANCE_CAP, LANCE_GROUP, STROKE, STING_EVERY;
    private static ModConfigSpec.DoubleValue RAY_HEALTH, WISP_HEALTH, LANCE_HEALTH;
    private static ModConfigSpec.IntValue SCARED, REST, SWIM, TOW_TICKS, STING_TICKS, TOSS_EVERY, COIL, LURK, HUNGER;
    private static ModConfigSpec.IntValue COVER, BELL_CAP, BELL_GROUP;
    private static ModConfigSpec.DoubleValue BELL_HEALTH, BELL_SPEED, BREATH_RANGE, BREATH_BELOW, RESCUE, SHELTER;
    private static ModConfigSpec.DoubleValue FLOP_SPEED, ROAM, DART, RAY_SPEED, TOW_SPEED, STIR, TOW_RANGE;
    private static ModConfigSpec.DoubleValue WISP_SPEED, WISP_RISE, WISP_SINK, WISP_SIZE, TOSS, STING;
    private static ModConfigSpec.DoubleValue LANCE_SPEED, STRIKE, HUNT, SHY;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The water kin (docs/21): sisters of the sky's Skyray, Moonfish, Puffwisp and Skylance that live in the Hanging Waters.").push("waterKin");
        INTERVAL = b.comment("Ticks between tries to bring some near a player in the Hanging Waters.").defineInRange("interval", 60, 1, 12000);
        TRIES = b.comment("Random spots tried each time.").defineInRange("tries", 10, 1, 256);
        RANGE = b.comment("How far from a player they come, blocks.").defineInRange("range", 56, 16, 112);
        FLOP_REACH = b.comment("One out on dry land flops back toward water this near, blocks (0: anywhere, as vanilla's fish).").defineInRange("flopReach", 6, 0, 16);
        FLOP_SPEED = b.comment("How far each flop carries it toward the water, blocks a tick.").defineInRange("flopSpeed", 0.2, 0.0, 1.0);
        RAY_CAP = b.comment("Tiderays near a player at most (0: none).").defineInRange("tiderayCap", 6, 0, 64);
        RAY_GROUP = b.comment("Tiderays in one group at most.").defineInRange("tiderayGroupMax", 4, 1, 16);
        BELL_CAP = b.comment("Bellfish near a player at most (0: none).").defineInRange("bellfishCap", 6, 0, 64);
        BELL_GROUP = b.comment("Bellfish in one group at most.").defineInRange("bellfishGroupMax", 3, 1, 16);
        BELL_HEALTH = b.comment("Bellfish's health.").defineInRange("bellfishHealth", 6.0, 1.0, 1024.0);
        WISP_CAP = b.comment("Deepwisps near a player at most (0: none).").defineInRange("deepwispCap", 4, 0, 64);
        WISP_GROUP = b.comment("Deepwisps in one group at most.").defineInRange("deepwispGroupMax", 2, 1, 16);
        LANCE_CAP = b.comment("Reedlances near a player at most (0: none).").defineInRange("reedlanceCap", 2, 0, 64);
        LANCE_GROUP = b.comment("Reedlances in one group at most.").defineInRange("reedlanceGroupMax", 1, 1, 16);
        RAY_HEALTH = b.comment("Tideray's health.").defineInRange("tiderayHealth", 8.0, 1.0, 1024.0);
        WISP_HEALTH = b.comment("Deepwisp's health.").defineInRange("deepwispHealth", 10.0, 1.0, 1024.0);
        LANCE_HEALTH = b.comment("Reedlance's health.").defineInRange("reedlanceHealth", 12.0, 1.0, 1024.0);
        ROAM = b.comment("How far off they pick the next place to swim to, blocks.").defineInRange("roam", 18.0, 4.0, 64.0);
        SCARED = b.comment("Ticks one flees after it, or one of its kind close by, is hurt.").defineInRange("scareTicks", 80, 0, 1200);
        DART = b.comment("How fast they flee, blocks a tick.").defineInRange("dartSpeed", 0.42, 0.05, 2.0);
        RAY_SPEED = b.comment("Tideray's speed, blocks a tick.").defineInRange("tideraySpeed", 0.13, 0.01, 1.0);
        TOW_SPEED = b.comment("Tideray's speed with a swimmer in its wake, blocks a tick.").defineInRange("towSpeed", 0.36, 0.01, 1.5);
        TOW_RANGE = b.comment("Swim this close to a swimming Tideray and its wake gives you Dolphin's Grace, blocks (0: never).").defineInRange("towRange", 3.5, 0.0, 16.0);
        TOW_TICKS = b.comment("Ticks of Dolphin's Grace its wake gives, renewed while you stay in it.").defineInRange("towTicks", 60, 6, 1200);
        REST = b.comment("Ticks a Tideray lies on a reef, on average.").defineInRange("restTicks", 400, 20, 24000);
        SWIM = b.comment("Ticks a Tideray swims between two rests, on average.").defineInRange("swimTicks", 700, 20, 24000);
        STIR = b.comment("How close a player (not sneaking) comes before a resting Tideray lifts off, blocks.").defineInRange("stirRange", 3.0, 0.0, 16.0);
        BELL_SPEED = b.comment("Bellfish's speed, blocks a tick.").defineInRange("bellfishSpeed", 0.07, 0.01, 1.0);
        BREATH_RANGE = b.comment("How near a Bellfish gives a swimmer its air, blocks.").defineInRange("breathRange", 2.5, 0.0, 8.0);
        BREATH_BELOW = b.comment("Share of your air under which it does (0: never).").defineInRange("breathBelow", 0.6, 0.0, 1.0);
        RESCUE = b.comment("How far off a full Bellfish notices a swimmer short of air and comes, blocks.").defineInRange("rescueRange", 8.0, 0.0, 32.0);
        SHELTER = b.comment("How far off a frightened Bellfish looks for a Deepwisp to hide under, blocks.").defineInRange("shelterRange", 16.0, 0.0, 48.0);
        WISP_SPEED = b.comment("Deepwisp's drift, blocks a tick.").defineInRange("deepwispSpeed", 0.015, 0.0, 0.5);
        WISP_RISE = b.comment("How fast a stroke lifts it, blocks a tick.").defineInRange("deepwispRise", 0.09, 0.0, 1.0);
        WISP_SINK = b.comment("How fast it sinks between strokes, blocks a tick.").defineInRange("deepwispSink", 0.022, 0.0, 0.5);
        STROKE = b.comment("Ticks between two strokes of its bell at least.").defineInRange("strokeEvery", 32, 13, 1200);
        WISP_SIZE = b.comment("Size of the biggest Deepwisps; the smallest are 0.8.").defineInRange("deepwispMaxSize", 1.6, 0.8, 4.0);
        TOSS = b.comment("Upward speed a Deepwisp throws a swimmer over its bell with, blocks a tick (0: never).").defineInRange("toss", 1.0, 0.0, 3.0);
        TOSS_EVERY = b.comment("Ticks between two throws.").defineInRange("tossEvery", 50, 5, 1200);
        STING = b.comment("Damage its threads do.").defineInRange("stingDamage", 1.0, 0.0, 20.0);
        STING_EVERY = b.comment("Ticks between two stings.").defineInRange("stingEvery", 25, 5, 1200);
        STING_TICKS = b.comment("Ticks of Slowness from a sting.").defineInRange("stingTicks", 40, 0, 1200);
        LANCE_SPEED = b.comment("Reedlance's speed, blocks a tick.").defineInRange("reedlanceSpeed", 0.12, 0.01, 1.0);
        STRIKE = b.comment("Speed of its strike, blocks a tick.").defineInRange("strikeSpeed", 0.75, 0.05, 2.0);
        HUNT = b.comment("How near a small fish must come for it to strike, blocks.").defineInRange("huntRange", 6.0, 0.0, 16.0);
        COVER = b.comment("How far off it looks for a stand of Void Tendrils to hang in, blocks. With none about it cruises and hunts as it goes.").defineInRange("coverRange", 20, 4, 48);
        COIL = b.comment("Ticks it draws back before a strike.").defineInRange("coilTicks", 12, 1, 100);
        LURK = b.comment("Ticks it hangs in one stand of tendrils, on average.").defineInRange("lurkTicks", 900, 20, 24000);
        HUNGER = b.comment("Ticks between two meals, on average.").defineInRange("hungerTicks", 2400, 20, 72000);
        SHY = b.comment("How close a player (not sneaking) comes before it slips away, blocks.").defineInRange("shyRange", 4.0, 0.0, 32.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int interval() { return get(INTERVAL, 60); }
    public static int tries() { return get(TRIES, 10); }
    public static double flopSpeed() { return get(FLOP_SPEED, 0.2); }
    public static int flopReach() { return get(FLOP_REACH, 6); }
    public static int range() { return get(RANGE, 56); }
    public static int tiderayCap() { return get(RAY_CAP, 6); }
    public static int tiderayGroupMax() { return get(RAY_GROUP, 4); }
    public static int bellfishCap() { return get(BELL_CAP, 6); }
    public static int bellfishGroupMax() { return get(BELL_GROUP, 3); }
    public static double bellfishSpeed() { return get(BELL_SPEED, 0.07); }
    public static double breathRange() { return get(BREATH_RANGE, 2.5); }
    public static double breathBelow() { return get(BREATH_BELOW, 0.6); }
    public static double rescueRange() { return get(RESCUE, 8.0); }
    public static double shelterRange() { return get(SHELTER, 16.0); }
    public static double bellfishHealth() { return get(BELL_HEALTH, 6.0); }
    public static int deepwispCap() { return get(WISP_CAP, 4); }
    public static int reedlanceCap() { return get(LANCE_CAP, 2); }
    public static int deepwispGroupMax() { return get(WISP_GROUP, 2); }
    public static int reedlanceGroupMax() { return get(LANCE_GROUP, 1); }
    public static double tiderayHealth() { return get(RAY_HEALTH, 8.0); }
    public static double deepwispHealth() { return get(WISP_HEALTH, 10.0); }
    public static double reedlanceHealth() { return get(LANCE_HEALTH, 12.0); }
    public static int strokeEvery() { return get(STROKE, 32); }
    public static int stingEvery() { return get(STING_EVERY, 25); }
    public static double roam() { return get(ROAM, 18.0); }
    public static int scareTicks() { return get(SCARED, 80); }
    public static double dartSpeed() { return get(DART, 0.42); }
    public static double tideraySpeed() { return get(RAY_SPEED, 0.13); }
    public static double towSpeed() { return get(TOW_SPEED, 0.36); }
    public static double towRange() { return get(TOW_RANGE, 3.5); }
    public static int towTicks() { return get(TOW_TICKS, 60); }
    public static int restTicks() { return get(REST, 400); }
    public static int swimTicks() { return get(SWIM, 700); }
    public static double stirRange() { return get(STIR, 3.0); }
    public static double deepwispSpeed() { return get(WISP_SPEED, 0.015); }
    public static double deepwispRise() { return get(WISP_RISE, 0.09); }
    public static double deepwispSink() { return get(WISP_SINK, 0.022); }
    public static double deepwispMaxSize() { return get(WISP_SIZE, 1.6); }
    public static double toss() { return get(TOSS, 1.0); }
    public static int tossEvery() { return get(TOSS_EVERY, 50); }
    public static double stingDamage() { return get(STING, 1.0); }
    public static int stingTicks() { return get(STING_TICKS, 40); }
    public static double reedlanceSpeed() { return get(LANCE_SPEED, 0.12); }
    public static double strikeSpeed() { return get(STRIKE, 0.75); }
    public static double huntRange() { return get(HUNT, 6.0); }
    public static int coverRange() { return get(COVER, 20); }
    public static int coilTicks() { return get(COIL, 12); }
    public static int lurkTicks() { return get(LURK, 900); }
    public static int hungerTicks() { return get(HUNGER, 2400); }
    public static double shyRange() { return get(SHY, 4.0); }
}
