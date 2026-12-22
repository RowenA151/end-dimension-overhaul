package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The sky spawner's shared numbers ({@code skylife/SkySpawner}, docs/22), in {@link EndOverhaulConfig}'s STARTUP spec
 * under {@code skySpawns}. Each kind of flyer brings its own cap, chance and distances from its own section.
 */
public final class SkySpawnConfig {
    private SkySpawnConfig() {}

    private static ModConfigSpec.IntValue BELOW, UP_DOWN, TRIES, CAP_RANGE, PERCH_CLEAR;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Life in the open air of the sky biomes (docs/22): what every flyer's spawns share. None of them needs land.").push("skySpawns");
        BELOW = b.comment("Blocks under the sky biomes (skyLayer.biomeBottom) a player may be and still have flyers spawn near them.")
                .defineInRange("playerBelow", 16, 0, 256);
        UP_DOWN = b.comment("Most blocks over or under the player a flyer spawns (kept inside the sky biomes).").defineInRange("upDown", 28, 0, 128);
        TRIES = b.comment("Spots tried for open air each time a kind's chance comes up.").defineInRange("tries", 8, 1, 64);
        CAP_RANGE = b.comment("Blocks sideways round a player within which a kind's flyers count toward its cap.").defineInRange("capRange", 160, 16, 512);
        PERCH_CLEAR = b.comment("Blocks round the Elder Perch's nest that schools and flocks leave to the dragons.").defineInRange("perchClear", 48, 0, 256);
        b.pop();
    }

    private static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int playerBelow() { return safe(BELOW, 16); }
    public static int upDown() { return safe(UP_DOWN, 28); }
    public static int tries() { return safe(TRIES, 8); }
    public static int capRange() { return safe(CAP_RANGE, 160); }
    public static int perchClear() { return safe(PERCH_CLEAR, 48); }
}
