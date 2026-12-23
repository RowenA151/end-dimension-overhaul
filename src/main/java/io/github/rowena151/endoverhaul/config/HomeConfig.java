package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The blocks that make a stretch of the End a home (docs/08, Rowen 2026-12-23). In {@link EndOverhaulConfig}'s spec under {@code home}. */
public final class HomeConfig {
    private HomeConfig() {}

    private static ModConfigSpec.IntValue ANCHOR_RADIUS, ANCHOR_FALL, ANCHOR_BELOW, WARD_RADIUS, LOAM_REACH, LOAM_BONEMEAL;
    private static ModConfigSpec.DoubleValue LOAM_CHANCE, LOAM_THIN;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The blocks that make a stretch of the End a home (docs/08). They work in the End only.").push("home");
        ANCHOR_RADIUS = b.comment("A charged Void Anchor catches a player falling within this many blocks of it (0: never).").defineInRange("anchorRadius", 48, 0, 128);
        ANCHOR_FALL = b.comment("Blocks a player must have fallen before a Void Anchor catches them.").defineInRange("anchorMinFall", 20, 3, 256);
        ANCHOR_BELOW = b.comment("Blocks a falling player must be below a Void Anchor before it catches them.").defineInRange("anchorMinBelow", 8, 0, 128);
        WARD_RADIUS = b.comment("No hostile creature spawns by itself within this many blocks of a lit Ward Lantern (0: the lantern is only a light).")
                .defineInRange("wardRadius", 24, 0, 96);
        LOAM_REACH = b.comment("Most steps Living Loam spreads from the block a player set down (0: it never spreads).").defineInRange("loamReach", 6, 0, 7);
        LOAM_CHANCE = b.comment("Chance that a random tick of Living Loam tries to spread to one block beside it.").defineInRange("loamSpreadChance", 0.5, 0.0, 1.0);
        LOAM_THIN = b.comment("Chance that a step of the spread uses up two steps of its reach, which leaves a patch with a ragged edge.").defineInRange("loamThinning", 0.35, 0.0, 1.0);
        LOAM_BONEMEAL = b.comment("Walks a use of bone meal sends out from Living Loam; each turns at most one block.").defineInRange("loamBonemealTries", 12, 0, 128);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int anchorRadius() { return get(ANCHOR_RADIUS, 48); }
    public static int anchorMinFall() { return get(ANCHOR_FALL, 20); }
    public static int anchorMinBelow() { return get(ANCHOR_BELOW, 8); }
    public static int wardRadius() { return get(WARD_RADIUS, 24); }
    public static int loamReach() { return get(LOAM_REACH, 6); }
    public static double loamSpreadChance() { return get(LOAM_CHANCE, 0.5); }
    public static double loamThinning() { return get(LOAM_THIN, 0.35); }
    public static int loamBonemealTries() { return get(LOAM_BONEMEAL, 12); }
}
