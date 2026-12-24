package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** A Veilwing over the empty Eyrie of a slain dragon (docs/22), in {@link EndOverhaulConfig}'s STARTUP spec under {@code mourning}. */
public final class MourningConfig {
    private MourningConfig() {}

    private static ModConfigSpec.DoubleValue DAYS;
    private static ModConfigSpec.IntValue AFTER, RANGE, HEIGHT, LOW, LOW_TICKS, RADIUS, CALL;

    static void define(ModConfigSpec.Builder b) {
        b.comment("After an Eyrie's dragon is slain, its kin from the sky above comes to look: a Veilwing circles over the empty Eyrie (docs/22).").push("mourning");
        DAYS = b.comment("In-game days after the kill during which it comes (0: never).").defineInRange("days", 3.0, 0.0, 1000.0);
        AFTER = b.comment("Ticks after the kill before it comes.").defineInRange("after", 2400, 0, 72000);
        RANGE = b.comment("How near an Eyrie's perch a player has to be for it to be there, blocks.").defineInRange("range", 112, 16, 512);
        HEIGHT = b.comment("How high over the perch it circles, blocks.").defineInRange("height", 56, 8, 64);
        LOW = b.comment("How high over the perch it comes down to as it calls, blocks.").defineInRange("lowHeight", 30, 4, 64);
        LOW_TICKS = b.comment("Ticks it stays that low.").defineInRange("lowTicks", 200, 0, 72000);
        RADIUS = b.comment("How wide it circles, blocks.").defineInRange("radius", 44, 12, 128);
        CALL = b.comment("Ticks between its calls to the one that is gone.").defineInRange("callInterval", 700, 40, 72000);
        b.pop();
    }

    private static int i(ModConfigSpec.IntValue v, int d) {
        try {
            return v == null ? d : v.get();
        } catch (IllegalStateException e) {
            return d;
        }
    }

    private static double days() {
        try {
            return DAYS == null ? 3.0 : DAYS.get();
        } catch (IllegalStateException e) {
            return 3.0;
        }
    }

    public static long ticks() { return (long) (days() * 24000); }
    public static int after() { return i(AFTER, 2400); }
    public static int range() { return i(RANGE, 112); }
    public static int height() { return i(HEIGHT, 56); }
    public static int lowHeight() { return i(LOW, 30); }
    public static int lowTicks() { return i(LOW_TICKS, 200); }
    public static int radius() { return i(RADIUS, 44); }
    public static int callInterval() { return i(CALL, 700); }
}
