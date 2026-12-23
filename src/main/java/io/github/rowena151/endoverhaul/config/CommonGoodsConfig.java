package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The End's common goods put to use (Rowen 2026-12-23, "Send the weak end items changes"): the Vaulter Husk as food and fuel, Void Tendrils as
 * an item lift, the Dust Cake and the dish of each creature family. In {@link EndOverhaulConfig}'s STARTUP spec under {@code commonGoods}.
 */
public final class CommonGoodsConfig {
    private CommonGoodsConfig() {}

    private static ModConfigSpec.IntValue HUSK_BURN, HUSK_FED, HUSK_DIGS, HUSK_CHEW, HUSK_WEAVE, HUSK_CALL, CAKE_TICKS, CAKE_PLANTS, CAKE_RANGE, CAKE_DROP, SKEWER, BOIL, ROLL, SOUP, FILLET;
    private static ModConfigSpec.DoubleValue LIFT_SPEED;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("What the End's most common drops are good for (docs/12, \"Common goods\").").push("commonGoods");
        HUSK_BURN = b.comment("Ticks a Vaulter Husk burns in a furnace (a stick: 100).").defineInRange("huskBurnTicks", 100, 0, 32000);
        HUSK_FED = b.comment("Ticks a Scutter stays fed on a Vaulter Husk (on Chorus Fruit: smallLife.scutterFedTicks). 0: it takes none.")
                .defineInRange("huskScutterFedTicks", 2400, 0, 240000);
        HUSK_DIGS = b.comment("Finds a Scutter digs up on one Vaulter Husk (on Chorus Fruit: smallLife.scutterDigsPerMeal).").defineInRange("huskScutterDigs", 1, 1, 64);
        HUSK_CHEW = b.comment("Ticks a Chorus Crawler chews on a Vaulter Husk given to its crafted hive.").defineInRange("huskCrawlerChewTicks", 40, 1, 1200);
        HUSK_WEAVE = b.comment("Times faster the hive's next weave goes once a Vaulter Husk is eaten (it is also due at once). 0: hives take no husks.")
                .defineInRange("huskWeaveSpeed", 10, 0, 1000);
        HUSK_CALL = b.comment("Blocks from its hive a Chorus Crawler comes for a Vaulter Husk when none is at home.").defineInRange("huskCallRange", 12, 1, 48);
        LIFT_SPEED = b.comment("Blocks per second an item climbs a hanging Void Tendril to the container it hangs from. 0 turns the item lift off.")
                .defineInRange("tendrilLiftSpeed", 3.0, 0.0, 10.0);
        CAKE_TICKS = b.comment("Ticks between two layers a Dust Cake sheds.").defineInRange("dustCakeLayerTicks", 600, 1, 72000);
        CAKE_PLANTS = b.comment("Most plants one layer of a Dust Cake grows a step.").defineInRange("dustCakePlants", 3, 1, 64);
        CAKE_RANGE = b.comment("Blocks to each side a Dust Cake's dust drifts.").defineInRange("dustCakeRange", 4, 0, 16);
        CAKE_DROP = b.comment("Blocks down a Dust Cake's dust falls.").defineInRange("dustCakeDrop", 8, 1, 32);
        SKEWER = b.comment("Seconds of Haste from a Shellmeat Skewer.").defineInRange("skewerHasteSeconds", 30, 1, 3600);
        BOIL = b.comment("Seconds of Resistance from a Claw Boil.").defineInRange("boilResistanceSeconds", 15, 1, 3600);
        ROLL = b.comment("Seconds of Slow Falling from a Skyfin Roll.").defineInRange("rollSlowFallingSeconds", 90, 1, 3600);
        SOUP = b.comment("Seconds of Water Breathing from a Voidfish Soup.").defineInRange("soupWaterBreathingSeconds", 60, 1, 3600);
        FILLET = b.comment("Seconds of Speed from a Smoked Fillet.").defineInRange("filletSpeedSeconds", 20, 1, 3600);
        b.pop();
    }

    private static <T> T safe(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int huskBurnTicks() { return safe(HUSK_BURN, 100); }
    public static int huskScutterFedTicks() { return safe(HUSK_FED, 2400); }
    public static int huskScutterDigs() { return safe(HUSK_DIGS, 1); }
    public static int huskChewTicks() { return safe(HUSK_CHEW, 40); }
    public static int huskWeaveSpeed() { return safe(HUSK_WEAVE, 10); }
    public static int huskCallRange() { return safe(HUSK_CALL, 12); }
    /** Blocks per tick. */
    public static double tendrilLift() { return safe(LIFT_SPEED, 3.0) / 20; }
    public static int cakeTicks() { return safe(CAKE_TICKS, 600); }
    public static int cakePlants() { return safe(CAKE_PLANTS, 3); }
    public static int cakeRange() { return safe(CAKE_RANGE, 4); }
    public static int cakeDrop() { return safe(CAKE_DROP, 8); }
    public static int skewerHaste() { return safe(SKEWER, 30) * 20; }
    public static int boilResistance() { return safe(BOIL, 15) * 20; }
    public static int rollSlowFalling() { return safe(ROLL, 90) * 20; }
    public static int soupWaterBreathing() { return safe(SOUP, 60) * 20; }
    public static int filletSpeed() { return safe(FILLET, 20) * 20; }
}
