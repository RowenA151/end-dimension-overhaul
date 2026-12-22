package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The deep layer's sculk and its life (Rowen 2026-12-22), in the STARTUP spec under {@code deepLayer}: {@code hushed} and {@code life}. */
public final class HushedConfig {
    private HushedConfig() {}

    private static ModConfigSpec.IntValue DRIFTER_CAP;
    private static ModConfigSpec.DoubleValue SHARE, SCALE, COVER, PATCH, CATALYST, SENSOR, SHRIEKER, VEIN;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The Hushed Shoals (2026-12-22): stretches of the deep layer where sculk has taken the rock and the moss's light is gone.").push("hushed");
        SHARE = b.comment("Share of the deep layer that is Hushed Shoals (0: none).").defineInRange("share", 0.25, 0.0, 1.0);
        SCALE = b.comment("Size of one stretch, blocks.").defineInRange("scale", 190.0, 32.0, 2048.0);
        COVER = b.comment("Share of the rock there under sculk, in patches (tops, sides and undersides).").defineInRange("sculkCover", 0.62, 0.0, 1.0);
        PATCH = b.comment("Size of the sculk patches, blocks.").defineInRange("sculkPatchScale", 13.0, 1.0, 64.0);
        VEIN = b.comment("Chance rock at a patch's edge carries sculk veins.").defineInRange("veinChance", 0.55, 0.0, 1.0);
        CATALYST = b.comment("Chance a sculk top is a Sculk Catalyst.").defineInRange("catalystChance", 0.004, 0.0, 1.0);
        SENSOR = b.comment("Chance a sculk top carries a Sculk Sensor.").defineInRange("sensorChance", 0.012, 0.0, 1.0);
        SHRIEKER = b.comment("Chance a sculk top carries a Sculk Shrieker (it only shrieks: it never calls a Warden).").defineInRange("shriekerChance", 0.003, 0.0, 1.0);
        b.pop();
        b.comment("Creatures of the deep layer.").push("life");
        DRIFTER_CAP = b.comment("Most Void Drifters near a player who is down in the deep layer (elsewhere voidDrifter's own caps; the higher counts, and a cap of 0 there stays 0).").defineInRange("drifterCap", 12, 0, 64);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double share() { return get(SHARE, 0.25); }
    public static double scale() { return get(SCALE, 190.0); }
    public static double sculkCover() { return get(COVER, 0.62); }
    public static double sculkPatchScale() { return get(PATCH, 13.0); }
    public static double veinChance() { return get(VEIN, 0.55); }
    public static double catalystChance() { return get(CATALYST, 0.004); }
    public static double sensorChance() { return get(SENSOR, 0.012); }
    public static double shriekerChance() { return get(SHRIEKER, 0.003); }
    public static int drifterCap() { return get(DRIFTER_CAP, 12); }
}
