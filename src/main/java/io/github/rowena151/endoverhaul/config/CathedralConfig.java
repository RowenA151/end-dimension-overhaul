package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Crystal Shelf's Crystal Cathedral (Dec 21) and its rim patches. In {@link EndOverhaulConfig}'s STARTUP spec under
 * {@code cathedral} (world gen reads it); kept in its own class so the big config file only gains a line.
 */
public final class CathedralConfig {
    private CathedralConfig() {}

    private static ModConfigSpec.IntValue CELL, SPIRE_MIN, SPIRE_MAX, SPLAY_MIN, SPLAY_MAX, STEPS, RIM_SCALE;
    private static ModConfigSpec.DoubleValue CHANCE, LAND, BUD, RIM_COVER;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The Crystal Cathedral (Dec 21): the Crystal Shelf's landmark, zero or one per patch. A tall abyss-cyan spire crowned with a",
                "grown Drift Crystal, splayed spires round it, a spiral of crystal and Suspended End Stone steps up to the crown, and the",
                "Undercroft in its base (a Void Slate room of budding walls under its own grown crystal, with an urn holding the prize).").push("cathedral");
        CELL = b.comment("One Cathedral at most per square of this many blocks (about a Shelf patch).").defineInRange("cell", 320, 64, 4096);
        CHANCE = b.comment("Chance a square has one at all (where it has a thick enough Shelf island), so some patches have none.").defineInRange("chance", 0.75, 0.0, 1.0);
        LAND = b.comment("Island height the Cathedral's middle needs (its thickest island in the square is picked).").defineInRange("minLand", 24.0, 0.0, 256.0);
        SPIRE_MIN = b.comment("Least height of the central spire.").defineInRange("spireMin", 22, 8, 40);
        SPIRE_MAX = b.comment("Greatest height of the central spire.").defineInRange("spireMax", 28, 8, 40);
        SPLAY_MIN = b.comment("Fewest splayed spires round it.").defineInRange("splayMin", 4, 0, 8);
        SPLAY_MAX = b.comment("Most splayed spires round it.").defineInRange("splayMax", 6, 0, 8);
        STEPS = b.comment("Steps in the spiral up to the crown (crystal outside the crown's field, Suspended End Stone inside it).").defineInRange("stairSteps", 9, 0, 16);
        BUD = b.comment("Share of the Undercroft's inner wall faces that carry a Small Shelf Crystal Bud.").defineInRange("undercroftBudChance", 0.35, 0.0, 1.0);
        RIM_COVER = b.comment("Share of a Shelf island's rim tops laid in Void Slate (rim patches; 0: none).").defineInRange("rimCover", 0.45, 0.0, 1.0);
        RIM_SCALE = b.comment("Rough size of the rim patches, blocks.").defineInRange("rimScale", 10, 2, 128);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int cell() { return get(CELL, 320); }
    public static double chance() { return get(CHANCE, 0.75); }
    public static double minLand() { return get(LAND, 24.0); }
    public static int spireMin() { return Math.min(get(SPIRE_MIN, 22), get(SPIRE_MAX, 28)); }
    public static int spireMax() { return get(SPIRE_MAX, 28); }
    public static int splayMin() { return Math.min(get(SPLAY_MIN, 4), get(SPLAY_MAX, 6)); }
    public static int splayMax() { return get(SPLAY_MAX, 6); }
    public static int stairSteps() { return get(STEPS, 9); }
    public static double undercroftBudChance() { return get(BUD, 0.35); }
    public static double rimCover() { return get(RIM_COVER, 0.45); }
    public static int rimScale() { return get(RIM_SCALE, 10); }
}
