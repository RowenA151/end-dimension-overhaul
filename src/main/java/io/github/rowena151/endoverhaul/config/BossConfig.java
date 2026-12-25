package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The bosses you call yourself and what they leave (Rowen 2026-12-25). In {@link EndOverhaulConfig}'s spec under {@code summonedBosses}. */
public final class BossConfig {
    private BossConfig() {}

    private static ModConfigSpec.IntValue COOP_RANGE, FORGET, MEND_AFTER, MAX_FIGHTERS, CRAB_XP, CRAB_REST, CRAB_BOUNCES, CRAB_SPIN_EVERY, CRAB_DIZZY, CRAB_KIN, CRAB_HURL_AFTER,
            SHELL_RANGE, SHELL_BEACON_RANGE, SHELL_AMOUNT, SHELL_BEACON_AMOUNT,
            GATHERED_XP, GATHERED_REST, GATHERED_HEARS, GATHERED_LISTENS, GATHERED_LOSES, GATHERED_HUSH, GATHERED_SINK, GATHERED_BARE, GATHERED_DARK, GATHERED_DEAF, HAND_WARNS, HAND_HOLDS,
            WYRM_XP, WYRM_REST, WYRM_SHAKES, STAR_RANGE, STAR_BEACON_RANGE;
    private static ModConfigSpec.DoubleValue PER_FIGHTER, MEND, CRAB_HEALTH, CRAB_ARMOR, CRAB_SPEED, CRAB_SLAM, CRAB_SLAM_RADIUS, CRAB_SWEEP, CRAB_SWEEP_REACH, CRAB_GRAB, CRAB_TOSS_UP,
            CRAB_TOSS_BACK, CRAB_SPIN, CRAB_SPIN_SPEED, CRAB_HURL, CRAB_HURL_RADIUS, CRAB_SHELL, CRAB_SHUT, CRAB_OPEN,
            GATHERED_HEALTH, GATHERED_ARMOR, GATHERED_SPEED, GATHERED_GRASP, GATHERED_GROPE, GATHERED_BOTH, GATHERED_SCREAM, GATHERED_SNAP, GATHERED_SNAP_RADIUS, GATHERED_SCREAM_RADIUS, GATHERED_RISE, GATHERED_RISE_RADIUS,
            GATHERED_HAND, GATHERED_OPEN, HEART_XP, HEART_BEACON_XP,
            WYRM_HEALTH, WYRM_ARMOR, WYRM_SPEED, WYRM_STAR, WYRM_ON_STAR, WYRM_STAR_THROWN, WYRM_ON_HIDE, WYRM_ON_HEAD, WYRM_RUSH, WYRM_RUSH_SPEED, WYRM_BREATH, WYRM_DIVE, WYRM_DIVE_RADIUS, WYRM_RAKE;
    private static ModConfigSpec.BooleanValue HEART_KEEPS, WYRM_BEARS;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Bosses you call yourself, and the blocks they leave.").push("summonedBosses");
        COOP_RANGE = b.comment("Players this near when a boss comes count toward its health.").defineInRange("coopRange", 48, 0, 256);
        PER_FIGHTER = b.comment("Share of its health added for each player after the first.").defineInRange("healthPerFighter", 0.5, 0.0, 4.0);
        MAX_FIGHTERS = b.comment("Most players its health counts.").defineInRange("maxFighters", 6, 1, 64);
        FORGET = b.comment("Blocks from which a boss lets go of somebody.").defineInRange("forgetRange", 64, 16, 256);
        MEND_AFTER = b.comment("Ticks with nobody fighting it before a boss begins to heal.").defineInRange("mendAfterTicks", 400, 0, 72000);
        MEND = b.comment("Share of its health it then heals each second.").defineInRange("mendShare", 0.02, 0.0, 1.0);

        b.comment("The Great Crab: a house of Bone Blocks with a Dragon Head on top calls it.").push("greatCrab");
        CRAB_HEALTH = b.defineInRange("health", 400.0, 1.0, 10000.0);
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

        b.comment("The Gathered: seven Echo Shards and First Liquid in the well of a sunk ring call it.").push("theGathered");
        GATHERED_HEALTH = b.defineInRange("health", 420.0, 1.0, 10000.0);
        GATHERED_ARMOR = b.defineInRange("armor", 4.0, 0.0, 30.0);
        GATHERED_SPEED = b.comment("Its speed at a run; it walks at a little over half of it.").defineInRange("movementSpeed", 0.36, 0.0, 1.0);
        GATHERED_XP = b.defineInRange("xp", 500, 0, 10000);
        GATHERED_REST = b.comment("Ticks between two of its attacks; up to half less as its faces go out.").defineInRange("restTicks", 24, 0, 400);
        GATHERED_HEARS = b.comment("Blocks from which it hears a noise.").defineInRange("hears", 40, 4, 128);
        GATHERED_LISTENS = b.comment("Ticks after a noise in which it still goes for the place.").defineInRange("remembersTicks", 50, 5, 1200);
        GATHERED_LOSES = b.comment("Ticks of silence after which it gives somebody up.").defineInRange("losesAfterTicks", 700, 20, 72000);
        GATHERED_GRASP = b.comment("Damage of its long arm closing on somebody.").defineInRange("graspDamage", 14.0, 0.0, 1000.0);
        GATHERED_GROPE = b.comment("Damage of one hand coming down on a noise, and of both at once.").defineInRange("gropeDamage", 11.0, 0.0, 1000.0);
        GATHERED_BOTH = b.defineInRange("bothHandsDamage", 16.0, 0.0, 1000.0);
        GATHERED_SNAP = b.comment("Damage of its ribs shutting on whoever is right under it.").defineInRange("snapDamage", 15.0, 0.0, 1000.0);
        GATHERED_SNAP_RADIUS = b.defineInRange("snapRadius", 3.4, 0.0, 16.0);
        GATHERED_HUSH = b.comment("Ticks between two hushes, in which it stands still and listens for whoever moves (0: never).").defineInRange("hushEvery", 460, 0, 12000);
        GATHERED_SCREAM = b.comment("Damage of its scream to whoever stands next to it.").defineInRange("screamDamage", 8.0, 0.0, 1000.0);
        GATHERED_SCREAM_RADIUS = b.defineInRange("screamRadius", 5.5, 0.0, 32.0);
        GATHERED_HAND = b.comment("Damage of a hand that comes up out of the ground.").defineInRange("handDamage", 10.0, 0.0, 1000.0);
        HAND_WARNS = b.comment("Ticks from its fingertips showing to its closing.").defineInRange("handWarnsTicks", 16, 14, 100);
        HAND_HOLDS = b.comment("Ticks whoever it caught can hardly move.").defineInRange("handHoldsTicks", 30, 0, 1200);
        GATHERED_SINK = b.comment("Ticks between two times it sinks away, from its second lost face on (0: only when it can't get at a noise).").defineInRange("sinkEvery", 420, 0, 12000);
        GATHERED_RISE = b.comment("Damage of its coming up under somebody.").defineInRange("riseDamage", 17.0, 0.0, 1000.0);
        GATHERED_RISE_RADIUS = b.defineInRange("riseRadius", 3.2, 0.5, 16.0);
        GATHERED_BARE = b.comment("Ticks its ribs stand open after it heard nothing, or far too much; its clip lasts 100.").defineInRange("bareTicks", 100, 0, 100);
        GATHERED_OPEN = b.comment("A blow while they do, times this.").defineInRange("openDamage", 2.0, 1.0, 10.0);
        GATHERED_DEAF = b.comment("Ticks before another horn or explosion can stun it so.").defineInRange("deafenEvery", 600, 0, 12000);
        GATHERED_DARK = b.comment("Ticks of Darkness its hush, its scream and its rising bring (0: none).").defineInRange("darknessTicks", 110, 0, 1200);
        b.pop();

        b.comment("The True Wyrm: a Breath Horn blown in the jaws of a Great Skin, with an End Crystal there, calls it.").push("trueWyrm");
        WYRM_HEALTH = b.defineInRange("health", 600.0, 1.0, 10000.0);
        WYRM_ARMOR = b.defineInRange("armor", 4.0, 0.0, 30.0);
        WYRM_XP = b.defineInRange("xp", 500, 0, 10000);
        WYRM_SPEED = b.comment("Blocks a tick it swims at when nothing presses it.").defineInRange("swimSpeed", 0.62, 0.2, 1.5);
        WYRM_REST = b.comment("Ticks it circles between two of its attacks; half of that once its stars are out.").defineInRange("restTicks", 50, 0, 1200);
        WYRM_STAR = b.comment("Damage each of its three stars takes before it goes out.").defineInRange("starHealth", 110.0, 1.0, 10000.0);
        WYRM_ON_STAR = b.comment("A blow on a star that burns, times this; and times this again if it was shot or thrown.").defineInRange("starDamage", 1.5, 0.0, 10.0);
        WYRM_STAR_THROWN = b.defineInRange("starShotDamage", 0.7, 0.0, 10.0);
        WYRM_ON_HIDE = b.comment("Share of a blow that gets through its scales, and of one on its head, while a star burns.").defineInRange("scaleDamage", 0.25, 0.0, 1.0);
        WYRM_ON_HEAD = b.defineInRange("headDamage", 0.6, 0.0, 1.0);
        WYRM_RUSH = b.comment("Damage of its jaws as it comes straight at somebody.").defineInRange("rushDamage", 14.0, 0.0, 1000.0);
        WYRM_RUSH_SPEED = b.defineInRange("rushSpeed", 1.45, 0.3, 3.0);
        WYRM_BREATH = b.comment("Damage of its breath, every ten ticks.").defineInRange("breathDamage", 4.0, 0.0, 1000.0);
        WYRM_DIVE = b.comment("Damage of its coming down on somebody from above, and how far round them.").defineInRange("diveDamage", 17.0, 0.0, 1000.0);
        WYRM_DIVE_RADIUS = b.defineInRange("diveRadius", 4.0, 0.5, 16.0);
        WYRM_SHAKES = b.comment("Ticks somebody is on its back before it shakes itself.").defineInRange("shakesAfterTicks", 130, 0, 12000);
        WYRM_RAKE = b.comment("Damage of its scales to whoever holds on while it does.").defineInRange("rakeDamage", 4.0, 0.0, 1000.0);
        WYRM_BEARS = b.comment("Whether the wind of it bears up whoever falls from the place it is fought at.").define("bearsTheFallen", true);
        b.pop();

        b.comment("The Wyrm Star: whoever is near it can fly.").push("wyrmStar");
        STAR_RANGE = b.defineInRange("range", 48, 0, 256);
        STAR_BEACON_RANGE = b.comment("The same on top of a beacon with all four layers under it.").defineInRange("beaconRange", 128, 0, 512);
        b.pop();

        b.comment("The Gathered Heart: keeps what its owner drops when they die, wherever that is.").push("gatheredHeart");
        HEART_KEEPS = b.define("enabled", true);
        HEART_XP = b.comment("Share of their experience it keeps too.").defineInRange("keepsXp", 0.5, 0.0, 1.0);
        HEART_BEACON_XP = b.comment("The same on top of a beacon with all four layers under it.").defineInRange("beaconKeepsXp", 1.0, 0.0, 1.0);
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

    public static double crabHealth() { return get(CRAB_HEALTH, 400.0); }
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

    public static double gatheredHealth() { return get(GATHERED_HEALTH, 420.0); }
    public static double gatheredArmor() { return get(GATHERED_ARMOR, 4.0); }
    public static double gatheredSpeed() { return get(GATHERED_SPEED, 0.36); }
    public static int gatheredXp() { return get(GATHERED_XP, 500); }
    public static int gatheredRest() { return get(GATHERED_REST, 24); }
    public static int hears() { return get(GATHERED_HEARS, 40); }
    public static int remembers() { return get(GATHERED_LISTENS, 50); }
    public static int losesAfter() { return get(GATHERED_LOSES, 700); }
    public static double graspDamage() { return get(GATHERED_GRASP, 14.0); }
    public static double gropeDamage() { return get(GATHERED_GROPE, 11.0); }
    public static double bothHandsDamage() { return get(GATHERED_BOTH, 16.0); }
    public static int hushEvery() { return get(GATHERED_HUSH, 460); }
    public static double snapDamage() {
        return get(GATHERED_SNAP, 15.0);
    }

    public static double snapRadius() {
        return get(GATHERED_SNAP_RADIUS, 3.4);
    }

    public static double screamDamage() { return get(GATHERED_SCREAM, 8.0); }
    public static double screamRadius() { return get(GATHERED_SCREAM_RADIUS, 5.5); }
    public static double handDamage() { return get(GATHERED_HAND, 10.0); }
    public static int handWarns() { return get(HAND_WARNS, 16); }
    public static int handHolds() { return get(HAND_HOLDS, 30); }
    public static int sinkEvery() { return get(GATHERED_SINK, 420); }
    public static double riseDamage() { return get(GATHERED_RISE, 17.0); }
    public static double riseRadius() { return get(GATHERED_RISE_RADIUS, 3.2); }
    public static int bareTicks() { return get(GATHERED_BARE, 100); }
    public static double bareDamage() { return get(GATHERED_OPEN, 2.0); }
    public static int deafenEvery() { return get(GATHERED_DEAF, 600); }
    public static int darkness() { return get(GATHERED_DARK, 110); }

    public static boolean heartKeeps() { return get(HEART_KEEPS, true); }
    public static double heartXp() { return get(HEART_XP, 0.5); }
    public static double heartBeaconXp() { return get(HEART_BEACON_XP, 1.0); }

    public static double wyrmHealth() { return get(WYRM_HEALTH, 600.0); }
    public static double wyrmArmor() { return get(WYRM_ARMOR, 4.0); }
    public static int wyrmXp() { return get(WYRM_XP, 500); }
    public static double wyrmSpeed() { return get(WYRM_SPEED, 0.62); }
    public static int wyrmRest() { return get(WYRM_REST, 50); }
    public static double wyrmStar() { return get(WYRM_STAR, 110.0); }
    public static double onStar() { return get(WYRM_ON_STAR, 1.5); }
    public static double starShot() { return get(WYRM_STAR_THROWN, 0.7); }
    public static double onScales() { return get(WYRM_ON_HIDE, 0.25); }
    public static double onHead() { return get(WYRM_ON_HEAD, 0.6); }
    public static double rushDamage() { return get(WYRM_RUSH, 14.0); }
    public static double rushSpeed() { return get(WYRM_RUSH_SPEED, 1.45); }
    public static double breathDamage() { return get(WYRM_BREATH, 4.0); }
    public static double diveDamage() { return get(WYRM_DIVE, 17.0); }
    public static double diveRadius() { return get(WYRM_DIVE_RADIUS, 4.0); }
    public static int shakesAfter() { return get(WYRM_SHAKES, 130); }
    public static double rakeDamage() { return get(WYRM_RAKE, 4.0); }
    public static boolean bearsTheFallen() { return get(WYRM_BEARS, true); }

    public static int starRange() { return get(STAR_RANGE, 48); }
    public static int starBeaconRange() { return get(STAR_BEACON_RANGE, 128); }
}
