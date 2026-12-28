package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Stilled (docs/12): the End Cities' chained keepers. In {@link EndOverhaulConfig}'s STARTUP spec under {@code stilled}
 * (world gen reads it). Its two blows are in {@link MobCombatConfig}.
 */
public final class StilledConfig {
    private StilledConfig() {}

    private static ModConfigSpec.DoubleValue ROOM_CHANCE, DECAYED_CHANCE, HEALTH, SPEED, DAMAGE, KNOCKBACK, CHASE, ANGRY_SPEED, REACH;
    private static ModConfigSpec.IntValue XP, HOME, WATCHER, HOME_HEIGHT, ROUSE, REST_MIN, REST_MAX, MEND_RADIUS, CAST_OFF, MEND_DELAY, MEND_MOST, CHECK, ANGER, FREE_MEND_RADIUS, FREE_RETRY, MEND_DAILY, BLINK_SEEN, BLINK_REST, BLINK_ALONE;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The Stilled: Endermen the dragons held so long that they came to rest. Chained in the End Cities, they carry purpur and",
                "keep the walls. They leave you alone unless struck. When their domain's dragon dies they are free.").push("stilled");
        ROOM_CHANCE = b.comment("Chance that a room of a Domain City has one (0: none generate).").defineInRange("roomChance", 0.5, 0.0, 1.0);
        DECAYED_CHANCE = b.comment("Chance that a room of a Decaying City has one, already free.").defineInRange("decayedRoomChance", 0.3, 0.0, 1.0);
        HEALTH = b.comment("Health.").defineInRange("health", 30.0, 1.0, 1024.0);
        SPEED = b.comment("Movement speed when it fights (it works at about a third of the pace).").defineInRange("movementSpeed", 0.24, 0.0, 2.0);
        DAMAGE = b.comment("Attack damage (each blow scales it: mobCombat.stilledShove, stilledSlam).").defineInRange("attackDamage", 6.0, 0.0, 200.0);
        KNOCKBACK = b.comment("Knockback of its blows.").defineInRange("attackKnockback", 0.8, 0.0, 5.0);
        XP = b.comment("Experience it drops.").defineInRange("xp", 5, 0, 1000);
        HOME = b.comment("Blocks from its place it keeps to as it works.").defineInRange("homeRadius", 9, 2, 64);
        WATCHER = b.comment("The same for one still standing in the watchers' room of a Starward Observatory, so it stays out of the fight below.").defineInRange("watcherRadius", 3, 1, 64);
        HOME_HEIGHT = b.comment("Blocks above or below its place it looks for walls to keep.").defineInRange("homeHeight", 5, 1, 32);
        CHASE = b.comment("Blocks from its place out to which it follows whoever struck it.").defineInRange("chaseRange", 32.0, 1.0, 128.0);
        ANGER = b.comment("Ticks it stays angry after the last blow it was struck.").defineInRange("angerTicks", 400, 20, 72000);
        ANGRY_SPEED = b.comment("Its pace while it is angry, times its movement speed. The default is a little faster than you walk and slower than you sprint.").defineInRange("angrySpeed", 1.35, 0.1, 5.0);
        ROUSE = b.comment("Blocks round one that is struck within which the others turn on whoever did it (0: none do).").defineInRange("rouseRange", 16, 0, 64);
        REST_MIN = b.comment("Fewest ticks it stands between blocks.").defineInRange("restTicksMin", 80, 0, 24000);
        REST_MAX = b.comment("Most ticks it stands between blocks.").defineInRange("restTicksMax", 260, 0, 24000);
        REACH = b.comment("Blocks it can reach to set a block, from its eyes.").defineInRange("reach", 3.5, 1.0, 8.0);
        MEND_RADIUS = b.comment("Blocks from its place in which it puts back city blocks a player breaks (block tag endoverhaul:stilled_mends; 0: never). Needs mobGriefing.")
                .defineInRange("mendRadius", 12, 0, 64);
        CAST_OFF = b.comment("Ticks what falls off it lies on the floor before it crumbles: its irons when it is freed, its block when it is struck (0: none falls).").defineInRange("castOffTicks", 1200, 0, 72000);
        MEND_DELAY = b.comment("Ticks after a block is broken before it comes to put it back.").defineInRange("mendDelayTicks", 600, 0, 240000);
        MEND_MOST = b.comment("Most broken blocks one of them remembers.").defineInRange("mendMost", 16, 0, 256);
        MEND_DAILY = b.comment("Most blocks one of them puts back or makes whole in a day, so that it never becomes a purpur farm.").defineInRange("mendPerDay", 16, 0, 4096);
        FREE_MEND_RADIUS = b.comment("Blocks round where you let a freed one off its lead in which it mends crumbled purpur (0: never).").defineInRange("freeMendRadius", 6, 0, 16);
        FREE_RETRY = b.comment("Ticks before a freed one tries again to reach a crumbled block it could not get to.").defineInRange("freeRetryTicks", 2400, 0, 240000);
        BLINK_SEEN = b.comment("Blocks from which one in irons sees an Enderman blink or a pearl carry somebody off, and tries to do it too; it never can (0: it doesn't try).").defineInRange("blinkSeenRange", 14, 0, 48);
        BLINK_REST = b.comment("Fewest ticks before the same one tries again.").defineInRange("blinkTryRest", 1200, 80, 720000);
        BLINK_ALONE = b.comment("Ticks, on average, until one with nothing to do tries by itself while somebody is near (0: never).").defineInRange("blinkTryInterval", 6000, 0, 720000);
        CHECK = b.comment("Ticks between its looks at whether its dragon still lives.").defineInRange("checkTicks", 40, 1, 24000);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int castOffTicks() { return get(CAST_OFF, 1200); }
    public static double roomChance() { return get(ROOM_CHANCE, 0.5); }
    public static double decayedRoomChance() { return get(DECAYED_CHANCE, 0.3); }
    public static double health() { return get(HEALTH, 30.0); }
    public static double movementSpeed() { return get(SPEED, 0.24); }
    public static double attackDamage() { return get(DAMAGE, 6.0); }
    public static double attackKnockback() { return get(KNOCKBACK, 0.8); }
    public static int xp() { return get(XP, 5); }
    public static int homeRadius() { return get(HOME, 9); }
    public static int watcherRadius() { return get(WATCHER, 3); }
    public static int homeHeight() { return get(HOME_HEIGHT, 5); }
    /** Never less than it walks about at its work. */
    public static double chaseRange() { return Math.max(homeRadius(), get(CHASE, 32.0)); }
    public static int angerTicks() { return get(ANGER, 400); }
    public static double angrySpeed() { return get(ANGRY_SPEED, 1.35); }
    public static int rouseRange() { return get(ROUSE, 16); }
    public static int restMin() { return Math.min(get(REST_MIN, 80), get(REST_MAX, 260)); }
    public static int restMax() { return Math.max(get(REST_MIN, 80), get(REST_MAX, 260)); }
    public static double reach() { return get(REACH, 3.5); }
    public static int mendRadius() { return get(MEND_RADIUS, 12); }
    public static int mendDelayTicks() { return get(MEND_DELAY, 600); }
    public static int mendMost() { return get(MEND_MOST, 16); }
    public static int mendPerDay() { return get(MEND_DAILY, 16); }
    public static int freeMendRadius() { return get(FREE_MEND_RADIUS, 6); }
    public static int freeRetryTicks() { return get(FREE_RETRY, 2400); }
    public static int blinkSeenRange() { return get(BLINK_SEEN, 14); }
    public static int blinkTryRest() { return get(BLINK_REST, 1200); }
    public static int blinkTryInterval() { return get(BLINK_ALONE, 6000); }
    public static int checkTicks() { return get(CHECK, 40); }
}
