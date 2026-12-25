package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The bosses you call yourself and what they leave (Rowen 2026-12-25). In {@link EndOverhaulConfig}'s spec under {@code summonedBosses}. */
public final class BossConfig {
    private BossConfig() {}

    private static ModConfigSpec.IntValue COOP_RANGE, FORGET, MEND_AFTER, MAX_FIGHTERS, CRAB_XP, CRAB_REST, CRAB_BOUNCES, CRAB_SPIN_EVERY, CRAB_DIZZY, CRAB_KIN, CRAB_HURL_AFTER,
            SHELL_RANGE, SHELL_BEACON_RANGE, SHELL_AMOUNT, SHELL_BEACON_AMOUNT;
    private static ModConfigSpec.DoubleValue PER_FIGHTER, MEND, CRAB_HEALTH, CRAB_ARMOR, CRAB_SPEED, CRAB_SLAM, CRAB_SLAM_RADIUS, CRAB_SWEEP, CRAB_SWEEP_REACH, CRAB_GRAB, CRAB_TOSS_UP,
            CRAB_TOSS_BACK, CRAB_SPIN, CRAB_SPIN_SPEED, CRAB_HURL, CRAB_HURL_RADIUS, CRAB_SHELL, CRAB_SHUT, CRAB_OPEN;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Bosses you call yourself, and the blocks they leave.").push("summonedBosses");
        COOP_RANGE = b.comment("Players this near when a boss comes count toward its health.").defineInRange("coopRange", 48, 0, 256);
        PER_FIGHTER = b.comment("Share of its health added for each player after the first.").defineInRange("healthPerFighter", 0.5, 0.0, 4.0);
        MAX_FIGHTERS = b.comment("Most players its health counts.").defineInRange("maxFighters", 6, 1, 64);
        FORGET = b.comment("Blocks from which a boss lets go of somebody.").defineInRange("forgetRange", 64, 16, 256);
        MEND_AFTER = b.comment("Ticks with nobody fighting it before a boss begins to heal.").defineInRange("mendAfterTicks", 400, 0, 72000);
        MEND = b.comment("Share of its health it then heals each second.").defineInRange("mendShare", 0.02, 0.0, 1.0);

        b.comment("The Great Crab: a house of Bone Blocks with a Dragon Head on top calls it.").push("greatCrab");
        CRAB_HEALTH = b.defineInRange("health", 320.0, 1.0, 10000.0);
        CRAB_ARMOR = b.defineInRange("armor", 6.0, 0.0, 30.0);
        CRAB_SPEED = b.defineInRange("movementSpeed", 0.33, 0.0, 1.0);
        CRAB_XP = b.defineInRange("xp", 500, 0, 10000);
        CRAB_REST = b.comment("Ticks between two of its attacks; a third less for each third of its health that is gone.").defineInRange("restTicks", 26, 0, 400);
        CRAB_SLAM = b.comment("Damage of its great claw coming down.").defineInRange("slamDamage", 18.0, 0.0, 1000.0);
        CRAB_SLAM_RADIUS = b.defineInRange("slamRadius", 3.6, 0.5, 16.0);
        CRAB_SWEEP = b.comment("Damage of its small claw's sweep.").defineInRange("sweepDamage", 10.0, 0.0, 1000.0);
        CRAB_SWEEP_REACH = b.defineInRange("sweepReach", 6.0, 1.0, 16.0);
        CRAB_GRAB = b.comment("Damage of its great claw closing on somebody, before it throws them.").defineInRange("grabDamage", 6.0, 0.0, 1000.0);
        CRAB_TOSS_UP = b.comment("How hard it throws them up, and how hard back over its house.").defineInRange("tossUp", 1.15, 0.0, 4.0);
        CRAB_TOSS_BACK = b.defineInRange("tossBack", 0.85, 0.0, 4.0);
        CRAB_SPIN = b.comment("Damage of its house spinning into somebody.").defineInRange("spinDamage", 14.0, 0.0, 1000.0);
        CRAB_SPIN_SPEED = b.comment("Blocks a tick it spins along at.").defineInRange("spinSpeed", 0.72, 0.1, 2.0);
        CRAB_BOUNCES = b.comment("Rushes of one spin; one more for each third of its health that is gone.").defineInRange("spinRushes", 3, 1, 20);
        CRAB_SPIN_EVERY = b.comment("Ticks between two spins, once it has begun with them at two thirds of its health.").defineInRange("spinEvery", 520, 60, 12000);
        CRAB_DIZZY = b.comment("Ticks it is dizzy after a spin; its clip lasts 100.").defineInRange("dizzyTicks", 100, 0, 100);
        CRAB_KIN = b.comment("Knucklebones it calls up at once, from two thirds of its health on (0: none).").defineInRange("calledKnucklebones", 3, 0, 12);
        CRAB_HURL = b.comment("Damage of the ground it throws at whoever it can't reach.").defineInRange("boulderDamage", 12.0, 0.0, 1000.0);
        CRAB_HURL_RADIUS = b.defineInRange("boulderRadius", 2.6, 0.5, 16.0);
        CRAB_HURL_AFTER = b.comment("Ticks it can't get at its foe before it throws.").defineInRange("boulderAfterTicks", 40, 0, 1200);
        CRAB_SHELL = b.comment("Share of a blow from behind that gets through its house.").defineInRange("shellDamage", 0.25, 0.0, 1.0);
        CRAB_SHUT = b.comment("Share of any blow while it is shut in and spinning.").defineInRange("shutDamage", 0.1, 0.0, 1.0);
        CRAB_OPEN = b.comment("A blow while its claw is stuck, or while it is dizzy, times this.").defineInRange("openDamage", 1.5, 1.0, 10.0);
        b.pop();

        b.comment("The Great Shell: mends all gear carried near it.").push("greatShell");
        SHELL_RANGE = b.defineInRange("range", 32, 0, 256);
        SHELL_BEACON_RANGE = b.comment("The same on top of a beacon with all four layers under it.").defineInRange("beaconRange", 96, 0, 256);
        SHELL_AMOUNT = b.comment("Durability it gives each damaged item every two seconds.").defineInRange("mends", 2, 0, 1000);
        SHELL_BEACON_AMOUNT = b.defineInRange("beaconMends", 8, 0, 1000);
        b.pop();
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int coopRange() { return get(COOP_RANGE, 48); }
    public static double healthPerFighter() { return get(PER_FIGHTER, 0.5); }
    public static int maxFighters() { return get(MAX_FIGHTERS, 6); }
    public static int forgetRange() { return get(FORGET, 64); }
    public static int mendAfter() { return get(MEND_AFTER, 400); }
    public static double mendShare() { return get(MEND, 0.02); }

    public static double crabHealth() { return get(CRAB_HEALTH, 320.0); }
    public static double crabArmor() { return get(CRAB_ARMOR, 6.0); }
    public static double crabSpeed() { return get(CRAB_SPEED, 0.33); }
    public static int crabXp() { return get(CRAB_XP, 500); }
    public static int crabRest() { return get(CRAB_REST, 26); }
    public static double slamDamage() { return get(CRAB_SLAM, 18.0); }
    public static double slamRadius() { return get(CRAB_SLAM_RADIUS, 3.6); }
    public static double sweepDamage() { return get(CRAB_SWEEP, 10.0); }
    public static double sweepReach() { return get(CRAB_SWEEP_REACH, 6.0); }
    public static double grabDamage() { return get(CRAB_GRAB, 6.0); }
    public static double tossUp() { return get(CRAB_TOSS_UP, 1.15); }
    public static double tossBack() { return get(CRAB_TOSS_BACK, 0.85); }
    public static double spinDamage() { return get(CRAB_SPIN, 14.0); }
    public static double spinSpeed() { return get(CRAB_SPIN_SPEED, 0.72); }
    public static int spinRushes() { return get(CRAB_BOUNCES, 3); }
    public static int spinEvery() { return get(CRAB_SPIN_EVERY, 520); }
    public static int dizzyTicks() { return get(CRAB_DIZZY, 100); }
    public static int calledKnucklebones() { return get(CRAB_KIN, 3); }
    public static double boulderDamage() { return get(CRAB_HURL, 12.0); }
    public static double boulderRadius() { return get(CRAB_HURL_RADIUS, 2.6); }
    public static int boulderAfter() { return get(CRAB_HURL_AFTER, 40); }
    public static double shellDamage() { return get(CRAB_SHELL, 0.25); }
    public static double shutDamage() { return get(CRAB_SHUT, 0.1); }
    public static double openDamage() { return get(CRAB_OPEN, 1.5); }

    public static int shellRange() { return get(SHELL_RANGE, 32); }
    public static int shellBeaconRange() { return get(SHELL_BEACON_RANGE, 96); }
    public static int shellMends() { return get(SHELL_AMOUNT, 2); }
    public static int shellBeaconMends() { return get(SHELL_BEACON_AMOUNT, 8); }
}
