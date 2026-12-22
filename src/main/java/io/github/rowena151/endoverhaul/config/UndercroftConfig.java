package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The trial hall under some End Cities ({@code structure.CityUndercroftPiece}, docs/10). In {@link EndOverhaulConfig}'s STARTUP
 * spec under {@code undercroft} (world gen reads it). Its waves are the {@code city_undercroft_*} dungeon themes.
 */
public final class UndercroftConfig {
    private UndercroftConfig() {}

    private static ModConfigSpec.DoubleValue CHANCE, ROCK;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The undercroft: a hall with a Trial Core and a Trial Vault under some End Cities, down a stair in the middle of the base floor.").push("undercroft");
        CHANCE = b.comment("Chance that an End City has one, where the island under it is thick enough (0: none generate).").defineInRange("chance", 0.55, 0.0, 1.0);
        ROCK = b.comment("Least share of the ground sampled round the hall that must be solid; a city on thinner ground goes without.").defineInRange("solidGround", 0.75, 0.0, 1.0);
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
    public static double solidGround() { return get(ROCK, 0.75); }
}
