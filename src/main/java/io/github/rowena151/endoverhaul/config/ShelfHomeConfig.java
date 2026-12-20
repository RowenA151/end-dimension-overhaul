package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Drift fields and Hoard Crystals at home (gameplay audit ticket C), in {@link EndOverhaulConfig}'s STARTUP spec under
 * {@code shelfHome}: a working placed Drift Crystal (fed XP, a Dragon Heart or an End Crystal) holds Suspended End Stone
 * and grows Shelf Crystal Buds slowly, paying XP from its store for each stage; a Hoard Crystal touching a placed Drift
 * Crystal or a Lift Pad feeds it XP a little at a time. Kept in their own class so the big config file only gains a line.
 */
public final class ShelfHomeConfig {
    private ShelfHomeConfig() {}

    /** The most charges a Hoard Crystal can be configured to hold (its block state counts the ones drawn, 0 to 15). */
    public static final int MAX_CHARGES = 16;

    private static ModConfigSpec.BooleanValue HOLDS_STONE;
    private static ModConfigSpec.DoubleValue BUD_GROWTH;
    private static ModConfigSpec.IntValue BUD_XP, BATTERY_XP, BATTERY_LOW, BATTERY_CHARGES, BATTERY_TICKS;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Drift fields and Hoard Crystals at home: a working placed Drift Crystal (fed XP, on a Dragon Heart or by an End Crystal) holds",
                "Suspended End Stone and grows Shelf Crystal Buds slowly for XP; a Hoard Crystal touching a placed Drift Crystal or a Lift Pad feeds it.")
                .push("shelfHome");
        HOLDS_STONE = b.comment("Whether a working placed Drift Crystal's field holds Suspended End Stone up, as a grown one's does (off: only grown fields).")
                .define("placedHoldsStone", true);
        BUD_GROWTH = b.comment("A Shelf Crystal Bud's growth in a working placed field, as a share of shelf.budGrowthChance (0 turns it off; grown fields grow at the full chance).")
                .defineInRange("placedBudGrowth", 0.25, 0.0, 1.0);
        BUD_XP = b.comment("XP points a placed Drift Crystal pays from its store for each stage a bud in its field grows; with too little stored the bud waits (0: free).")
                .defineInRange("budXp", 5, 0, 10000);
        BATTERY_XP = b.comment("XP points a Hoard Crystal touching a placed Drift Crystal or a Lift Pad feeds it each time its store runs low (0 turns the battery off).",
                "XP a Hoard Crystal fed in runs the pad or crystal but never spills back out when it is broken.").defineInRange("batteryXp", 30, 0, 10000);
        BATTERY_LOW = b.comment("A placed Drift Crystal's or Lift Pad's store counts as low (and draws from a touching Hoard Crystal) under this many XP points,",
                "so the Hoard keeps its charge while the store has XP.").defineInRange("batteryLowXp", 10, 1, 10000);
        BATTERY_CHARGES = b.comment("Times a Hoard Crystal feeds before it is spent and turns back to End Stone (mined part spent, it gives that share of its XP).")
                .defineInRange("batteryCharges", 4, 1, MAX_CHARGES);
        BATTERY_TICKS = b.comment("Ticks between a placed Drift Crystal's or Lift Pad's looks for a touching Hoard Crystal to draw from (a slow battery).")
                .defineInRange("batteryTicks", 200, 1, 72000);
        b.pop();
    }

    public static boolean placedHoldsStone() {
        try {
            return HOLDS_STONE == null || HOLDS_STONE.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public static double placedBudGrowth() { return safeD(BUD_GROWTH, 0.25); }
    public static int budXp() { return safe(BUD_XP, 5); }
    public static int batteryXp() { return safe(BATTERY_XP, 30); }
    public static int batteryLowXp() { return safe(BATTERY_LOW, 10); }
    public static int batteryCharges() { return safe(BATTERY_CHARGES, 4); }
    public static int batteryTicks() { return safe(BATTERY_TICKS, 200); }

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
}
