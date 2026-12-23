package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Config (STARTUP, section {@code fray}) for the End's creatures fighting each other (Rowen 2026-12-22; docs/12, "Turned on each other"). */
public final class FrayConfig {
    private FrayConfig() {}

    private static ModConfigSpec.BooleanValue ON, STRAYS;
    private static ModConfigSpec.IntValue HOLD, PATIENCE, BREATHER, HAND, CRASH_TICKS, BLINK_TICKS, AID_MOST, WITNESS, FEUD_EVERY, FEUD_REST, FEUD_STARE, FEUD_MEND;
    private static ModConfigSpec.DoubleValue RANGE, NEAR, CRASH_SPEED, CRASH_DAMAGE, CRASH_PER, CRASH_MOST, DAZZLE, BLINK_RANGE, AID, PACE, FEUD_YIELD, FEUD_WATCHED;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The End's creatures fight each other: one hit by another's shot, swing, leap or dive turns on whoever did it. Dragons and the",
                "Threshold Keeper never do. Which creatures fight, which only flee and which stay out of it: tags endoverhaul:fray/fights, timid and apart.").push("fray");
        ON = b.comment("Off: each only does what it would in vanilla.").define("enabled", true);
        STRAYS = b.comment("Whether a blow meant for you hits the creature that stands in its way, or that it lands on once you stepped aside.").define("strayBlows", true);
        HOLD = b.comment("Ticks without a blow between two that fight before a third one's blow can draw either off.").defineInRange("holdTicks", 60, 0, 1200);
        PATIENCE = b.comment("Ticks without a blow either way after which it gives up on a foe it can't get at, and remembers you.").defineInRange("patienceTicks", 200, 20, 6000);
        RANGE = b.comment("Blocks beyond which it lets a foe go (or as far as it sees its prey, if that is farther: an Enderman's first step is a blink).").defineInRange("range", 32.0, 4.0, 128.0);
        BREATHER = b.comment("Ticks the winner gets its breath before it goes for a player again.").defineInRange("breatherTicks", 40, 0, 1200);
        HAND = b.comment("A kill is yours (loot and experience) if you hit either of them within this many ticks before it.").defineInRange("creditTicks", 200, 0, 12000);
        NEAR = b.comment("Blocks within which you must be when it dies.").defineInRange("creditRange", 48.0, 0.0, 256.0);
        CRASH_SPEED = b.comment("A creature knocked away at this many blocks per tick or faster hurts itself and whichever other it flies into.").defineInRange("crashSpeed", 0.8, 0.1, 10.0);
        CRASH_DAMAGE = b.comment("Damage to each at that speed...").defineInRange("crashDamage", 3.0, 0.0, 100.0);
        CRASH_PER = b.comment("...and more for each block per tick above it...").defineInRange("crashDamagePerSpeed", 4.0, 0.0, 100.0);
        CRASH_MOST = b.comment("...up to this.").defineInRange("crashDamageMax", 8.0, 0.0, 1000.0);
        CRASH_TICKS = b.comment("Ticks after the knock in which that can happen.").defineInRange("crashTicks", 15, 0, 200);
        DAZZLE = b.comment("Blocks within which a dazzled creature strikes at whatever other creature is nearest.").defineInRange("dazzleReach", 8.0, 0.0, 32.0);
        BLINK_RANGE = b.comment("An Enderman farther than this many blocks from its foe, or out of its sight (a shot sent it off, say), teleports back to it...").defineInRange("endermanBlinkRange", 6.0, 1.0, 128.0);
        BLINK_TICKS = b.comment("...this many ticks later.").defineInRange("endermanBlinkTicks", 30, 1, 1200);
        AID = b.comment("Blocks within which others of its side (tags endoverhaul:fray/side/*) come to help one that is struck, if they have nobody to fight. 0: nobody does.").defineInRange("aidRange", 12.0, 0.0, 64.0);
        AID_MOST = b.comment("How many come at most.").defineInRange("aidMost", 2, 0, 16);
        PACE = b.comment("Their wait between two blows against each other, times what it is against you.").defineInRange("pace", 0.4, 0.0, 4.0);
        WITNESS = b.comment("Blocks within which a fight that breaks out is noticed: herds bolt, others look up.").defineInRange("witnessRange", 14, 0, 64);
        b.comment("Quarrels between creatures that can't stand each other (fray/Feuds), with nobody setting them on: a stare, a fight, and one gives way.",
                "Neither dies of it unless a player hit one of them.").push("feud");
        FEUD_EVERY = b.comment("About how many ticks two such stand near each other before they quarrel. 0: never.").defineInRange("everyTicks", 500, 0, 1000000);
        FEUD_REST = b.comment("Ticks before either quarrels again.").defineInRange("restTicks", 6000, 0, 1000000);
        FEUD_STARE = b.comment("Ticks they face each other first.").defineInRange("stareTicks", 45, 0, 600);
        FEUD_YIELD = b.comment("The share of its health at which one gives way.").defineInRange("yieldHealth", 0.4, 0.0, 1.0);
        FEUD_MEND = b.comment("Afterwards each gets back a point of the health it cost them every this many ticks. 0: it doesn't.").defineInRange("mendTicks", 60, 0, 12000);
        FEUD_WATCHED = b.comment("Only with a player this near, in blocks.").defineInRange("watchedRange", 48.0, 0.0, 256.0);
        b.pop();
        b.pop();
    }

    private static <T> T or(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean enabled() { return or(ON, true); }
    public static boolean strayBlows() { return enabled() && or(STRAYS, true); }
    public static int holdTicks() { return or(HOLD, 60); }
    public static int patience() { return or(PATIENCE, 200); }
    public static double range() { return or(RANGE, 32.0); }
    public static int breather() { return or(BREATHER, 40); }
    public static int creditTicks() { return or(HAND, 200); }
    public static double creditRange() { return or(NEAR, 48.0); }
    public static double crashSpeed() { return or(CRASH_SPEED, 0.8); }
    public static double crashDamage() { return or(CRASH_DAMAGE, 3.0); }
    public static double crashPerSpeed() { return or(CRASH_PER, 4.0); }
    public static double crashMost() { return or(CRASH_MOST, 8.0); }
    public static int crashTicks() { return or(CRASH_TICKS, 15); }
    public static double blinkRange() { return or(BLINK_RANGE, 6.0); }
    public static int blinkTicks() { return or(BLINK_TICKS, 30); }
    public static double aidRange() { return or(AID, 12.0); }
    public static int aidMost() { return or(AID_MOST, 2); }
    public static double pace() { return or(PACE, 0.4); }
    public static int witnessRange() { return or(WITNESS, 14); }
    public static int feudEvery() { return enabled() ? or(FEUD_EVERY, 500) : 0; }
    public static int feudRest() { return or(FEUD_REST, 6000); }
    public static int feudStare() { return or(FEUD_STARE, 45); }
    public static double feudYield() { return or(FEUD_YIELD, 0.4); }
    public static int feudMend() { return or(FEUD_MEND, 60); }
    public static double feudWatched() { return or(FEUD_WATCHED, 48.0); }
    public static double dazzleReach() { return or(DAZZLE, 8.0); }
}
