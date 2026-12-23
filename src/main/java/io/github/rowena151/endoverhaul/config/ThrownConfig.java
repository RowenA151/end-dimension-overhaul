package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** What a hard blow does to the End's walkers (Rowen 2026-12-23). STARTUP, under {@code thrown}. */
public final class ThrownConfig {
    private ThrownConfig() {}

    private static ModConfigSpec.DoubleValue SPEED, ROCK;
    private static ModConfigSpec.IntValue DOWN, REST, TUMBLE, PUSH;

    static void define(ModConfigSpec.Builder b) {
        b.comment("End creatures thrown by a hard blow: walkers go down, flyers and swimmers tumble.").push("thrown");
        SPEED = b.comment("Blocks a tick a blow has to throw one at to put it down (a plain hit: 0.4, a sprinting one: about 0.7, less what it resists). 0: nothing does.").defineInRange("downFromSpeed", 0.45, 0.0, 100.0);
        DOWN = b.comment("Ticks it then takes to get up: it neither walks nor strikes meanwhile.").defineInRange("downTicks", 16, 1, 200);
        REST = b.comment("Ticks after going down before it can be put down again.").defineInRange("restTicks", 80, 0, 72000);
        TUMBLE = b.comment("Ticks a hard blow leaves one that flies or swims tumbling: it neither steers nor strikes meanwhile.").defineInRange("tumbleTicks", 24, 1, 200);
        PUSH = b.comment("Ticks a plain blow keeps one that flies or swims from steering.").defineInRange("pushTicks", 8, 0, 200);
        ROCK = b.comment("Health a blow has to take from one too heavy to throw (Yoked, Custodian, Ingestor, Shellward) for it to be seen to rock it.").defineInRange("rockFromHealth", 4.0, 0.0, 1024.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double downFromSpeed() { return get(SPEED, 0.45); }
    public static double rockFromHealth() { return get(ROCK, 4.0); }
    public static int downTicks() { return get(DOWN, 16); }
    public static int tumbleTicks() { return get(TUMBLE, 24); }
    public static int pushTicks() { return get(PUSH, 8); }
    public static int restTicks() { return get(REST, 80); }
}
