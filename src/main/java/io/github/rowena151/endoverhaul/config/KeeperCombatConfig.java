package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Keeper hunt and the Keeper's fight reading true (audit 2026-12-19: structures ticket A, combat ticket C), in
 * {@link EndOverhaulConfig}'s STARTUP spec under {@code keeperCombat} and {@code keeperHunt}. Kept in its own class so
 * the big config file only gains a line.
 */
public final class KeeperCombatConfig {
    private KeeperCombatConfig() {}

    private static ModConfigSpec.DoubleValue SPREAD, LIFT, LAST_FLOOR, PULL, PULL_LIFT, SWEEP_KB, SWEEP_LIFT, SLAM_KB, SLAM_LIFT, PER_FIGHTER, COOP_RANGE,
            KEY_RANGE, VAULT_REACH, SURVEY_CHANCE, PULL_WIDTH, CREW_RANGE;
    private static ModConfigSpec.IntValue XP, SHELLWARD_XP, CHAINBOUND_XP, MAX_FIGHTERS, MAX_KEYS, SURVEY_SEARCH, SURVEY_CHECKS, SURVEY_SCALE, SURVEY_SKIP, PULL_WINDUP, PULL_LOCK, PUNCH_WINDUP, PUNCH_REST, REST_GUARD, REST_UNBOUND, REST_BARED, CREW_OPENING, CREW_PER_BOX;
    private static ModConfigSpec.BooleanValue SHELLWARD_PEACEFUL, KEY_PER_FIGHTER, GATE_NEEDS_FIGHT, SURVEY_PREVIEW, TAVERN_LIBRARY_KEY, CREW;

    /** Defines the sections; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The Threshold Keeper's fight, made readable (audit 2026-12-19): a fixed melee spread, no blow that skips a phase,",
                "knockback and XP as numbers, and more health when more players fight it. No new phases or bars.").push("keeperCombat");
        SPREAD = b.comment("Each melee blow deals keeper.attackDamage times (1 +/- this) at most (the iron golem's own roll is 50-150 %).")
                .defineInRange("meleeSpread", 0.15, 0.0, 1.0);
        LIFT = b.comment("Upward push of the Keeper's melee blow (the iron golem's fling).").defineInRange("meleeLift", 0.4, 0.0, 4.0);
        LAST_FLOOR = b.comment("Share of its health the Keeper keeps at least when a blow ends the Unbound phase, so the Bared Eye is always",
                "fought (never above keeper.phase3Health; a guard-phase blow likewise stops inside Unbound).").defineInRange("lastPhaseFloor", 0.15, 0.0, 1.0);
        CREW = b.comment("Whether the Shellless Shulkers that work the Keeper get out: one at each new phase, the last two when it falls.",
                "They fight nobody.").define("crewGetsOut", true);
        CREW_OPENING = b.comment("Ticks its arm hangs slack after one got out: it stands still, open as after a sweep.").defineInRange("crewOpening", 34, 0, 400);
        CREW_RANGE = b.comment("Blocks round it in which one that got out looks for a Shellward or a Shulker to squeeze in with.").defineInRange("crewRange", 24.0, 0.0, 64.0);
        CREW_PER_BOX = b.comment("How many of them one Shellward has room for.").defineInRange("crewPerBox", 2, 0, 8);
        XP = b.comment("XP the Keeper drops.").defineInRange("xp", 120, 0, 100000);
        PULL = b.comment("Horizontal strength of the chain pull's yank.").defineInRange("pullStrength", 1.6, 0.0, 8.0);
        PULL_WINDUP = b.comment("Ticks from its arm going back to the chain's haul. Its clip throws at 11 and hauls at 20.").defineInRange("pullWindup", 20, 2, 200);
        PULL_LOCK = b.comment("The chain is thrown this many ticks before it hauls, and stays where it was thrown: step aside.").defineInRange("pullLock", 9, 0, 200);
        PULL_WIDTH = b.comment("How near the thrown chain still catches: blocks across, over its whole length.").defineInRange("pullWidth", 2.0, 0.5, 16.0);
        PUNCH_WINDUP = b.comment("Ticks its fist is drawn back before a melee blow lands, on whoever is still in reach (at 8 no one steps clear in time).").defineInRange("punchWindup", 12, 0, 100);
        PUNCH_REST = b.comment("Ticks after a blow, landed or not, before any chain move may start.").defineInRange("punchRest", 6, 0, 200);
        REST_GUARD = b.comment("Ticks between two of its chain moves (pull, sweep, slam, glare) while it guards.").defineInRange("restGuard", 30, 0, 1200);
        REST_UNBOUND = b.comment("The same, unbound.").defineInRange("restUnbound", 24, 0, 1200);
        REST_BARED = b.comment("The same, with its Eye bared.").defineInRange("restBared", 16, 0, 1200);
        PULL_LIFT = b.comment("Upward part of the chain pull's yank.").defineInRange("pullLift", 0.5, 0.0, 4.0);
        SWEEP_KB = b.comment("Horizontal knockback of the chain sweep.").defineInRange("sweepKnockback", 1.4, 0.0, 8.0);
        SWEEP_LIFT = b.comment("Upward knockback of the chain sweep.").defineInRange("sweepLift", 0.4, 0.0, 4.0);
        SLAM_KB = b.comment("Horizontal knockback of the Chain Slam.").defineInRange("slamKnockback", 0.6, 0.0, 8.0);
        SLAM_LIFT = b.comment("Upward launch of the Chain Slam.").defineInRange("slamLift", 0.9, 0.0, 4.0);
        PER_FIGHTER = b.comment("Co-op: the Keeper's health is multiplied by 1 + this x (players - 1) when it wakes and as more players join",
                "(it keeps its share of health, so phases still line up; it never shrinks back). 0: no scaling.").defineInRange("healthPerFighter", 0.5, 0.0, 4.0);
        MAX_FIGHTERS = b.comment("Most players the co-op health counts.").defineInRange("maxFighters", 4, 1, 32);
        COOP_RANGE = b.comment("Players (not creative or spectator) within this many blocks of the Keeper when it wakes count as fighters;",
                "anyone who hurts it later counts too.").defineInRange("coopRange", 24.0, 1.0, 256.0);
        SHELLWARD_XP = b.comment("XP a Shellward drops.").defineInRange("shellwardXp", 10, 0, 10000);
        CHAINBOUND_XP = b.comment("XP a Chainbound Crawler drops.").defineInRange("chainboundXp", 7, 0, 10000);
        SHELLWARD_PEACEFUL = b.comment("Whether Shellwards stay on Peaceful (they stand shut at their posts) instead of vanishing like other monsters.")
                .define("shellwardStaysOnPeaceful", true);
        b.pop();

        b.comment("The Keeper hunt (audit 2026-12-19): Keeper's Survey maps lead to the Keeper's dungeons, every fighter wins a Threshold Key,",
                "and the vault gives a Rift Gate to each player who fought its Keeper. Distances are End blocks.").push("keeperHunt");
        KEY_PER_FIGHTER = b.comment("Whether a fallen Keeper drops a Threshold Key for each player who hurt it and is still near (each key only its",
                "fighter can pick up); false: one key for anyone.").define("keyPerFighter", true);
        MAX_KEYS = b.comment("Most Threshold Keys one Keeper drops.").defineInRange("maxKeys", 4, 1, 32);
        KEY_RANGE = b.comment("A fighter must be within this many blocks of the Keeper when it falls to win a key.").defineInRange("keyRange", 48.0, 1.0, 512.0);
        GATE_NEEDS_FIGHT = b.comment("Whether the Keeper's vault gives its Rift Gate only to players who fought that Keeper (each once); false:",
                "to every player who opens it (each once).").define("gateNeedsFight", true);
        VAULT_REACH = b.comment("A vault counts the fight of a Keeper whose post is within this many blocks of it.").defineInRange("vaultReach", 48.0, 4.0, 256.0);
        SURVEY_CHANCE = b.comment("Chance a Threshold Stronghold's chest holds a Keeper's Survey.").defineInRange("strongholdSurveyChance", 1.0, 0.0, 1.0);
        TAVERN_LIBRARY_KEY = b.comment("With the Dungeons and Taverns Stronghold Overhaul: one chest on the top gallery of each main",
                "stronghold's great library holds a Threshold Key. Off: the first key comes from a dungeon.").define("tavernLibraryKey", false);
        SURVEY_SEARCH = b.comment("How far from where it is found (in End blocks; an Overworld chest counts from its End position) a Keeper's Survey",
                "looks for a dungeon. Nothing found: the chest's survey is a Cluster Chart instead.").defineInRange("surveySearch", 12288, 512, 100000);
        SURVEY_CHECKS = b.comment("Most dungeon sites (nearest first, thinned from the seed alone) whose ground a survey checks from the noise;",
                "no chunk is generated or loaded.").defineInRange("surveyChecks", 8, 1, 64);
        SURVEY_SCALE = b.comment("The survey map's scale (0: 128 blocks across, 3: 1,024, 4: 2,048).").defineInRange("surveyScale", 3, 0, 4);
        SURVEY_SKIP = b.comment("The vault's survey skips any dungeon within this many blocks of the vault (its own), so it leads to the next.")
                .defineInRange("surveySkipOwn", 160, 0, 4096);
        SURVEY_PREVIEW = b.comment("Whether a new survey shows the islands round the dungeon (from the seed) before you explore.").define("surveyPreview", true);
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

    public static double meleeSpread() { return safeD(SPREAD, 0.15); }
    public static double meleeLift() { return safeD(LIFT, 0.4); }
    public static double lastPhaseFloor() { return safeD(LAST_FLOOR, 0.15); }
    public static int xp() { return safe(XP, 120); }
    public static double pullStrength() { return safeD(PULL, 1.6); }
    public static int pullWindup() { return safe(PULL_WINDUP, 20); }
    public static int pullLock() { return Math.min(pullWindup(), safe(PULL_LOCK, 9)); }
    public static double pullWidth() { return safeD(PULL_WIDTH, 2.0); }
    public static int punchWindup() { return safe(PUNCH_WINDUP, 12); }
    public static int punchRest() { return safe(PUNCH_REST, 6); }
    public static int restGuard() { return safe(REST_GUARD, 30); }
    public static int restUnbound() { return safe(REST_UNBOUND, 24); }
    public static boolean crewGetsOut() { return safeB(CREW, true); }
    public static int crewOpening() { return safe(CREW_OPENING, 34); }
    public static int crewPerBox() { return safe(CREW_PER_BOX, 2); }
    public static double crewRange() { return safeD(CREW_RANGE, 24.0); }
    public static int restBared() { return safe(REST_BARED, 16); }
    public static double pullLift() { return safeD(PULL_LIFT, 0.5); }
    public static double sweepKnockback() { return safeD(SWEEP_KB, 1.4); }
    public static double sweepLift() { return safeD(SWEEP_LIFT, 0.4); }
    public static double slamKnockback() { return safeD(SLAM_KB, 0.6); }
    public static double slamLift() { return safeD(SLAM_LIFT, 0.9); }
    public static double healthPerFighter() { return safeD(PER_FIGHTER, 0.5); }
    public static int maxFighters() { return safe(MAX_FIGHTERS, 4); }
    public static double coopRange() { return safeD(COOP_RANGE, 24.0); }
    public static int shellwardXp() { return safe(SHELLWARD_XP, 10); }
    public static int chainboundXp() { return safe(CHAINBOUND_XP, 7); }
    public static boolean shellwardStaysOnPeaceful() { return safeB(SHELLWARD_PEACEFUL, true); }
    public static boolean keyPerFighter() { return safeB(KEY_PER_FIGHTER, true); }
    public static int maxKeys() { return safe(MAX_KEYS, 4); }
    public static double keyRange() { return safeD(KEY_RANGE, 48.0); }
    public static boolean gateNeedsFight() { return safeB(GATE_NEEDS_FIGHT, true); }
    public static double vaultReach() { return safeD(VAULT_REACH, 48.0); }
    public static boolean tavernLibraryKey() { return safeB(TAVERN_LIBRARY_KEY, false); }
    public static double strongholdSurveyChance() { return safeD(SURVEY_CHANCE, 1.0); }
    public static int surveySearch() { return safe(SURVEY_SEARCH, 12288); }
    public static int surveyChecks() { return safe(SURVEY_CHECKS, 8); }
    public static int surveyScale() { return safe(SURVEY_SCALE, 3); }
    public static int surveySkipOwn() { return safe(SURVEY_SKIP, 160); }
    public static boolean surveyPreview() { return safeB(SURVEY_PREVIEW, true); }
}
