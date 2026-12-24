package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The small trial dungeon under some End Cities ({@code structure.CityUndercroftPiece}, docs/10). In {@link EndOverhaulConfig}'s STARTUP
 * spec under {@code undercroft} (world gen reads it). Its waves are the {@code city_undercroft_*} dungeon themes.
 */
public final class UndercroftConfig {
    private UndercroftConfig() {}

    private static ModConfigSpec.DoubleValue CHANCE, ROCK, SECOND, SEEP;
    private static ModConfigSpec.IntValue TRIES, SIDES_MIN, SIDES_MAX, SHULKERS, FALLS;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The undercroft: a small dungeon under some End Cities, down a stair in the middle of the base floor: halls, side rooms with lesser vaults, and a Trial chamber or two.").push("undercroft");
        CHANCE = b.comment("Chance that an End City has one, where the island under it is thick enough (0: none generate).").defineInRange("chance", 0.55, 0.0, 1.0);
        ROCK = b.comment("Least share of each room's place that must be rock already; what is open round it is walled off with End Stone, and a city on thinner ground goes without.").defineInRange("solidGround", 0.6, 0.0, 1.0);
        SECOND = b.comment("Chance that it leads on to a second Trial chamber (where there is room for it).").defineInRange("secondChamberChance", 0.2, 0.0, 1.0);
        SIDES_MIN = b.comment("Fewest side rooms (the first always holds a Cracked Vault).").defineInRange("minSideRooms", 1, 1, 8);
        SIDES_MAX = b.comment("Most side rooms.").defineInRange("maxSideRooms", 3, 1, 8);
        TRIES = b.comment("Layouts tried each way the stair could lead before a city goes without.").defineInRange("layoutTries", 4, 1, 32);
        SHULKERS = b.comment("Shulkers asleep in a roost, one of the side rooms, under a living city.").defineInRange("roostShulkers", 1, 0, 4);
        SEEP = b.comment("Under a Decaying City: share of the floor along the walls where Void Tears have come up through it (0: none).").defineInRange("seepShare", 0.4, 0.0, 1.0);
        FALLS = b.comment("Under a Decaying City: places in each Trial chamber where the roof has come down, off the ways and clear of the fight (fewer where there is no room).").defineInRange("roofFalls", 2, 0, 8);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double chance() { return get(CHANCE, 0.55); }
    public static double solidGround() { return get(ROCK, 0.6); }
    public static double secondChamberChance() { return get(SECOND, 0.2); }
    public static int minSideRooms() { return get(SIDES_MIN, 1); }
    public static int maxSideRooms() { return Math.max(minSideRooms(), get(SIDES_MAX, 3)); }
    public static int tries() { return get(TRIES, 4); }
    public static int roostShulkers() { return get(SHULKERS, 1); }
    public static double seep() { return get(SEEP, 0.4); }
    public static int roofFalls() { return get(FALLS, 2); }
}
