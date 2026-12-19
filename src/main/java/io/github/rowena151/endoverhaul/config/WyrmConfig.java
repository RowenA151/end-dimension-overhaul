package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Tended Wyrms (bestiary sphere 3): Wyrms hatched from an egg a player set down by hand, in {@link EndOverhaulConfig}'s
 * STARTUP spec under {@code tendedWyrms}. Kept in their own class so the big config file only gains a line.
 */
public final class WyrmConfig {
    private WyrmConfig() {}

    private static ModConfigSpec.IntValue HOME_RANGE, GEL_COOLDOWN;
    private static ModConfigSpec.DoubleValue SHED_SHARE;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Tended Wyrms: a Wyrm Egg a player sets down (Silk Touch moves one) hatches tended Wyrms. They are always kept (saved,",
                "never ethereal, never taken by a dead domain), stay round the egg's spot when grown, never push or turn on a player, never nest,",
                "shed Wyrm Scales there while nourished (a living domain or a Heart's zone) and shed one at once for Breath Gel.").push("tendedWyrms");
        HOME_RANGE = b.comment("Blocks from its egg's spot a grown tended Wyrm drifts.").defineInRange("homeRange", 12, 2, 64);
        SHED_SHARE = b.comment("A tended Wyrm's time between shed scales, as a share of a wild Wyrm's (wyrms.shedMinTicks..shedMaxTicks).")
                .defineInRange("shedShare", 0.5, 0.05, 10.0);
        GEL_COOLDOWN = b.comment("Fewest ticks between two scales a tended Wyrm sheds for Breath Gel (fed sooner, it takes nothing).")
                .defineInRange("gelShedCooldownTicks", 6000, 0, 7200000);
        b.pop();
    }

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

    public static int homeRange() { return safe(HOME_RANGE, 12); }
    public static double shedShare() { return safeD(SHED_SHARE, 0.5); }
    public static int gelShedCooldownTicks() { return safe(GEL_COOLDOWN, 6000); }
}
