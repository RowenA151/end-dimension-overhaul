package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * {@code /endoverhaul spawn} (admin): builds a structure's pieces at a chosen spot. In {@link EndOverhaulConfig}'s STARTUP
 * spec under {@code spawnCommand}; kept in its own class so the big config file only gains a line.
 */
public final class SpawnConfig {
    private SpawnConfig() {}

    private static ModConfigSpec.IntValue MAX_CHUNKS;
    private static ModConfigSpec.BooleanValue REGISTER;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("/endoverhaul spawn: places one of the mod's structures (or any other structure) at a spot, from chat.").push("spawnCommand");
        MAX_CHUNKS = b.comment("Most chunks one spawn may touch; a structure reaching more is refused (each one is loaded, and generated if new).")
                .defineInRange("maxChunks", 64, 1, 4096);
        REGISTER = b.comment("Whether a spawned structure is written into its chunks as a structure start, so what looks for the structure",
                "(the Peeled round a quarry, cairns at a well, mobs that spawn in structures) finds it. Never over a start already there.")
                .define("registerStart", true);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int maxChunks() { return get(MAX_CHUNKS, 64); }
    public static boolean registerStart() { return get(REGISTER, true); }
}
