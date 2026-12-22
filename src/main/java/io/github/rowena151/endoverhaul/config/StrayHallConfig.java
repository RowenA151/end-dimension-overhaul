package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The Strayed Halls (docs/21): the rare doorways in the cave biomes and the halls behind them. STARTUP, section {@code strayedHalls}. */
public final class StrayHallConfig {
    private StrayHallConfig() {}

    private static ModConfigSpec.BooleanValue ON;
    private static ModConfigSpec.DoubleValue CHANCE;
    private static ModConfigSpec.IntValue SPACING, FALL, LIGHT, PASSAGE, RELIEF;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Strayed Halls: now and then a cave biome (Weeping Grotto, Crystal Hollow, Lantern Hollow, Heart Hollow, Deep Breach) holds a",
                "doorway of the First that draws the air in. Behind it lies a hall of torn platforms joined only by doors, with a Trial Core at its end.").push("strayedHalls");
        ON = b.comment("Whether new caves may hold a doorway (doorways already there keep working).").define("enabled", true);
        CHANCE = b.comment("Chance that a cave holds one.").defineInRange("chance", 0.12, 0.0, 1.0);
        SPACING = b.comment("Blocks between two halls in the Dead Lattice dimension. Read when a world's first hall is made, then fixed for that world.")
                .defineInRange("hallSpacing", 512, 256, 4096);
        FALL = b.comment("Blocks under the lowest platform at which a falling player is put back on the first one.").defineInRange("fallDepth", 24, 8, 80);
        LIGHT = b.comment("Light a doorway gives.").defineInRange("doorLight", 8, 0, 15);
        PASSAGE = b.comment("Blocks before a doorway that are cut free where the island's own rock fills that part of the cave.").defineInRange("passage", 10, 0, 24);
        RELIEF = b.comment("Most blocks a hall's arena floor rises over or sinks under its core, each cave's in its own shape (0: flat). For halls not yet entered.").defineInRange("relief", 3, 0, 3);
        b.pop();
    }

    private static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean on() {
        try {
            return ON == null || ON.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public static double chance() {
        try {
            return CHANCE == null ? 0.12 : CHANCE.get();
        } catch (IllegalStateException e) {
            return 0.12;
        }
    }

    public static int hallSpacing() {
        return safe(SPACING, 512);
    }

    public static int fallDepth() {
        return safe(FALL, 24);
    }

    public static int passage() {
        return safe(PASSAGE, 10);
    }

    public static int relief() {
        return safe(RELIEF, 3);
    }

    public static int doorLight() {
        return safe(LIGHT, 8);
    }
}
