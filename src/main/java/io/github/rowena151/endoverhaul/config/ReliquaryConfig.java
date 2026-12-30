package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The Drowned Reliquary at a Deep Breach's landing, in the STARTUP spec under {@code deepBreach.reliquary}. */
public final class ReliquaryConfig {
    private ReliquaryConfig() {}

    private static ModConfigSpec.BooleanValue ON;
    private static ModConfigSpec.IntValue SINK, BAYS_MIN, BAYS_MAX, RADIUS, SACS;
    private static ModConfigSpec.DoubleValue SHARE, MOSS, LIT, STONES, ROOF, SHELL;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The Drowned Reliquary at about half of the breaches' landings: the First who would not leave their sinking island built it round their well,",
                "with a niche and a light for each of them that faded. A gallery of niches, a carvers' room, the domed well hall where the",
                "trial is fought, the room where the last of them sat, and the old front door. The breach broke in at the gallery's unfinished end.").push("reliquary");
        ON = b.comment("Whether Drowned Reliquaries are built at all.").define("enabled", true);
        SHARE = b.comment("Share of the breaches with one at their landing; the others have only the landing.").defineInRange("share", 0.5, 0.0, 1.0);
        SINK = b.comment("Blocks its floor lies under the landing slab's top (rubble leads down to it).").defineInRange("sink", 3, 1, 5);
        BAYS_MIN = b.comment("Fewest bays of niches down the gallery, four blocks each.").defineInRange("galleryBaysMin", 5, 4, 8);
        BAYS_MAX = b.comment("Most bays of niches down the gallery.").defineInRange("galleryBaysMax", 7, 4, 8);
        RADIUS = b.comment("The well hall's inner radius, blocks (a wave comes in 4 to 9 blocks from the core).").defineInRange("hallRadius", 11, 10, 12);
        SACS = b.comment("Crawler Sacs in a quiet reliquary (one under land that was dead when it was made).").defineInRange("quietSacs", 4, 0, 5);
        MOSS = b.comment("Share of the rock round it grown with Abyss Moss.").defineInRange("mossShare", 0.2, 0.0, 1.0);
        LIT = b.comment("Share of the oldest niches whose candles still burn under land that was made alive (fewer the newer the niche, none under quiet land).")
                .defineInRange("litShare", 0.75, 0.0, 1.0);
        STONES = b.comment("Chance of an End Stone block before each empty niche: Endermen still bring them.").defineInRange("carriedStones", 0.4, 0.0, 1.0);
        ROOF = b.comment("Chance that a bay of the gallery's roof has come down.").defineInRange("roofFall", 0.7, 0.0, 1.0);
        SHELL = b.comment("How much of the well hall's dome is left between its ribs (0: only the ribs).").defineInRange("domeLeft", 0.45, 0.0, 1.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double share() { return get(ON, true) ? get(SHARE, 0.5) : 0; }
    public static int sink() { return get(SINK, 3); }
    public static int baysMin() { return get(BAYS_MIN, 5); }
    public static int baysMax() { return Math.max(baysMin(), get(BAYS_MAX, 7)); }
    public static int hallRadius() { return get(RADIUS, 11); }
    public static int quietSacs() { return get(SACS, 4); }
    public static double moss() { return get(MOSS, 0.2); }
    public static double lit() { return get(LIT, 0.75); }
    public static double carriedStones() { return get(STONES, 0.4); }
    public static double roofFall() { return get(ROOF, 0.7); }
    public static double domeLeft() { return get(SHELL, 0.45); }
}
