package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The End's music (docs/16), in {@link EndOverhaulConfig}'s STARTUP spec under {@code sound.music}. */
public final class MusicConfig {
    private MusicConfig() {}

    private static ModConfigSpec.IntValue MIN, MAX, QUIET_MIN, QUIET_MAX, DOMAIN_SHARE, NO_REPEAT, AFTER, AFTER_WITHIN, LEAVE, FADE, RANGE, GAP_MIN, GAP_MAX, REPEAT, DUCK_TICKS;
    private static ModConfigSpec.DoubleValue CHANCE, DUCK, VOLUME;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Which piece plays, how often, and the short phrases creatures and items bring in.").push("music");
        MIN = b.comment("Fewest ticks between two pieces.").defineInRange("minDelay", 3000, 0, 720000);
        MAX = b.comment("Most ticks between two pieces.").defineInRange("maxDelay", 10800, 0, 720000);
        QUIET_MIN = b.comment("Fewest ticks between two pieces in a quiet place (a withered grove, the First's land, the Hushed Shoals).").defineInRange("quietMinDelay", 9600, 0, 720000);
        QUIET_MAX = b.comment("Most ticks between two pieces in a quiet place.").defineInRange("quietMaxDelay", 24000, 0, 720000);
        DOMAIN_SHARE = b.comment("In a living domain its own pieces join the biome's; how many times their usual weight they count.").defineInRange("domainShare", 2, 0, 100);
        NO_REPEAT = b.comment("How many of the last pieces don't come back while there are others to play.").defineInRange("noRepeat", 3, 0, 100);
        AFTER = b.comment("Ticks of silence between the end of the fight's music and the piece that follows a dragon's death.").defineInRange("afterDelay", 60, 0, 6000);
        AFTER_WITHIN = b.comment("Ticks after a dragon's death within which that piece may still begin.").defineInRange("afterWithin", 1200, 0, 72000);
        LEAVE = b.comment("Ticks a piece plays on after you leave the places it belongs to, before it fades out.").defineInRange("leaveTicks", 900, 0, 72000);
        FADE = b.comment("Ticks a piece takes to fade out.").defineInRange("fadeTicks", 160, 1, 6000);
        RANGE = b.comment("Blocks within which a creature can bring in its phrase.").defineInRange("phraseRange", 32, 0, 128);
        GAP_MIN = b.comment("Fewest ticks between two phrases.").defineInRange("phraseMinGap", 1200, 0, 720000);
        GAP_MAX = b.comment("Most ticks between two phrases.").defineInRange("phraseMaxGap", 4800, 0, 720000);
        REPEAT = b.comment("Ticks before the same phrase can come again.").defineInRange("phraseRepeat", 9600, 0, 720000);
        CHANCE = b.comment("Chance a second that a phrase whose time has come starts. 0 turns phrases off.").defineInRange("phraseChance", 0.07, 0.0, 1.0);
        VOLUME = b.comment("How loud a phrase is.").defineInRange("phraseVolume", 0.8, 0.0, 1.0);
        DUCK = b.comment("How loud the piece underneath stays while a phrase plays.").defineInRange("duck", 0.65, 0.0, 1.0);
        DUCK_TICKS = b.comment("Ticks the piece underneath takes to step back and to return.").defineInRange("duckTicks", 60, 1, 1200);
        b.pop();
    }

    private static int i(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v.get();
        } catch (IllegalStateException | NullPointerException e) {
            return fallback;
        }
    }

    private static double d(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v.get();
        } catch (IllegalStateException | NullPointerException e) {
            return fallback;
        }
    }

    public static int minDelay(boolean quiet) { return quiet ? i(QUIET_MIN, 9600) : i(MIN, 3000); }
    public static int maxDelay(boolean quiet) { return Math.max(minDelay(quiet), quiet ? i(QUIET_MAX, 24000) : i(MAX, 10800)); }
    public static int domainShare() { return i(DOMAIN_SHARE, 2); }
    public static int noRepeat() { return i(NO_REPEAT, 3); }
    public static int afterDelay() { return i(AFTER, 60); }
    public static int afterWithin() { return i(AFTER_WITHIN, 1200); }
    public static int leaveTicks() { return i(LEAVE, 900); }
    public static int fadeTicks() { return i(FADE, 160); }
    public static int phraseRange() { return i(RANGE, 32); }
    public static int phraseMinGap() { return i(GAP_MIN, 1200); }
    public static int phraseMaxGap() { return Math.max(phraseMinGap(), i(GAP_MAX, 4800)); }
    public static int phraseRepeat() { return i(REPEAT, 9600); }
    public static double phraseChance() { return d(CHANCE, 0.07); }
    public static float phraseVolume() { return (float) d(VOLUME, 0.8); }
    public static float duck() { return (float) d(DUCK, 0.65); }
    public static int duckTicks() { return i(DUCK_TICKS, 60); }
}
