package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Dragons fight fair (audit 2b, ticket A): any attack wakes a dragon and is blamed on a player, unowned blasts hit
 * softer, a dragon's health grows with the players fighting it and its kill pays each of them. In
 * {@link EndOverhaulConfig}'s STARTUP spec under {@code dragonCombat}; kept in its own class so the big config file only
 * gains a line.
 */
public final class DragonCombatConfig {
    private DragonCombatConfig() {}

    private static ModConfigSpec.BooleanValue ANY_PROVOKES, NO_ONE_NEAR;
    private static ModConfigSpec.IntValue MAX_FIGHTERS, SCALES_PER;
    private static ModConfigSpec.DoubleValue BLAME_RANGE, UNOWNED_SHARE, HEALTH_PER, XP_PER;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Dragons fight fair: no sleeping kills, and co-op fights scale. Applies to Eyrie and wild dragons (and to young dragons'",
                "call for their parent). No new phases and no new boss bars.").push("dragonCombat");
        ANY_PROVOKES = b.comment("Any attack wakes and provokes a dragon, not only a player's own blow: beds and respawn anchors going off,",
                "dispenser TNT and arrows, lava, a tamed pet. It is blamed on a player (see blameRange), who joins the fight as if they struck it.",
                "Off: only a player's own blow provokes (the old rule, which let a sleeping dragon be bombed to death).").define("anyDamageProvokes", true);
        BLAME_RANGE = b.comment("An attack no player made is blamed on the nearest player (not a spectator, not in creative) within this many blocks",
                "of the dragon's body or of the blast. They get its boss bar, its anger and, if it dies of it, the kill.")
                .defineInRange("blameRange", 32.0, 0.0, 256.0);
        UNOWNED_SHARE = b.comment("Share of its damage an explosion no player set off (a bed or respawn anchor, dispenser TNT) does to a dragon.",
                "Beds still work as a strategy, awake and at this strength.").defineInRange("unownedExplosionShare", 0.5, 0.0, 1.0);
        NO_ONE_NEAR = b.comment("Whether an attack with no player within blameRange to blame still hurts a dragon (at unownedExplosionShare).",
                "Off: it only wakes it, so a machine far from anyone can never wear a dragon down.").define("hurtWithNoOneNear", false);
        HEALTH_PER = b.comment("A dragon's health grows by this share of its own for each fighter past the first: max health is",
                "health x (1 + healthPerFighter x (fighters - 1)), keeping the share of health it had. It never shrinks mid fight;",
                "once no fighter is left and it calms down it goes back to its own.").defineInRange("healthPerFighter", 0.35, 0.0, 4.0);
        MAX_FIGHTERS = b.comment("Most fighters counted for its health and its kill's rewards.").defineInRange("maxFighters", 4, 1, 64);
        XP_PER = b.comment("A dragon's kill XP (Eyrie or wild) grows by this share for each fighter past the first (most maxFighters).")
                .defineInRange("xpPerFighter", 0.5, 0.0, 10.0);
        SCALES_PER = b.comment("Extra Dragon Scales a dragon's kill (Eyrie or wild) drops for each fighter past the first (most maxFighters).")
                .defineInRange("scalesPerFighter", 1, 0, 64);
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

    public static boolean anyDamageProvokes() { return safeB(ANY_PROVOKES, true); }
    public static double blameRange() { return safeD(BLAME_RANGE, 32.0); }
    public static double unownedExplosionShare() { return safeD(UNOWNED_SHARE, 0.5); }
    public static boolean hurtWithNoOneNear() { return safeB(NO_ONE_NEAR, false); }
    public static double healthPerFighter() { return safeD(HEALTH_PER, 0.35); }
    public static int maxFighters() { return safe(MAX_FIGHTERS, 4); }
    public static double xpPerFighter() { return safeD(XP_PER, 0.5); }
    public static int scalesPerFighter() { return safe(SCALES_PER, 1); }
}
