package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The crystal towers (change plan Dec 21, dragon track): which pillar is which tower, and how hard a tower's crystal
 * blows. In {@link EndOverhaulConfig}'s STARTUP spec under {@code crystalTowers}; its own class so the big config file
 * only gains a line.
 */
public final class CrystalTowerConfig {
    private CrystalTowerConfig() {}

    private static ModConfigSpec.IntValue KEYSTONES, GUARDS, CRYSTAL_SPACING;
    private static ModConfigSpec.DoubleValue RUINED, BLAST;
    private static ModConfigSpec.BooleanValue BLAST_BLOCKS, LAMPS, CROWN, LIFT;

    private static ModConfigSpec.IntValue COURSES, CASING;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The crystal towers round each Eyrie perch: A caged ladder spires (the standard), B ruined stair pillars, C watchtowers.",
                "New worlds (and newly generated Eyries) only.").push("crystalTowers");
        KEYSTONES = b.comment("How many of each Eyrie's tallest pillars are watchtowers (C): a guarded balcony halfway, a cage at the top.")
                .defineInRange("keystones", 1, 0, 20);
        RUINED = b.comment("Share of the other pillars that are ruined stair pillars (B, crystal open on its ledge); the rest are caged ladder spires (A).")
                .defineInRange("ruinedShare", 0.3, 0.0, 1.0);
        GUARDS = b.comment("Shulkers guarding a watchtower's balcony.").defineInRange("watchtowerGuards", 2, 0, 2);
        BLAST = b.comment("Explosion strength of a tower's own crystal when it is broken (vanilla 6, which kills whoever climbed to it; 2 hurts badly up close).",
                "Crystals players set down keep vanilla's.").defineInRange("towerCrystalBlast", 2.0, 0.0, 6.0);
        BLAST_BLOCKS = b.comment("Whether a tower crystal's blast breaks blocks (off: the towers survive the fight for Chain Anchors and cover).")
                .define("towerCrystalBlastBreaksBlocks", false);
        LAMPS = b.comment("Whether the towers carry Teal Void Froglights: one a side under the collar and one over the caged crystal (a ruined",
                "pillar keeps two in its highest rune band).").define("towerLamps", true);
        CRYSTAL_SPACING = b.comment("Blocks between the glowing Upfall Crystals set into a tower's face beside its lift (0: none; a ruin has lost half).")
                .defineInRange("liftCrystalSpacing", 9, 0, 64);
        LIFT = b.comment("Whether each tower has a gravity crystal (an Upfall Cluster) at its foot whose beam carries players up to the top.")
                .define("towerLift", true);
        CROWN = b.comment("Whether a standing tower's top is crowned: a crenellated parapet over the collar with End Rod finials, and an End Rod",
                "spike on the cage's roof (the silhouette that reads from 100 blocks and more).").define("towerCrown", true);
        COURSES = b.comment("Blocks between the pale End Stone Brick courses round a standing tower's shaft (0: none).").defineInRange("towerCourseSpacing", 14, 0, 64);
        CASING = b.comment("How high the worn End Stone Brick casing round a tower's foot reaches at most (0: bare obsidian).").defineInRange("towerCasingHeight", 9, 0, 32);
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

    private static boolean safeB(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int keystones() { return safe(KEYSTONES, 1); }
    public static double ruinedShare() { return safeD(RUINED, 0.3); }
    public static int watchtowerGuards() { return safe(GUARDS, 2); }
    public static double towerCrystalBlast() { return safeD(BLAST, 2.0); }
    public static boolean towerCrystalBlastBreaksBlocks() { return safeB(BLAST_BLOCKS, false); }
    public static boolean towerLamps() { return safeB(LAMPS, true); }
    public static int liftCrystalSpacing() { return safe(CRYSTAL_SPACING, 9); }
    public static int towerCourseSpacing() { return safe(COURSES, 14); }
    public static int towerCasingHeight() { return safe(CASING, 9); }
    public static boolean towerLift() { return safeB(LIFT, true); }
    public static boolean towerCrown() { return safeB(CROWN, true); }
}
