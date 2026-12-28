package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.skylife.Heading;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The sky spawner's shared numbers ({@code skylife/SkySpawner}, docs/22), in {@link EndOverhaulConfig}'s STARTUP spec
 * under {@code skySpawns}. Each kind of flyer brings its own cap, chance and distances from its own section.
 */
public final class SkySpawnConfig {
    private SkySpawnConfig() {}

    private static ModConfigSpec.IntValue BELOW, UP_DOWN, TRIES, CAP_RANGE, PERCH_CLEAR, MOVING_NEAR;
    private static ModConfigSpec.DoubleValue MOVING_FROM, MOVING_FULL, MOVING_TRIES, MOVING_AHEAD, MOVING_SPREAD, MOVING_JUMP, BEHIND;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Life in the open air of the sky biomes (docs/22): what every flyer's spawns share. None of them needs land.").push("skySpawns");
        BELOW = b.comment("Blocks under the sky biomes (skyLayer.biomeBottom) a player may be and still have flyers spawn near them.")
                .defineInRange("playerBelow", 16, 0, 256);
        UP_DOWN = b.comment("Most blocks over or under the player a flyer spawns (kept inside the sky biomes).").defineInRange("upDown", 28, 0, 128);
        TRIES = b.comment("Spots tried for open air each time a kind's chance comes up.").defineInRange("tries", 8, 1, 64);
        CAP_RANGE = b.comment("Blocks sideways round a player within which a kind's flyers count toward its cap.").defineInRange("capRange", 160, 16, 512);
        PERCH_CLEAR = b.comment("Blocks round the Elder Perch's nest that schools and flocks leave to the dragons.").defineInRange("perchClear", 48, 0, 256);
        b.comment("Skyfish keep up with a player who flies on: tried for more often, mostly ahead of them, and a school left behind no longer takes up the room of the next.").push("moving");
        MOVING_FROM = b.comment("A player counts as flying on from this speed, blocks a tick sideways.").defineInRange("from", 0.3, 0.01, 10.0);
        MOVING_FULL = b.comment("The speed at which they get the most tries (a plain glide is about 1.2).").defineInRange("fullSpeed", 1.2, 0.05, 10.0);
        MOVING_TRIES = b.comment("How many times as often a school is tried for at that speed (1: no more often).").defineInRange("tries", 2.0, 1.0, 20.0);
        MOVING_AHEAD = b.comment("Share of those tries made ahead of them (the rest all round).").defineInRange("ahead", 0.65, 0.0, 1.0);
        MOVING_SPREAD = b.comment("Degrees to either side of their way that count as ahead for that.").defineInRange("aheadDegrees", 50.0, 0.0, 180.0);
        MOVING_NEAR = b.comment("Schools farther behind them than this many blocks no longer count toward the cap.").defineInRange("behindFrom", 48, 0, 512);
        BEHIND = b.comment("But with this many times the cap about, wherever they are, no more come.").defineInRange("mostAbout", 2.0, 1.0, 10.0);
        MOVING_JUMP = b.comment("A move of more blocks than this in one tick is a teleport, not flight.").defineInRange("jump", 10.0, 1.0, 100.0);
        b.pop();
        b.pop();
    }

    private static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double safeD(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static Heading.Params flight() {
        return new Heading.Params(safeD(MOVING_FROM, 0.3), safeD(MOVING_FULL, 1.2), safeD(MOVING_TRIES, 2.0), safeD(MOVING_AHEAD, 0.65), safeD(MOVING_SPREAD, 50.0), safe(MOVING_NEAR, 48));
    }

    public static double jump() { return safeD(MOVING_JUMP, 10.0); }
    public static double behind() { return safeD(BEHIND, 2.0); }
    public static int playerBelow() { return safe(BELOW, 16); }
    public static int upDown() { return safe(UP_DOWN, 28); }
    public static int tries() { return safe(TRIES, 8); }
    public static int capRange() { return safe(CAP_RANGE, 160); }
    public static int perchClear() { return safe(PERCH_CLEAR, 48); }
}
