package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.combat.Blow;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.Difficulty;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * How the End's common creatures fight hand to hand (2026-12-22), in {@link EndOverhaulConfig}'s STARTUP spec under
 * {@code mobCombat}: how a group takes turns, and the numbers of each creature's blows. Special attacks (the Crawlers'
 * pounce and burst, the Aberrant's blink, the Shellward's Glare) keep their own sections.
 */
public final class MobCombatConfig {
    private MobCombatConfig() {}

    /** One melee attack's numbers in the config. */
    public static final class BlowSpec implements Supplier<Blow> {
        private final String key, comment;
        private final Blow def;
        private ModConfigSpec.DoubleValue min, reach, damage, step;
        private ModConfigSpec.IntValue windup, recover, miss, cooldown;

        /** Only ever comes after another blow: no range or cooldown of its own. */
        private final boolean followUp;

        private BlowSpec(String key, String comment, Blow def, boolean followUp) {
            this.followUp = followUp;
            this.key = key;
            this.comment = comment;
            this.def = def;
        }

        private void define(ModConfigSpec.Builder b) {
            b.comment(comment).push(key);
            if (!followUp) min = b.comment("It starts with at least this many blocks between it and its target...").defineInRange("minRange", def.min(), 0.0, 16.0);
            reach = b.comment("...and at most this many, hitbox to hitbox; the blow reaches as far.").defineInRange("reach", def.reach(), 0.0, 16.0);
            windup = b.comment("Ticks it holds its wind-up, still turning with you.").defineInRange("windup", def.windup(), 0, MOST_WINDUP);
            recover = b.comment("Ticks it stands after a blow that lands.").defineInRange("recover", def.recover(), 0, 200);
            miss = b.comment("Ticks it stands open after one you dodge or block.").defineInRange("missRecover", def.miss(), 0, 200);
            if (!followUp) cooldown = b.comment("Ticks after that before it may start this attack again.").defineInRange("cooldown", def.cooldown(), 0, 6000);
            damage = b.comment("Damage, times its attack damage.").defineInRange("damageScale", def.damage(), 0.0, 100.0);
            step = b.comment("Most blocks it steps in as it strikes.").defineInRange("step", def.step(), 0.0, 8.0);
            b.pop();
        }

        @Override
        public Blow get() {
            try {
                return reach == null ? def : new Blow(followUp ? 0 : min.get(), reach.get(), windup.get(), recover.get(), miss.get(), followUp ? 0 : cooldown.get(), damage.get(), step.get());
            } catch (IllegalStateException e) {
                return def;
            }
        }
    }

    /** Longest wind-up a blow may have, ticks: the clips and poses that show it hold no longer. */
    public static final int MOST_WINDUP = 40;

    private static final List<BlowSpec> BLOWS = new ArrayList<>();

    private static BlowSpec blow(String key, String comment, double min, double reach, int windup, int recover, int miss, int cooldown, double damage, double step) {
        BlowSpec s = new BlowSpec(key, comment, new Blow(min, reach, windup, recover, miss, cooldown, damage, step), false);
        BLOWS.add(s);
        return s;
    }

    private static BlowSpec followUp(String key, String comment, double reach, int windup, int recover, int miss, double damage, double step) {
        BlowSpec s = new BlowSpec(key, comment, new Blow(0, reach, windup, recover, miss, 0, damage, step), true);
        BLOWS.add(s);
        return s;
    }

    public static final BlowSpec CRAWLER_BITE = blow("crawlerBite", "Seam Crawler: it rears, forelegs up, then lunges and bites.", 0, 0.9, 8, 5, 16, 14, 1.4, 0.9);
    public static final BlowSpec CHIME_BITE = blow("chimeBite", "Chime Crawler: as the Seam Crawler's bite.", 0, 0.9, 8, 5, 16, 16, 1.4, 0.9);
    public static final BlowSpec CHAINBOUND_BITE = blow("chainboundBite", "Chainbound Crawler: slower, heavier.", 0, 0.9, 10, 6, 18, 14, 1.4, 0.9);
    public static final BlowSpec SHELLLESS_BITE = blow("shelllessBite", "Shellless Shulker: it leans back, lid gaping, then snaps shut on you.", 0, 0.9, 8, 6, 16, 16, 1.3, 0.8);
    public static final BlowSpec PEELED_RIGHT = blow("peeledSwipe", "The Peeled: a swipe of its right arm...", 0, 1.3, 10, 6, 18, 12, 1.0, 0.8);
    public static final BlowSpec PEELED_LEFT = followUp("peeledBackhand", "...and, if that lands, one of its left.", 1.5, 9, 8, 20, 0.8, 0.9);
    public static final BlowSpec PEELED_WHIP = blow("peeledWhip", "The Peeled: out of reach, its arm stretches as the First's do and whips straight out.", 1.5, 3.4, 16, 10, 30, 90, 1.3, 0.0);
    public static final BlowSpec ABERRANT_CLAW = blow("aberrantClaw", "Aberrant Enderman: one arm drawn back, then a rake across you...", 0, 1.3, 10, 6, 18, 12, 1.0, 0.8);
    public static final BlowSpec ABERRANT_SECOND = followUp("aberrantSecondClaw", "...and, if that lands, the other.", 1.5, 9, 8, 20, 0.7, 0.9);
    public static final BlowSpec SHELLWARD_BASH = blow("shellwardBash", "Shellward: it rocks back on its hind feet, then shoves with its whole box.", 0, 0.8, 11, 8, 22, 18, 1.2, 1.1);
    public static final BlowSpec STILLED_SHOVE = blow("stilledShove", "The Stilled: both hands drawn back to its ribs, then a shove.", 0, 1.1, 10, 8, 20, 16, 0.6, 0.9);
    public static final BlowSpec STILLED_SLAM = blow("stilledSlam", "The Stilled: both fists and its chains hauled up overhead, then down on the floor before it.", 0, 1.5, 22, 14, 34, 80, 1.5, 0.4);
    public static final BlowSpec YOKED_SWING = blow("yokedSwing", "The Yoked, struck in its irons: it heaves its shoulders and its load round, then swings the load at you.", 0, 1.9, 24, 18, 40, 30, 1.0, 0.0);
    public static final BlowSpec YOKED_STAMP = blow("yokedStamp", "The Yoked: it rears on its hind legs, then comes down with both forefeet and throws you back.", 0, 1.3, 18, 14, 30, 90, 0.5, 0.0);
    public static final BlowSpec KNUCKLEBONE_PINCH = blow("knucklebonePinch", "Knucklebone: it rears, its great claw drawn back and wide open, then snaps it shut in front of it.", 0, 0.9, 10, 8, 20, 24, 1.0, 0.7);
    public static final BlowSpec FIRST_STRIKE = blow("firstStrike", "The First, against an Aberrant or prey: the long arm raised, then brought down (its wind-up is part of the blow's clip).", 0, 1.2, 3, 12, 12, 8, 1.0, 0.6);

    private static ModConfigSpec.IntValue EASY, NORMAL, HARD, GAP;
    private static ModConfigSpec.DoubleValue PROWL, LEAP_BOUNCE, RING, BREATHER, ARC, RISE;
    private static ModConfigSpec.IntValue LEAP_WINDUP, LEAP_LOCK, LEAP_COOLDOWN, LEAP_MISS;
    private static ModConfigSpec.DoubleValue LEAP_MIN, LEAP_MAX, LEAP_LIFT;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("How the End's common creatures fight hand to hand: every blow is wound up, can be stepped out of, and a group takes turns.").push("mobCombat");
        EASY = b.comment("Most creatures attacking one target at once on Easy (bosses don't count); the others prowl round it.").defineInRange("attackersEasy", 1, 1, 64);
        NORMAL = b.comment("On Normal.").defineInRange("attackersNormal", 2, 1, 64);
        HARD = b.comment("On Hard.").defineInRange("attackersHard", 3, 1, 64);
        GAP = b.comment("Ticks at least between the starts, and between the blows, of two attacks on the same target. Under 11, vanilla's moment of safety after a hit swallows the second blow.").defineInRange("attackGap", 11, 0, 200);
        RING = b.comment("Blocks from the target the waiting ones prowl at.").defineInRange("ringRadius", 3.2, 0.5, 16.0);
        PROWL = b.comment("How fast it sidesteps round the target as it waits, times its walking speed.").defineInRange("prowlSpeed", 0.5, 0.0, 2.0);
        BREATHER = b.comment("Blocks one keeps off between its own blows when no one else is at it.").defineInRange("breatherRadius", 1.4, 0.0, 16.0);
        ARC = b.comment("Width in degrees of the arc in front of an attacker its blows hit.").defineInRange("strikeArc", 110.0, 1.0, 360.0);
        RISE = b.comment("Blocks above or below it a blow still reaches.").defineInRange("strikeRise", 0.8, 0.0, 8.0);
        for (BlowSpec s : BLOWS) s.define(b);
        b.comment("Shellless Shulker: from a few blocks off it squashes flat, then springs at where you stood. It bounces off you, or splats.").push("shelllessLeap");
        LEAP_MIN = b.comment("It leaps at targets at least this many blocks off...").defineInRange("minRange", 2.2, 0.0, 16.0);
        LEAP_MAX = b.comment("...and at most this many (0: never).").defineInRange("maxRange", 5.0, 0.0, 16.0);
        LEAP_WINDUP = b.comment("Ticks it squashes down before it springs.").defineInRange("windup", 12, 1, MOST_WINDUP);
        LEAP_LOCK = b.comment("Ticks before the spring at which it stops following you.").defineInRange("lock", 5, 0, 100);
        LEAP_LIFT = b.comment("Upward speed of the spring, blocks per tick.").defineInRange("lift", 0.4, 0.1, 1.5);
        LEAP_BOUNCE = b.comment("How hard it bounces back off you after one that lands, blocks per tick.").defineInRange("bounce", 0.35, 0.0, 2.0);
        LEAP_COOLDOWN = b.comment("Ticks between leaps.").defineInRange("cooldown", 60, 0, 6000);
        LEAP_MISS = b.comment("Ticks it lies splatted after one that misses.").defineInRange("missTicks", 20, 0, 200);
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

    /** Most common creatures attacking one target at once. */
    public static int attackers(Difficulty d) {
        return switch (d) {
            case HARD -> i(HARD, 3);
            case NORMAL -> i(NORMAL, 2);
            default -> i(EASY, 1);
        };
    }

    public static int gap() { return i(GAP, 11); }
    public static double ringRadius() { return d(RING, 3.2); }
    public static double prowlSpeed() { return d(PROWL, 0.5); }
    public static double leapBounce() { return d(LEAP_BOUNCE, 0.35); }
    public static double breather() { return d(BREATHER, 1.4); }
    public static double arc() { return d(ARC, 110.0); }
    public static double rise() { return d(RISE, 0.8); }
    public static double leapMin() { return d(LEAP_MIN, 2.2); }
    public static double leapMax() { return d(LEAP_MAX, 5.0); }
    public static int leapWindup() { return i(LEAP_WINDUP, 12); }
    public static int leapLock() { return i(LEAP_LOCK, 5); }
    public static double leapLift() { return d(LEAP_LIFT, 0.4); }
    public static int leapCooldown() { return i(LEAP_COOLDOWN, 60); }
    public static int leapMissTicks() { return i(LEAP_MISS, 20); }
}
