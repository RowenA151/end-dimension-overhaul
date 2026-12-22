package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** How the biomes' beds sit with the music, and the weather with a roof (docs/16), in {@link EndOverhaulConfig}'s spec, section {@code sound}. */
public final class AmbienceConfig {
    private AmbienceConfig() {}

    static final double UNDER_MUSIC_DEFAULT = 0.45, EASE_SECONDS_DEFAULT = 3.0, STORM_UNDER_ROOF_DEFAULT = 0.2;
    static final int ROOF_REACH_DEFAULT = 24;

    private static ModConfigSpec.DoubleValue UNDER_MUSIC, EASE_SECONDS, STORM_UNDER_ROOF;
    private static ModConfigSpec.IntValue ROOF_REACH;

    static void define(ModConfigSpec.Builder b) {
        UNDER_MUSIC = b.comment("While music plays in the End, a biome's ambient bed drops to this share of its volume, so it never fights the tune. 1: no change.")
                .defineInRange("bedUnderMusic", UNDER_MUSIC_DEFAULT, 0.0, 1.0);
        EASE_SECONDS = b.comment("Seconds the bed takes to make room for the music, and to come back after it.").defineInRange("bedEaseSeconds", EASE_SECONDS_DEFAULT, 0.05, 60.0);
        STORM_UNDER_ROOF = b.comment("How much of a Dragon Storm's sound is left in a cave or under a roof. Ember Fall and Mote Swarms are not heard there at all.")
                .defineInRange("stormUnderRoof", STORM_UNDER_ROOF_DEFAULT, 0.0, 1.0);
        ROOF_REACH = b.comment("Rock up to this many blocks overhead counts as a roof for the weather's sounds.").defineInRange("roofReach", ROOF_REACH_DEFAULT, 1, 64);
    }

    public static float bedUnderMusic() {
        return (float) EndOverhaulConfig.safeD(UNDER_MUSIC, UNDER_MUSIC_DEFAULT);
    }

    public static float stormUnderRoof() {
        return (float) EndOverhaulConfig.safeD(STORM_UNDER_ROOF, STORM_UNDER_ROOF_DEFAULT);
    }

    public static int roofReach() {
        return EndOverhaulConfig.safe(ROOF_REACH, ROOF_REACH_DEFAULT);
    }

    public static float bedEaseSeconds() {
        return (float) EndOverhaulConfig.safeD(EASE_SECONDS, EASE_SECONDS_DEFAULT);
    }
}
