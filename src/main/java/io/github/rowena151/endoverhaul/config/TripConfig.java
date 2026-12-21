package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.firstsight.TripCost;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The First-sight trip (Rowen, 2026-12-21, change plan "Feature decisions: First-sight trip"): through a First-sight
 * spyglass, lock a well, gate, Eyrie or star, hold while XP drains, and fly the Lattice there. In
 * {@link EndOverhaulConfig}'s spec under {@code firstSight}; kept in its own class so the big config file only gains a line.
 */
public final class TripConfig {
    private TripConfig() {}

    private static ModConfigSpec.BooleanValue ON, REFUND_CANCEL, REFUND_CROUCH;
    private static ModConfigSpec.IntValue CHARGE, BASE, MAX, CROSS, MOUNT, LEASH, LEASH_MAX, LOSE, COMBAT, COOLDOWN, COMPANION_MAX, MAX_TARGETS, WALL_MARGIN;
    private static ModConfigSpec.DoubleValue PER_KM, OFF_WELL_PER_KM, MOVE, COMPANION_RADIUS, COMPANION_SHARE, SPACING, LEASH_RADIUS;

    /** Defines the keys; called inside the {@code firstSight} section while the spec is built. */
    static void define(ModConfigSpec.Builder b) {
        ON = b.comment("Whether a First-sight spyglass held on a locked light (in the End or the Overworld, never the Nether) charges and, paid in XP, flies the Lattice there.")
                .define("trip", true);
        CHARGE = b.comment("Ticks the glass must keep holding a locked light, XP draining, before the trip launches.").defineInRange("tripChargeTicks", 40, 1, 1200);
        BASE = b.comment("Levels every trip costs at least (also the fewest it costs).").defineInRange("tripBaseLevels", 2, 0, 100);
        PER_KM = b.comment("Levels per End km of the trip's length (rounded up together with tripOffWellLevelsPerKm).").defineInRange("tripLevelsPerKm", 1.0, 0.0, 100.0);
        OFF_WELL_PER_KM = b.comment("Levels per End km from the target to the nearest standing First well (wells are the First's road: trips near them are cheap).")
                .defineInRange("tripOffWellLevelsPerKm", 2.0, 0.0, 100.0);
        MAX = b.comment("Most levels a trip costs (before the mount and leash extras).").defineInRange("tripMaxLevels", 30, 0, 1000);
        CROSS = b.comment("Extra levels for a trip from the Overworld (its length measured from your place x8).").defineInRange("tripCrossDimensionLevels", 5, 0, 100);
        MOUNT = b.comment("Extra levels to bring the mount you ride (it lands under you).").defineInRange("tripMountLevels", 2, 0, 100);
        LEASH = b.comment("Extra levels for each leashed creature brought along.").defineInRange("tripLeashLevels", 1, 0, 100);
        LEASH_MAX = b.comment("Most leashed creatures a trip brings.").defineInRange("tripLeashMax", 2, 0, 16);
        LEASH_RADIUS = b.comment("Blocks round you a leashed creature must be within to come along.").defineInRange("tripLeashRadius", 3.0, 0.0, 16.0);
        MOVE = b.comment("Moving more than this many blocks while charging cancels it (and refunds).").defineInRange("tripMoveTolerance", 1.5, 0.1, 16.0);
        LOSE = b.comment("Ticks the glass may be off the locked light while charging before the charge is cancelled (and refunded).").defineInRange("tripLoseTicks", 20, 1, 200);
        COMBAT = b.comment("No charge can start within this many ticks of being hurt (no escape out of a fight).").defineInRange("tripCombatTicks", 100, 0, 12000);
        COOLDOWN = b.comment("Ticks after a trip launches before that player's glass charges again (it can still look and lock).").defineInRange("tripCooldownTicks", 1200, 0, 72000);
        REFUND_CANCEL = b.comment("Whether a charge cancelled before launch (glass lowered, moved, hurt, light lost) gives back every level drained.").define("tripRefundOnCancel", true);
        REFUND_CROUCH = b.comment("Whether crouching out of the Lattice after launch (back where you started) gives the levels back.").define("tripRefundOnCrouch", false);
        COMPANION_RADIUS = b.comment("Blocks from the charging player within which a crouching friend joins the trip.").defineInRange("tripCompanionRadius", 3.0, 0.5, 16.0);
        COMPANION_SHARE = b.comment("Share of the base trip (no mount or leash extras) each friend pays from their own XP, rounded up.").defineInRange("tripCompanionShare", 0.5, 0.0, 4.0);
        COMPANION_MAX = b.comment("Most friends one trip takes along.").defineInRange("tripCompanionMax", 3, 0, 16);
        SPACING = b.comment("Blocks between travellers landing together (friends land in a ring round the leader).").defineInRange("tripCompanionSpacing", 2.0, 1.0, 8.0);
        WALL_MARGIN = b.comment("A target inside a living dragon's domain lands at its storm wall instead, this many End blocks outside it.").defineInRange("tripStormWallMargin", 24, 0, 512);
        MAX_TARGETS = b.comment("Most End targets (wells, gates, Eyries, named lights) one player is sent as horizon figures.").defineInRange("maxTargets", 64, 1, 512);
    }

    private static boolean safe(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static double safe(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean enabled() { return safe(ON, true); }
    public static int chargeTicks() { return safe(CHARGE, 40); }
    public static int leashMax() { return safe(LEASH_MAX, 2); }
    public static double leashRadius() { return safe(LEASH_RADIUS, 3.0); }
    public static double moveTolerance() { return safe(MOVE, 1.5); }
    public static int loseTicks() { return safe(LOSE, 20); }
    public static int combatTicks() { return safe(COMBAT, 100); }
    public static int cooldownTicks() { return safe(COOLDOWN, 1200); }
    public static boolean refundOnCancel() { return safe(REFUND_CANCEL, true); }
    public static boolean refundOnCrouch() { return safe(REFUND_CROUCH, false); }
    public static double companionRadius() { return safe(COMPANION_RADIUS, 3.0); }
    public static int companionMax() { return safe(COMPANION_MAX, 3); }
    public static double spacing() { return safe(SPACING, 2.0); }
    public static int stormWallMargin() { return safe(WALL_MARGIN, 24); }
    public static int maxTargets() { return safe(MAX_TARGETS, 64); }

    /** The price numbers as one pure record. */
    public static TripCost.Params cost() {
        int base = safe(BASE, 2);
        return new TripCost.Params(base, safe(PER_KM, 1.0), safe(OFF_WELL_PER_KM, 2.0), Math.max(base, safe(MAX, 30)), safe(CROSS, 5),
                safe(MOUNT, 2), safe(LEASH, 1), safe(LEASH_MAX, 2), Mth.clamp(safe(COMPANION_SHARE, 0.5), 0.0, 4.0));
    }
}
