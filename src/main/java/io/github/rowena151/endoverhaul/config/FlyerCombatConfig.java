package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Config (STARTUP) for the Wyrm's dive, the Wyrm-shadow's flare and the big Tear Cube's slam (2026-12-22). */
public final class FlyerCombatConfig {
    private FlyerCombatConfig() {}

    private static ModConfigSpec.DoubleValue CIRCLE_RADIUS, CIRCLE_HEIGHT, CIRCLE_SPEED, DIVE_SPEED, DIVE_PAST, DIVE_REACH, DIVE_DAMAGE;
    private static ModConfigSpec.IntValue CIRCLE_MIN, REAR, REAR_LOCK, CLIMB, REEL, DIVE_GAP, DIVE_WAIT;
    private static ModConfigSpec.IntValue FLARE, FLARE_WAIT, GAPE_LEAD, GAPE_MOST, GAPE_REST;
    private static ModConfigSpec.IntValue SLAM_SIZE, SLAM_WINDUP, SLAM_LOCK, SLAM_COOLDOWN, SLAM_SPLAT, CONTACT_GRACE;
    private static ModConfigSpec.DoubleValue SLAM_MIN, SLAM_MAX, SLAM_LIFT, SLAM_REACH, SLAM_DAMAGE, SLAM_KNOCKBACK;

    /** Defines the sections; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("An angered Wyrm: it circles you, rears back, then dives through where you stood and climbs away.").push("wyrmDive");
        CIRCLE_RADIUS = b.comment("Blocks from you it circles at...").defineInRange("circleRadius", 6.0, 1.0, 32.0);
        CIRCLE_HEIGHT = b.comment("...and this many above you.").defineInRange("circleHeight", 3.0, 0.0, 32.0);
        CIRCLE_SPEED = b.comment("How fast it circles, blocks per tick.").defineInRange("circleSpeed", 0.36, 0.05, 2.0);
        CIRCLE_MIN = b.comment("Ticks it circles at least before each dive.").defineInRange("circleTicks", 24, 0, 1200);
        REAR = b.comment("Ticks it rears back, hissing, before it dives.").defineInRange("rearTicks", 16, 0, 40);
        REAR_LOCK = b.comment("Ticks before the dive at which it stops following you.").defineInRange("lockTicks", 5, 0, 40);
        DIVE_GAP = b.comment("Ticks before a dive reaches you in which nobody else's blow lands: time to get out of its way. The blows after it keep only mobCombat.attackGap.").defineInRange("diveGapTicks", 30, 0, 200);
        DIVE_WAIT = b.comment("Most ticks a Wyrm waits for that; then it dives between the others' blows like any attacker.").defineInRange("diveWaitTicks", 60, 0, 1200);
        DIVE_SPEED = b.comment("Speed of the dive, blocks per tick.").defineInRange("diveSpeed", 0.85, 0.1, 3.0);
        DIVE_PAST = b.comment("Blocks past your spot it dives before it pulls up.").defineInRange("divePast", 3.0, 0.0, 16.0);
        DIVE_REACH = b.comment("Blocks round its body its bite reaches as it passes.").defineInRange("biteReach", 0.2, 0.0, 8.0);
        DIVE_DAMAGE = b.comment("Damage of the dive's bite, times wyrm.attackDamage.").defineInRange("damageScale", 1.5, 0.0, 100.0);
        CLIMB = b.comment("Ticks it climbs away after a dive.").defineInRange("climbTicks", 14, 0, 200);
        REEL = b.comment("Ticks it hangs reeling, open to a blow, after a dive you dodged or blocked.").defineInRange("reelTicks", 26, 0, 200);
        b.pop();
        b.comment("Wyrm-shadow: it hangs still in the air, wings spread, before each swoop.").push("shadowFlare");
        FLARE = b.comment("Ticks it hangs there before it swoops (0: it swoops at once).").defineInRange("flareTicks", 14, 0, 40);
        FLARE_WAIT = b.comment("Most ticks more it hangs there while others attack you.").defineInRange("waitTicks", 60, 0, 1200);
        GAPE_LEAD = b.comment("Its jaws open this many ticks before it reaches its prey (0: they stay shut until it bites).").defineInRange("gapeLeadTicks", 11, 0, 40);
        GAPE_MOST = b.comment("Most ticks they stay open with nothing in them.").defineInRange("gapeMostTicks", 24, 1, 100);
        GAPE_REST = b.comment("Ticks after a bite or a miss before they open again.").defineInRange("gapeRestTicks", 20, 0, 200);
        b.pop();
        b.comment("A big Tear Cube's slam: it sinks into a wide crouch, tears squeezed out of it, springs, and splats where it comes down.").push("tearCubeSlam");
        SLAM_SIZE = b.comment("Smallest size that slams.").defineInRange("minSize", 3, 1, 127);
        SLAM_MIN = b.comment("It slams at targets at least this many blocks from its side...").defineInRange("minRange", 0.8, 0.0, 16.0);
        SLAM_MAX = b.comment("...and at most this many (0: never).").defineInRange("maxRange", 6.0, 0.0, 16.0);
        SLAM_WINDUP = b.comment("Ticks it crouches.").defineInRange("windup", 18, 1, 40);
        SLAM_LOCK = b.comment("Ticks before it springs at which it stops following you.").defineInRange("lock", 5, 0, 40);
        SLAM_LIFT = b.comment("Upward speed of the spring, blocks per tick.").defineInRange("lift", 0.62, 0.1, 2.0);
        SLAM_REACH = b.comment("Blocks round its sides the landing hits.").defineInRange("reach", 1.0, 0.0, 8.0);
        SLAM_DAMAGE = b.comment("Damage of the landing, times its touch's.").defineInRange("damageScale", 1.4, 0.0, 100.0);
        SLAM_KNOCKBACK = b.comment("How hard the landing throws you.").defineInRange("knockback", 0.8, 0.0, 8.0);
        SLAM_COOLDOWN = b.comment("Ticks between slams.").defineInRange("cooldown", 110, 0, 6000);
        SLAM_SPLAT = b.comment("Ticks it lies splatted after one.").defineInRange("splatTicks", 22, 0, 200);
        CONTACT_GRACE = b.comment("Every Tear Cube hurts by touch only in mid-hop and this many ticks after it lands, never just by standing against you.").defineInRange("contactTicks", 2, 0, 200);
        b.pop();
    }

    private static int i(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double d(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double circleRadius() { return d(CIRCLE_RADIUS, 6.0); }
    public static double circleHeight() { return d(CIRCLE_HEIGHT, 3.0); }
    public static double circleSpeed() { return d(CIRCLE_SPEED, 0.36); }
    public static int circleTicks() { return i(CIRCLE_MIN, 24); }
    public static int rearTicks() { return i(REAR, 16); }
    public static int diveGap() { return i(DIVE_GAP, 30); }
    public static int diveWait() { return i(DIVE_WAIT, 60); }
    public static int rearLock() { return i(REAR_LOCK, 5); }
    public static double diveSpeed() { return d(DIVE_SPEED, 0.85); }
    public static double divePast() { return d(DIVE_PAST, 3.0); }
    public static double diveReach() { return d(DIVE_REACH, 0.2); }
    public static double diveDamage() { return d(DIVE_DAMAGE, 1.5); }
    public static int climbTicks() { return i(CLIMB, 14); }
    public static int reelTicks() { return i(REEL, 26); }
    public static int flareTicks() { return i(FLARE, 14); }
    public static int gapeLead() { return i(GAPE_LEAD, 11); }
    public static int gapeMost() { return i(GAPE_MOST, 24); }
    public static int gapeRest() { return i(GAPE_REST, 20); }
    public static int flareWait() { return i(FLARE_WAIT, 60); }
    public static int slamSize() { return i(SLAM_SIZE, 3); }
    public static double slamMin() { return d(SLAM_MIN, 0.8); }
    public static double slamMax() { return d(SLAM_MAX, 6.0); }
    public static int slamWindup() { return i(SLAM_WINDUP, 18); }
    public static int slamLock() { return i(SLAM_LOCK, 5); }
    public static double slamLift() { return d(SLAM_LIFT, 0.62); }
    public static double slamReach() { return d(SLAM_REACH, 1.0); }
    public static double slamDamage() { return d(SLAM_DAMAGE, 1.4); }
    public static double slamKnockback() { return d(SLAM_KNOCKBACK, 0.8); }
    public static int slamCooldown() { return i(SLAM_COOLDOWN, 110); }
    public static int slamSplat() { return i(SLAM_SPLAT, 22); }
    public static int contactTicks() { return i(CONTACT_GRACE, 2); }
}
