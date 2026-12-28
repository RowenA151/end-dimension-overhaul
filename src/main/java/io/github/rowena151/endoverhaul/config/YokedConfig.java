package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The Yoked (docs/12): the End Cities' beasts of burden. In {@link EndOverhaulConfig}'s STARTUP spec under {@code yoked} (world gen reads it). */
public final class YokedConfig {
    private YokedConfig() {}

    private static ModConfigSpec.DoubleValue CITY_CHANCE, DECAYED_CHANCE, HEALTH, SPEED, HUNKER_SHARE, HUNKER_BELOW, GATHER, DAMAGE, KNOCKBACK, THROW;
    private static ModConfigSpec.IntValue XP, CHAIN, STRIKES, LOAD, SLOTS, BLINK, HUNKER, UNLOAD, UNLOAD_TICKS, HEAL, CHECK, ANGER;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The Yoked: huge, gentle Enderman-kin the dragons keep to haul purpur. Break its irons with a pickaxe and it follows you and carries",
                "your things. Struck in its irons it hits back (its blows are mobCombat.yokedSwing and yokedStamp); one that is free never fights.").push("yoked");
        CITY_CHANCE = b.comment("Chance that a Domain City has one at its foot (0: none generate). It needs level ground there.").defineInRange("cityChance", 0.75, 0.0, 1.0);
        DECAYED_CHANCE = b.comment("Chance that a Decaying City has one, already free.").defineInRange("decayedCityChance", 0.35, 0.0, 1.0);
        HEALTH = b.comment("Health.").defineInRange("health", 60.0, 1.0, 1024.0);
        SPEED = b.comment("Movement speed at a trot; the default keeps up with a sprinting player.").defineInRange("movementSpeed", 0.35, 0.0, 2.0);
        XP = b.comment("Experience it drops.").defineInRange("xp", 0, 0, 1000);
        CHAIN = b.comment("Blocks from its place a chained one can walk.").defineInRange("chainLength", 5, 1, 32);
        STRIKES = b.comment("Strokes of a pickaxe that break its irons.").defineInRange("strikes", 3, 1, 32);
        LOAD = b.comment("Purpur blocks that slide off its back when it is freed.").defineInRange("loadDrops", 16, 0, 256);
        SLOTS = b.comment("Stacks it can carry for you. Lowered, one that already carries more loses what no longer fits.").defineInRange("packSlots", 27, 1, 54);
        GATHER = b.comment("Blocks round it within which it picks up dropped items of a kind it already carries (0: never).").defineInRange("gatherRange", 2.5, 0.0, 16.0);
        UNLOAD = b.comment("Blocks round it within which, kneeling, it empties its load into chests, barrels and shulker boxes (0: never).").defineInRange("unloadRange", 2, 0, 8);
        UNLOAD_TICKS = b.comment("Ticks each stack takes it.").defineInRange("unloadTicks", 8, 1, 1200);
        BLINK = b.comment("Blocks away from you at which it blinks to your side (0: never).").defineInRange("blinkRange", 24, 0, 128);
        DAMAGE = b.comment("Damage of its load swung at you, for one struck in its irons (each blow scales it: mobCombat.yokedSwing, yokedStamp).").defineInRange("attackDamage", 8.0, 0.0, 200.0);
        KNOCKBACK = b.comment("Knockback of its blows.").defineInRange("attackKnockback", 1.0, 0.0, 5.0);
        THROW = b.comment("How hard its stamp throws whoever is right beside it back, besides that.").defineInRange("stampThrow", 0.9, 0.0, 5.0);
        ANGER = b.comment("Ticks after your last blow for which it hits back when you come within reach of its chain (0: it never does).").defineInRange("angerTicks", 200, 0, 72000);
        HUNKER_BELOW = b.comment("Share of its health below which a blow makes it draw itself in under its load. A free one does so at any blow.").defineInRange("hunkerBelow", 0.35, 0.0, 1.0);
        HUNKER = b.comment("Ticks it stays drawn in under its load after a blow (0: it never does).").defineInRange("hunkerTicks", 80, 0, 12000);
        HUNKER_SHARE = b.comment("Share of a blow that reaches it then.").defineInRange("hunkerDamage", 0.35, 0.0, 1.0);
        HEAL = b.comment("Ticks in which it gets a point of health back (0: never).").defineInRange("healTicks", 60, 0, 24000);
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

    public static double cityChance() { return get(CITY_CHANCE, 0.75); }
    public static double decayedCityChance() { return get(DECAYED_CHANCE, 0.35); }
    public static double health() { return get(HEALTH, 60.0); }
    public static double movementSpeed() { return get(SPEED, 0.35); }
    public static int xp() { return get(XP, 0); }
    public static int chainLength() { return get(CHAIN, 5); }
    public static int strikes() { return get(STRIKES, 3); }
    public static int loadDrops() { return get(LOAD, 16); }
    public static int packSlots() { return get(SLOTS, 27); }
    public static double gatherRange() { return get(GATHER, 2.5); }
    public static int unloadRange() { return get(UNLOAD, 2); }
    public static int unloadTicks() { return get(UNLOAD_TICKS, 8); }
    public static int blinkRange() { return get(BLINK, 24); }
    public static double attackDamage() { return get(DAMAGE, 8.0); }
    public static double attackKnockback() { return get(KNOCKBACK, 1.0); }
    public static double stampThrow() { return get(THROW, 0.9); }
    public static int angerTicks() { return get(ANGER, 200); }
    public static double hunkerBelow() { return get(HUNKER_BELOW, 0.35); }
    public static int hunkerTicks() { return get(HUNKER, 80); }
    public static double hunkerDamage() { return get(HUNKER_SHARE, 0.35); }
    public static int healTicks() { return get(HEAL, 60); }
    public static int checkTicks() { return get(CHECK, 40); }
}
