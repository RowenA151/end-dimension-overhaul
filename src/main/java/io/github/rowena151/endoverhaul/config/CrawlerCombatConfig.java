package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * How each kind of Crawler fights (2026-12-22), in {@link EndOverhaulConfig}'s STARTUP spec under {@code crawlerCombat}:
 * the Seam Crawler ambushes (pounce, drop, run for the dark), the Chime Crawler hunts as a pack (circling, the ringing
 * burst), the Chainbound Crawler is a shielded tether (its lash is under {@code keeper.companions}) and the Chorus
 * Crawler only defends itself (the puff).
 */
public final class CrawlerCombatConfig {
    private CrawlerCombatConfig() {}

    private static ModConfigSpec.IntValue GAZE_NERVE, GAZE_BOLD, POUNCE_WINDUP, POUNCE_LOCK, POUNCE_COOLDOWN, POUNCE_MISS, POUNCE_SLOW, POUNCE_SLOW_LEVEL, RETREAT, RETREAT_RANGE,
            DROP_WARN, LASH_THROW, CALL_REST, BURST_WINDUP, BURST_COOLDOWN, BURST_STAGGER, BURST_ECHO_MAX, BITERS, DART, DART_REST, TURN_GAP, SCATTER, STAGGER, NOTICE_FREEZE, NOTICE_GAP, NOTICE_AGAIN, DEFLECT_EXPOSED, PUFF_SWELL, PUFF_COOLDOWN, PUFF_DELAY,
            PUFF_BLINK, PUFF_BLINK_DROP, COCOON_RANGE, COCOON_CAP, COCOON_STIR, COCOON_REST_MIN, COCOON_REST_MAX;
    private static ModConfigSpec.DoubleValue GAZE_DEGREES, POUNCE_MIN, POUNCE_MAX, POUNCE_LIFT, BURST_TRIGGER, BURST_RADIUS, BURST_DAMAGE, BURST_ECHO, BURST_KNOCKBACK,
            BURST_BREAK, CIRCLE_RADIUS, RING_ROOM, DART_SPEED, DASH_SPEED, BURST_BERTH, BURST_ECHO_RANGE, SCATTER_WALL, NOTICE_RANGE, DEFLECT_ARC, PUFF_RADIUS, PUFF_COLONY;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("How each kind of Crawler fights. Every attack shows a warning first (the wind-ups below, in ticks).").push("crawlerCombat");
        b.comment("Seam Crawler, the ambusher: it crouches, then pounces at where you stood. Sidestep it and it lies sprawled; if it lands,",
                "it pins you for a moment and runs back to the dark.").push("seam");
        GAZE_NERVE = b.comment("It holds dead still while the player it hunts looks its way, for at most this many ticks (0: it never minds being watched)...")
                .defineInRange("gazeNerveTicks", 60, 0, 6000);
        GAZE_BOLD = b.comment("...then its nerve breaks and it comes on for this many ticks, watched or not. It pounces from close by either way.")
                .defineInRange("gazeBoldTicks", 50, 1, 6000);
        GAZE_DEGREES = b.comment("How far from the middle of the player's view it still counts as looked at, degrees.").defineInRange("gazeDegrees", 28.0, 1.0, 90.0);
        POUNCE_MIN = b.comment("It pounces at targets at least this many blocks off...").defineInRange("pounceMinRange", 2.5, 0.0, 16.0);
        POUNCE_MAX = b.comment("...and at most this many (0: it never pounces).").defineInRange("pounceMaxRange", 6.5, 0.0, 16.0);
        POUNCE_WINDUP = b.comment("Ticks it crouches before it springs.").defineInRange("pounceWindup", 14, 1, 100);
        POUNCE_LOCK = b.comment("Ticks before the spring at which it stops following its target: it lands where you were then.").defineInRange("pounceLock", 5, 0, 100);
        POUNCE_LIFT = b.comment("Upward speed of the spring, blocks per tick.").defineInRange("pounceLift", 0.4, 0.1, 1.5);
        POUNCE_COOLDOWN = b.comment("Ticks between pounces.").defineInRange("pounceCooldown", 90, 0, 6000);
        POUNCE_MISS = b.comment("Ticks it lies sprawled after a pounce that misses.").defineInRange("pounceMissTicks", 24, 0, 200);
        POUNCE_SLOW = b.comment("Ticks of Slowness a pounce that lands leaves.").defineInRange("pounceSlowTicks", 30, 0, 1200);
        POUNCE_SLOW_LEVEL = b.comment("Level of that Slowness.").defineInRange("pounceSlowLevel", 2, 1, 10);
        RETREAT = b.comment("Ticks it runs for the dark after a pounce that lands, before it hunts again (0: it stays and bites).").defineInRange("retreatTicks", 50, 0, 1200);
        RETREAT_RANGE = b.comment("Blocks it runs away within.").defineInRange("retreatRange", 10, 1, 32);
        DROP_WARN = b.comment("Ticks it clings with dust falling from under it before it lets go of a wall above its target.").defineInRange("dropWarning", 12, 0, 100);
        b.pop();
        b.comment("Chime Crawler, the pack: a couple bite while the rest circle, and one at a time rings its crystals into a burst. It",
                "glints and shakes the ground harder and harder first: step back, hit it hard or ring amethyst to stop it.").push("chime");
        BITERS = b.comment("Most Chime Crawlers that have their turn at one target; the rest circle, and one that has bitten springs back among them",
                        "(0: they never circle).").defineInRange("biters", 2, 0, 16);
        CIRCLE_RADIUS = b.comment("Blocks from the target the others circle at.").defineInRange("circleRadius", 4.2, 2.0, 16.0);
        RING_ROOM = b.comment("How much of the way round the target there must be ground to stand on, as a share; with less (a narrow cave) each just attacks.").defineInRange("ringRoom", 0.5, 0.0, 1.0);
        TURN_GAP = b.comment("Ticks at least between the start of one's turn and the next one's, while others wait.").defineInRange("turnGap", 14, 0, 1200);
        DART = b.comment("They circle in darts of about this many ticks...").defineInRange("dartTicks", 11, 1, 200);
        DART_REST = b.comment("...and stand still for about this many between.").defineInRange("dartRest", 6, 0, 200);
        DART_SPEED = b.comment("Blocks a second in a dart.").defineInRange("dartSpeed", 3.6, 0.1, 16.0);
        DASH_SPEED = b.comment("How much faster than its walk one goes in for its bite.").defineInRange("dashSpeed", 1.35, 1.0, 4.0);
        NOTICE_RANGE = b.comment("When a player comes this near, blocks, two or more of them stop dead, then turn to the player one after another, crystals up, before they hunt (0: never).").defineInRange("noticeRange", 13.0, 0.0, 64.0);
        NOTICE_FREEZE = b.comment("Ticks they stand frozen before the first turns...").defineInRange("noticeFreeze", 16, 0, 200);
        NOTICE_GAP = b.comment("...and ticks between one and the next.").defineInRange("noticeGap", 10, 0, 200);
        NOTICE_AGAIN = b.comment("Ticks without a player in sight after which the next is new to them.").defineInRange("noticeAgainTicks", 1200, 0, 720000);
        CALL_REST = b.comment("When one is hurt it rings, and up to three of those it wakes answer with other notes of the chord. The pack doesn't ring again for this many ticks,",
                        "however often they are hit (they still all turn on whoever did it).").defineInRange("callRest", 80, 0, 1200);
        BURST_TRIGGER = b.comment("It starts its burst with its target this close, blocks (0: never).").defineInRange("burstTrigger", 3.5, 0.0, 16.0);
        BURST_RADIUS = b.comment("Blocks the burst reaches (the ground shivers that far while it rings).").defineInRange("burstRadius", 4.0, 0.5, 16.0);
        BURST_WINDUP = b.comment("Ticks its crystals ring, rising, before the burst.").defineInRange("burstWindup", 30, 1, 200);
        BURST_DAMAGE = b.comment("Damage of the burst.").defineInRange("burstDamage", 4.0, 0.0, 256.0);
        BURST_ECHO = b.comment("Extra damage for each other Chime Crawler near it (the pack rings with it)...").defineInRange("burstEcho", 1.0, 0.0, 256.0);
        BURST_ECHO_MAX = b.comment("...counting at most this many.").defineInRange("burstEchoMax", 3, 0, 32);
        BURST_ECHO_RANGE = b.comment("...within this many blocks: those that brace beside it.").defineInRange("burstEchoRange", 6.5, 0.0, 32.0);
        BURST_KNOCKBACK = b.comment("Knockback of the burst.").defineInRange("burstKnockback", 0.9, 0.0, 8.0);
        BURST_BREAK = b.comment("A single hit of at least this much damage breaks off the ringing (0: any hit).").defineInRange("burstBreakDamage", 4.0, 0.0, 256.0);
        BURST_BERTH = b.comment("Blocks the others keep off one that rings, braced low.").defineInRange("burstBerth", 2.6, 0.0, 16.0);
        STAGGER = b.comment("Ticks it staggers when a blow breaks off its ringing.").defineInRange("noteStagger", 32, 0, 200);
        SCATTER = b.comment("Ticks the pack stays away then, up a wall where there is one (0: it stays).").defineInRange("scatterTicks", 80, 0, 1200);
        SCATTER_WALL = b.comment("Blocks within which they look for a wall to climb.").defineInRange("scatterWall", 9.0, 1.0, 24.0);
        BURST_COOLDOWN = b.comment("Ticks between one crawler's bursts.").defineInRange("burstCooldown", 160, 0, 6000);
        BURST_STAGGER = b.comment("When one starts ringing, the rest of its pack near it wait at least this many ticks, so bursts never overlap.")
                .defineInRange("burstStagger", 60, 0, 6000);
        b.pop();
        b.comment("Chainbound Crawler, the shield: arrows from the front glance off its plates, except while it rears to lash its chain.").push("chainbound");
        DEFLECT_ARC = b.comment("Width in degrees of the arc in front of it that projectiles glance off (0: none).").defineInRange("deflectArc", 140.0, 0.0, 360.0);
        LASH_THROW = b.comment("Ticks before its lash lands that it throws its chain (its wind-up is keeper.companions.lashWindup).").defineInRange("lashThrowTicks", 4, 1, 100);
        DEFLECT_EXPOSED = b.comment("Ticks after its wind-up ends that its front stays open.").defineInRange("exposedTicks", 14, 0, 200);
        COCOON_RANGE = b.comment("A Bound Cocoon hatches while a player is this near, blocks, and counts the Chainbound Crawlers within it.").defineInRange("cocoonRange", 16, 1, 128);
        COCOON_CAP = b.comment("It hatches no more while this many are about.").defineInRange("cocoonCap", 4, 0, 64);
        COCOON_STIR = b.comment("Ticks it stirs, its seams glowing wide, before one comes out.").defineInRange("cocoonStir", 40, 1, 1200);
        COCOON_REST_MIN = b.comment("Fewest ticks it rests after hatching one...").defineInRange("cocoonRestMin", 300, 1, 72000);
        COCOON_REST_MAX = b.comment("...and most.").defineInRange("cocoonRestMax", 700, 1, 72000);
        b.pop();
        b.comment("Chorus Crawler, the colony: it never attacks. Hurt one and it and those near it swell, then puff: whoever is close is blinked a few",
                "blocks away, as by a Chorus Fruit, unhurt.").push("chorus");
        PUFF_RADIUS = b.comment("Blocks round it the puff reaches (0: it never puffs).").defineInRange("puffRadius", 2.5, 0.0, 16.0);
        PUFF_SWELL = b.comment("Ticks it swells before it puffs.").defineInRange("puffSwell", 20, 1, 200);
        PUFF_DELAY = b.comment("The others start swelling up to this many ticks later, so the puffs come one after another.").defineInRange("puffColonyDelay", 14, 0, 200);
        PUFF_COLONY = b.comment("Blocks within which other Chorus Crawlers swell too (0: only the one hurt).").defineInRange("puffColonyRange", 6.0, 0.0, 32.0);
        PUFF_COOLDOWN = b.comment("Ticks before the same one can puff again.").defineInRange("puffCooldown", 200, 0, 72000);
        PUFF_BLINK = b.comment("Most blocks to each side the puff blinks you.").defineInRange("puffBlinkRange", 6, 1, 32);
        PUFF_BLINK_DROP = b.comment("It only puts you on ground at most this many blocks above or below you (never into the void).").defineInRange("puffBlinkDrop", 3, 0, 16);
        b.pop();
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

    public static double pounceMin() { return d(POUNCE_MIN, 2.5); }
    public static double pounceMax() { return d(POUNCE_MAX, 6.5); }
    public static int gazeNerveTicks() { return i(GAZE_NERVE, 60); }
    public static int gazeBoldTicks() { return i(GAZE_BOLD, 50); }
    public static double gazeDegrees() { return d(GAZE_DEGREES, 28.0); }
    public static int pounceWindup() { return i(POUNCE_WINDUP, 14); }
    public static int pounceLock() { return i(POUNCE_LOCK, 5); }
    public static double pounceLift() { return d(POUNCE_LIFT, 0.4); }
    public static int pounceCooldown() { return i(POUNCE_COOLDOWN, 90); }
    public static int pounceMissTicks() { return i(POUNCE_MISS, 24); }
    public static int pounceSlowTicks() { return i(POUNCE_SLOW, 30); }
    public static int pounceSlowLevel() { return i(POUNCE_SLOW_LEVEL, 2); }
    public static int retreatTicks() { return i(RETREAT, 50); }
    public static int retreatRange() { return i(RETREAT_RANGE, 10); }
    public static int dropWarning() { return i(DROP_WARN, 12); }
    public static int biters() { return i(BITERS, 2); }
    public static double circleRadius() { return d(CIRCLE_RADIUS, 4.2); }
    public static double ringRoom() { return d(RING_ROOM, 0.5); }
    public static int turnGap() { return i(TURN_GAP, 14); }
    public static int dartTicks() { return i(DART, 11); }
    public static int dartRest() { return i(DART_REST, 6); }
    public static double dartSpeed() { return d(DART_SPEED, 3.6); }
    public static double dashSpeed() { return d(DASH_SPEED, 1.35); }
    public static double noticeRange() { return d(NOTICE_RANGE, 13.0); }
    public static int noticeFreeze() { return i(NOTICE_FREEZE, 16); }
    public static int noticeGap() { return i(NOTICE_GAP, 10); }
    public static int noticeAgain() { return i(NOTICE_AGAIN, 1200); }
    public static int callRest() { return i(CALL_REST, 80); }
    public static double burstBerth() { return d(BURST_BERTH, 2.6); }
    public static int noteStagger() { return i(STAGGER, 32); }
    public static int scatterTicks() { return i(SCATTER, 80); }
    public static double scatterWall() { return d(SCATTER_WALL, 9.0); }
    public static double burstTrigger() { return d(BURST_TRIGGER, 3.5); }
    public static double burstRadius() { return d(BURST_RADIUS, 4.0); }
    public static int burstWindup() { return i(BURST_WINDUP, 30); }
    public static double burstDamage() { return d(BURST_DAMAGE, 4.0); }
    public static double burstEcho() { return d(BURST_ECHO, 1.0); }
    public static double burstEchoRange() { return d(BURST_ECHO_RANGE, 6.5); }
    public static int burstEchoMax() { return i(BURST_ECHO_MAX, 3); }
    public static double burstKnockback() { return d(BURST_KNOCKBACK, 0.9); }
    public static double burstBreakDamage() { return d(BURST_BREAK, 4.0); }
    public static int burstCooldown() { return i(BURST_COOLDOWN, 160); }
    public static int burstStagger() { return i(BURST_STAGGER, 60); }
    public static double deflectArc() { return d(DEFLECT_ARC, 140.0); }
    public static int lashThrow() { return i(LASH_THROW, 4); }
    public static int exposedTicks() { return i(DEFLECT_EXPOSED, 14); }
    public static int cocoonRange() { return i(COCOON_RANGE, 16); }
    public static int cocoonCap() { return i(COCOON_CAP, 4); }
    public static int cocoonStir() { return i(COCOON_STIR, 40); }
    public static int cocoonRestMin() { return i(COCOON_REST_MIN, 300); }
    public static int cocoonRestMax() { return i(COCOON_REST_MAX, 700); }
    public static double puffRadius() { return d(PUFF_RADIUS, 2.5); }
    public static int puffSwell() { return i(PUFF_SWELL, 20); }
    public static int puffColonyDelay() { return i(PUFF_DELAY, 14); }
    public static double puffColonyRange() { return d(PUFF_COLONY, 6.0); }
    public static int puffCooldown() { return i(PUFF_COOLDOWN, 200); }
    public static int puffBlinkRange() { return i(PUFF_BLINK, 6); }
    public static int puffBlinkDrop() { return i(PUFF_BLINK_DROP, 3); }
}
