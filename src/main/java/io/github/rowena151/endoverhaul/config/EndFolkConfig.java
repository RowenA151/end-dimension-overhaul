package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Config (STARTUP, section {@code endFolk}): what vanilla's Endermen and Shulkers do more in the End, and their kin with them (Rowen 2026-12-23; docs/12, "Endermen and Shulkers"). */
public final class EndFolkConfig {
    private EndFolkConfig() {}

    private static ModConfigSpec.BooleanValue SWAP, COWER, THROWN_SHELL, ALARM;
    private static ModConfigSpec.IntValue CROWD_SETTLE, HURL_WINDUP, HURL_REST, BOW_PITCH, BOW_HOLD, PEACE, GIFT_REST, SNAP_WINDUP, SNAP_SHUT, SNAP_REST, WARD_PEEK_REST, SHELTER_MOST, SHELTER_HEAL, SHELL_RANGE, KIN_REST, KNOCK_REST, COMPANY, COMPANY_REST, GAZE, GAZERS;
    private static ModConfigSpec.DoubleValue HURL_MIN, HURL_MAX, HURL_DAMAGE, HURL_SPEED, SNAP_REACH, SNAP_DAMAGE, SNAP_PUSH, SHELTER_RANGE, SHELTER_AT, KIN_RANGE, ALARM_RANGE, WARD_HEARS, WARD_CITY, WARD_PEEKS, CROWD_QUIET, CROWD_ALIVE, COMPANY_RANGE;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Vanilla's Endermen and Shulkers in the End, and the Shulkers' kin. Elsewhere, and in Trials, they are as in vanilla.").push("endFolk");
        CROWD_QUIET = b.comment("Endermen that spawn in the End, as a share of vanilla's cap of 70 to a player, where nothing lives. 1: as in vanilla.").defineInRange("endermanShareQuiet", 0.5, 0.0, 1.0);
        CROWD_ALIVE = b.comment("The same in the middle of a living dragon's domain, where the End's own creatures live. 1: as in vanilla.").defineInRange("endermanShareAlive", 0.25, 0.0, 1.0);
        CROWD_SETTLE = b.comment("Ticks after a player comes to the End before any more Endermen spawn round them: those already there are still being loaded, and would come on top.").defineInRange("endermanSettleTicks", 100, 0, 1200);
        HURL_WINDUP = b.comment("Ticks an Enderman takes to tear a block out of the ground and lift it before it throws it at a foe it can't reach (0: it never throws).").defineInRange("hurlWindupTicks", 36, 0, 1200);
        HURL_REST = b.comment("Ticks before it throws again.").defineInRange("hurlCooldownTicks", 130, 0, 12000);
        HURL_MIN = b.comment("Blocks its foe is off at least...").defineInRange("hurlMin", 4.0, 0.0, 64.0);
        HURL_MAX = b.comment("...and at most.").defineInRange("hurlMax", 20.0, 1.0, 64.0);
        HURL_DAMAGE = b.comment("Damage of the block. A shield stops it.").defineInRange("hurlDamage", 6.0, 0.0, 1000.0);
        HURL_SPEED = b.comment("Blocks a tick it flies.").defineInRange("hurlSpeed", 1.15, 0.2, 4.0);
        BOW_PITCH = b.comment("How far down you must look, in degrees, for an Enderman that has just looked back at you to take it as a bow.").defineInRange("bowPitch", 35, 1, 90);
        BOW_HOLD = b.comment("Ticks you must keep your eyes down (0: Endermen don't care for bows).").defineInRange("bowTicks", 12, 0, 200);
        PEACE = b.comment("Ticks your stare doesn't offend an Enderman you bowed to or gave a block.").defineInRange("peaceTicks", 1200, 0, 1728000);
        SWAP = b.comment("Whether a calm Enderman takes a block you hold out, for the one it carries or, once in a while, something it found.").define("endermanSwaps", true);
        GIFT_REST = b.comment("Ticks before the same empty-handed Enderman has something again (loot table gameplay/enderman_offering).").defineInRange("offeringTicks", 24000, 0, 1728000);
        COWER = b.comment("Whether Endermen bend low while a dragon passes over.").define("endermanCowers", true);
        COMPANY = b.comment("Ticks, on average, until a calm Enderman seeks another's company: they bow to each other, pass a block on, or gaze at the nearest Eyrie together (0: never).").defineInRange("companyInterval", 2400, 0, 1728000);
        COMPANY_REST = b.comment("Ticks before the same one does again.").defineInRange("companyRest", 600, 0, 1728000);
        COMPANY_RANGE = b.comment("Blocks within which it looks for others.").defineInRange("companyRange", 12.0, 1.0, 32.0);
        GAZE = b.comment("Ticks they gaze.").defineInRange("gazeTicks", 180, 20, 12000);
        GAZERS = b.comment("Most that gaze together.").defineInRange("gazers", 6, 2, 32);
        SNAP_WINDUP = b.comment("Ticks a Shulker gapes and shivers before it snaps its shell shut on who stands against it (0: it never does).").defineInRange("snapWindupTicks", 18, 0, 1200);
        SNAP_SHUT = b.comment("Ticks it stays shut after.").defineInRange("snapShutTicks", 14, 0, 1200);
        SNAP_REST = b.comment("Ticks before it snaps again.").defineInRange("snapCooldownTicks", 70, 0, 12000);
        SNAP_REACH = b.comment("Blocks from its shell the snap reaches.").defineInRange("snapReach", 1.1, 0.0, 8.0);
        SNAP_DAMAGE = b.comment("Damage of the snap.").defineInRange("snapDamage", 5.0, 0.0, 1000.0);
        SNAP_PUSH = b.comment("How hard it throws you off.").defineInRange("snapKnockback", 0.9, 0.0, 10.0);
        SHELTER_AT = b.comment("Share of its health below which a Shellless Shulker runs for a Shulker to crawl into (0: never).").defineInRange("shelterHealth", 0.4, 0.0, 1.0);
        SHELTER_RANGE = b.comment("Blocks within which it looks for one.").defineInRange("shelterRange", 12.0, 1.0, 64.0);
        SHELTER_HEAL = b.comment("Ticks it takes to heal one point in there.").defineInRange("shelterHealTicks", 20, 1, 12000);
        SHELTER_MOST = b.comment("Most ticks it stays.").defineInRange("shelterTicks", 300, 1, 72000);
        THROWN_SHELL = b.comment("Whether a Shellless Shulker drops everything to go and put on a Shulker Shell a player throws down.").define("thrownShellLures", true);
        SHELL_RANGE = b.comment("Blocks from which it comes for it.").defineInRange("thrownShellRange", 10, 1, 32);
        KIN_RANGE = b.comment("Blocks within which a Shulker opens a crack to look at its kin, and a Shellless goes to knock on a shut Shellward (0: they don't).").defineInRange("kinRange", 7.0, 0.0, 32.0);
        KIN_REST = b.comment("Ticks before a Shulker looks again.").defineInRange("kinLookRest", 300, 20, 72000);
        KNOCK_REST = b.comment("Ticks before a Shellless knocks again.").defineInRange("kinKnockRest", 1800, 20, 72000);
        ALARM = b.comment("Whether Shulkers, Shellless Shulkers and Shellwards stand up for each other when a player hurts one.").define("kinAlarm", true);
        ALARM_RANGE = b.comment("Blocks within which they do.").defineInRange("kinAlarmRange", 12.0, 0.0, 64.0);
        WARD_HEARS = b.comment("Blocks within which a sleeping Shellward wakes at a chest, barrel or vault being used (block tag shellward_minds; 0: it doesn't).").defineInRange("shellwardHearsChests", 10.0, 0.0, 64.0);
        WARD_PEEKS = b.comment("Blocks from which the one inside a sleeping Shellward lifts the lid a crack to look at you while your back is turned (0: never). Look at it and the lid drops.").defineInRange("shellwardPeekRange", 18.0, 0.0, 64.0);
        WARD_PEEK_REST = b.comment("Fewest ticks between two such peeks; twice that once you caught it.").defineInRange("shellwardPeekRest", 300, 20, 72000);
        WARD_CITY = b.comment("Chance that a Shellward stands by a treasure chest in an End City.").defineInRange("shellwardCityChance", 0.4, 0.0, 1.0);
        b.pop();
    }

    public static double endermanShareQuiet() { return CROWD_QUIET.get(); }
    public static int endermanSettleTicks() { return CROWD_SETTLE.get(); }
    public static double endermanShareAlive() { return CROWD_ALIVE.get(); }
    public static int hurlWindup() { return HURL_WINDUP.get(); }
    public static int hurlCooldown() { return HURL_REST.get(); }
    public static double hurlMin() { return HURL_MIN.get(); }
    public static double hurlMax() { return HURL_MAX.get(); }
    public static double hurlDamage() { return HURL_DAMAGE.get(); }
    public static double hurlSpeed() { return HURL_SPEED.get(); }
    public static int bowPitch() { return BOW_PITCH.get(); }
    public static int bowTicks() { return BOW_HOLD.get(); }
    public static int peaceTicks() { return PEACE.get(); }
    public static boolean swaps() { return SWAP.get(); }
    public static int offeringTicks() { return GIFT_REST.get(); }
    public static boolean cowers() { return COWER.get(); }
    public static int companyInterval() { return COMPANY.get(); }
    public static int companyRest() { return COMPANY_REST.get(); }
    public static double companyRange() { return COMPANY_RANGE.get(); }
    public static int gazeTicks() { return GAZE.get(); }
    public static int companyGazers() { return GAZERS.get(); }
    public static int snapWindup() { return SNAP_WINDUP.get(); }
    public static int snapShut() { return SNAP_SHUT.get(); }
    public static int snapCooldown() { return SNAP_REST.get(); }
    public static double snapReach() { return SNAP_REACH.get(); }
    public static double snapDamage() { return SNAP_DAMAGE.get(); }
    public static double snapKnockback() { return SNAP_PUSH.get(); }
    public static double shelterHealth() { return SHELTER_AT.get(); }
    public static double shelterRange() { return SHELTER_RANGE.get(); }
    public static int shelterHealTicks() { return SHELTER_HEAL.get(); }
    public static int shelterTicks() { return SHELTER_MOST.get(); }
    public static boolean thrownShell() { return THROWN_SHELL.get(); }
    public static int thrownShellRange() { return SHELL_RANGE.get(); }
    public static double kinRange() { return KIN_RANGE.get(); }
    public static int kinRest() { return KIN_REST.get(); }
    public static int knockRest() { return KNOCK_REST.get(); }
    public static boolean alarm() { return ALARM.get(); }
    public static double alarmRange() { return ALARM_RANGE.get(); }
    public static double wardHears() { return WARD_HEARS.get(); }
    public static double wardPeeks() { return WARD_PEEKS.get(); }
    public static int wardPeekRest() { return WARD_PEEK_REST.get(); }
    public static double wardCity() { return WARD_CITY.get(); }
}
