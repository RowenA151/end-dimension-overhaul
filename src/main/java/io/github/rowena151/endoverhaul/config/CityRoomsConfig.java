package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The End Cities' own rooms (docs/10). In {@link EndOverhaulConfig}'s STARTUP spec under {@code cityRooms} (world gen reads it). */
public final class CityRoomsConfig {
    private CityRoomsConfig() {}

    private static ModConfigSpec.DoubleValue HALL, BEAMS_DEAD, WORKSHOP, GALLERY, LAMP, YARD;
    private static ModConfigSpec.IntValue WORKSHOP_STILLED, GALLERY_SHULKERS;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Rooms an End City has beside the game's own.").push("cityRooms");
        HALL = b.comment("Chance the wide tower of an End City ends in the Custodian's hall, two floors high, instead of the game's low top room.",
                "Where a hall can't go without meeting the rest of the city, the city is laid out anew.").defineInRange("custodianHall", 1.0, 0.0, 1.0);
        BEAMS_DEAD = b.comment("Share of a Decaying City's whole towers whose beam has died too, so Chorus Ladders do its work. A broken tower's always has.").defineInRange("beamsDead", 0.5, 0.0, 1.0);
        WORKSHOP = b.comment("Chance the house a city starts from has the Stilled's workshop, one high room, for its two upper storeys.").defineInRange("workshop", 0.5, 0.0, 1.0);
        WORKSHOP_STILLED = b.comment("How many of the Stilled work in one.").defineInRange("workshopStilled", 2, 0, 3);
        GALLERY = b.comment("Chance a house of three storeys past a bridge has the Shulkers' gallery, one high room round a vault, for its two upper ones.").defineInRange("gallery", 0.5, 0.0, 1.0);
        GALLERY_SHULKERS = b.comment("How many Shulkers sit in one, each at a height of its own.").defineInRange("galleryShulkers", 5, 0, 5);
        LAMP = b.comment("Chance a stretch of slim tower with room round it carries a Wick's lamp room (one to a tower at most).").defineInRange("lampRoom", 0.7, 0.0, 1.0);
        YARD = b.comment("Chance a city has the yard of the Yoked before its door, where the ground is level enough for one.").defineInRange("yokedYard", 0.85, 0.0, 1.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double beamsDead() { return get(BEAMS_DEAD, 0.5); }
    public static double workshop() { return get(WORKSHOP, 0.5); }
    public static int workshopStilled() { return get(WORKSHOP_STILLED, 2); }
    public static double gallery() { return get(GALLERY, 0.5); }
    public static int galleryShulkers() { return get(GALLERY_SHULKERS, 5); }
    public static double lampRoom() { return get(LAMP, 0.7); }
    public static double yokedYard() { return get(YARD, 0.85); }
    public static double custodianHall() { return get(HALL, 1.0); }
}
