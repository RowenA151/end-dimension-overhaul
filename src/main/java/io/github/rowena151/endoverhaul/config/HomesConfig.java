package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * How creatures come back to their nests (Rowen 2026-12-23: they keep coming back, until a player destroys what brings
 * them back). In {@link EndOverhaulConfig}'s STARTUP spec under {@code homes}.
 */
public final class HomesConfig {
    private HomesConfig() {}

    /** Ticks between two random ticks of one block at vanilla's randomTickSpeed (3 of a section's 4,096 blocks a tick). */
    private static final double RANDOM_TICK = 4096 / 3.0;

    private static ModConfigSpec.IntValue MOTH_RETURN, MOTH_HATCH, SAC_EGG;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Nests and what brings their creatures back. A wild nest makes up its losses slowly; one a player set down never does by itself.").push("homes");
        MOTH_RETURN = b.comment("Ticks a Lantern Hollow's roost takes to make up for one moth that was killed or taken away (one in-game day). Moths that only strayed are back sooner (roostRestockTicks).")
                .defineInRange("mothReturnTicks", 24000, 20, 10000000);
        MOTH_HATCH = b.comment("Average ticks between hatchings in a roost with 2 or more moths and a chorus flower near, wild or not.").defineInRange("mothHatchTicks", 24000, 20, 10000000);
        SAC_EGG = b.comment("Average ticks a wild Crawler Sac takes to grow back one egg.").defineInRange("sacEggTicks", 24000, 1400, 10000000);
        b.pop();
    }

    private static int get(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int mothReturnTicks() { return get(MOTH_RETURN, 24000); }
    public static int mothHatchTicks() { return get(MOTH_HATCH, 24000); }
    /** The chance on each random tick that a wild sac grows back an egg. */
    public static double sacEggChance() { return RANDOM_TICK / get(SAC_EGG, 24000); }
}
