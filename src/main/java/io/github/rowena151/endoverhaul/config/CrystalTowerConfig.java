package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The crystal towers (change plan Dec 21, dragon track): which pillar is which tower, and how hard a tower's crystal
 * blows. In {@link EndOverhaulConfig}'s STARTUP spec under {@code crystalTowers}; its own class so the big config file
 * only gains a line.
 */
public final class CrystalTowerConfig {
    private CrystalTowerConfig() {}

    private static ModConfigSpec.IntValue KEYSTONES, GUARDS;
    private static ModConfigSpec.DoubleValue RUINED, BLAST;
    private static ModConfigSpec.BooleanValue BLAST_BLOCKS;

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
}
