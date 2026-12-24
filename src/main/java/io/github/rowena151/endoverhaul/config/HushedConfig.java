package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The deep layer's sculk and its life (Rowen 2026-12-22), in the STARTUP spec under {@code deepLayer}: {@code hushed} and {@code life}. */
public final class HushedConfig {
    private HushedConfig() {}

    private static ModConfigSpec.IntValue DRIFTER_CAP, PEELED_CAP, PEELED_INTERVAL, PEELED_APART, FROG_CAP, FROG_INTERVAL, LIFE_TRIES, RING_TRAIL, CHARGE_REACH, CHARGE_PACE, CHARGE_WAIT;
    private static ModConfigSpec.DoubleValue SHARE, SCALE, COVER, PATCH, CATALYST, SENSOR, SHRIEKER, VEIN, RING, RING_SHOAL;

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
        RING = b.comment("Chance a shoal there, wide and level enough and with no Tearspout, holds a sunk ring of the First.").defineInRange("ringChance", 0.7, 0.0, 1.0);
        RING_SHOAL = b.comment("Least radius of such a shoal, blocks.").defineInRange("ringShoalMin", 11.0, 9.0, 64.0);
        RING_TRAIL = b.comment("How far from a sunk ring's empty place the slabs of the one that went away may lead, blocks (0: none).").defineInRange("ringTrail", 40, 0, 64);
        CHARGE_REACH = b.comment("How far from a sunk ring the sculk carries a player's noise to it, blocks (0: never).").defineInRange("chargeReach", 72, 0, 256);
        CHARGE_PACE = b.comment("Ticks such a charge takes for each block.").defineInRange("chargePace", 2, 1, 20);
        CHARGE_WAIT = b.comment("Least time between two charges from the same player, ticks.").defineInRange("chargeWait", 60, 1, 12000);
        b.pop();
        b.comment("Creatures of the deep layer.").push("life");
        DRIFTER_CAP = b.comment("Most Void Drifters near a player who is down in the deep layer (elsewhere voidDrifter's own caps; the higher counts, and a cap of 0 there stays 0).").defineInRange("drifterCap", 12, 0, 64);
        PEELED_CAP = b.comment("Most Peeled round a player who is down in the deep layer (0: none come there).").defineInRange("peeledCap", 5, 0, 64);
        PEELED_INTERVAL = b.comment("Ticks between tries to bring one out.").defineInRange("peeledInterval", 300, 20, 72000);
        PEELED_APART = b.comment("They keep at least this far apart as they appear, blocks: figures on far shoals, not a crowd.").defineInRange("peeledApart", 18, 0, 128);
        FROG_CAP = b.comment("Most Tear Frogs round such a player before no more come to the shoals' tear pools (0: none do).").defineInRange("frogCap", 3, 0, 64);
        FROG_INTERVAL = b.comment("Ticks between tries to bring one to a pool.").defineInRange("frogInterval", 200, 20, 72000);
        LIFE_TRIES = b.comment("Spots looked at in one try for a Peeled.").defineInRange("lifeTries", 6, 1, 64);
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
    public static double ringChance() { return get(RING, 0.7); }
    public static int ringTrail() { return get(RING_TRAIL, 40); }
    public static double ringShoal() { return get(RING_SHOAL, 11.0); }
    public static int chargeReach() { return get(CHARGE_REACH, 72); }
    public static int chargePace() { return get(CHARGE_PACE, 2); }
    public static int chargeWait() { return get(CHARGE_WAIT, 60); }
    public static int peeledCap() { return get(PEELED_CAP, 5); }
    public static int peeledInterval() { return get(PEELED_INTERVAL, 300); }
    public static int peeledApart() { return get(PEELED_APART, 18); }
    public static int frogCap() { return get(FROG_CAP, 3); }
    public static int frogInterval() { return get(FROG_INTERVAL, 200); }
    public static int lifeTries() { return get(LIFE_TRIES, 6); }
    public static int drifterCap() { return get(DRIFTER_CAP, 12); }
}
