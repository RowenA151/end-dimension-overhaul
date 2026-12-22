package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The drawn chain shot (change plan Dec 21, dragon track: "Chain Posts are redone as a real chain, drawn in the world and
 * shot out as a projectile that pulls the player down"), shared by the Chain Post, the crystal towers' Crystal Ward
 * Chain and the Chain Anchors. In {@link EndOverhaulConfig}'s STARTUP spec under {@code chains}; its own class so the
 * big config file only gains a line. A chain never deals fall damage: it is an anti-elytra rule, not a kill.
 */
public final class ChainConfig {
    private ChainConfig() {}

    private static ModConfigSpec.IntValue FOLD, WARD_RANGE, WARD_TELEGRAPH, WARD_COOLDOWN, ANCHOR_RANGE, BIND, RECHARGE, GLOBAL;
    private static ModConfigSpec.DoubleValue POST_SPEED, HOMING, MAX_RANGE, WARD_DAMAGE, WARD_SPEED, WARD_ABOVE, WARD_COIL, WARD_REAR, WARD_THICK, ANCHOR_SPEED, BOUND_HEIGHT;
    private static ModConfigSpec.BooleanValue WARD;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The drawn chain shot: one slow chain, drawn the whole way from where it is fixed, that pulls whoever it catches to the",
                "ground (elytra folded, no fall damage). Fired by Chain Posts, by the crystal towers at fliers, and from Chain Anchors at the dragon.")
                .push("chains");
        POST_SPEED = b.comment("Blocks a tick a Chain Post's chain flies.").defineInRange("postShotSpeed", 1.2, 0.1, 8.0);
        HOMING = b.comment("Most degrees a tick a chain in flight turns after its target (low: a sharp turn dodges it).")
                .defineInRange("homingDegrees", 3.0, 0.0, 180.0);
        MAX_RANGE = b.comment("A chain that has flown this far without catching anything falls slack and is drawn back.")
                .defineInRange("maxRange", 64.0, 4.0, 256.0);
        FOLD = b.comment("Ticks a caught flier's elytra stay folded (it cannot glide again until then).").defineInRange("elytraFoldTicks", 100, 0, 1200);
        WARD = b.comment("Crystal Ward Chain: a tower's crystal shoots a chain at a player flying (or riding a flier) near it, or standing",
                "well above it, while it stands. It stops elytra cheese in the tower phase.").define("crystalWard", true);
        WARD_DAMAGE = b.comment("Damage a Crystal Ward Chain does when it catches someone.").defineInRange("crystalWardDamage", 2.0, 0.0, 40.0);
        WARD_SPEED = b.comment("Blocks a tick a Crystal Ward Chain flies.").defineInRange("crystalWardSpeed", 1.2, 0.1, 8.0);
        WARD_RANGE = b.comment("How far from its crystal a Crystal Ward Chain reaches (blocks).").defineInRange("crystalWardRange", 32, 1, 128);
        WARD_ABOVE = b.comment("A player standing more than this many blocks above a crystal is shot at even if not flying.")
                .defineInRange("crystalWardTriggerAbove", 4.0, 0.0, 64.0);
        WARD_TELEGRAPH = b.comment("Ticks a crystal winds up (its chain uncoils round it and rears at its target, rattling) before its chain flies.")
                .defineInRange("crystalWardTelegraphTicks", 20, 0, 200);
        WARD_COIL = b.comment("How far out its chain winds round a crystal winding up, blocks.").defineInRange("crystalWardCoil", 1.7, 0.2, 8.0);
        WARD_REAR = b.comment("How far the chain's loose end rears toward its target before it is thrown, blocks.").defineInRange("crystalWardRear", 7.0, 0.0, 32.0);
        WARD_THICK = b.comment("How thick that uncoiling chain is, times the thrown one.").defineInRange("crystalWardThickness", 1.5, 0.25, 8.0);
        WARD_COOLDOWN = b.comment("Ticks between one crystal's chains.").defineInRange("crystalWardCooldown", 160, 1, 6000);
        ANCHOR_RANGE = b.comment("Chain Anchor: the dragon must be within this many blocks for an anchor to chain it down.")
                .defineInRange("anchorRange", 24, 1, 128);
        ANCHOR_SPEED = b.comment("Blocks a tick an anchor's chain flies at the dragon.").defineInRange("anchorShotSpeed", 1.8, 0.1, 8.0);
        BIND = b.comment("Ticks a chained dragon is held low by an anchor.").defineInRange("bindTicks", 100, 1, 1200);
        BOUND_HEIGHT = b.comment("How far above its anchor a chained dragon is held (blocks).").defineInRange("boundHeight", 6.0, 0.0, 32.0);
        RECHARGE = b.comment("Ticks before a spent anchor can chain again.").defineInRange("anchorRecharge", 600, 1, 72000);
        GLOBAL = b.comment("Ticks after a bind ends before any anchor can chain the same dragon again.").defineInRange("globalBindCooldown", 600, 0, 72000);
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

    private static boolean safeB(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double postShotSpeed() { return safeD(POST_SPEED, 1.2); }
    public static double homingDegrees() { return safeD(HOMING, 3.0); }
    public static double maxRange() { return safeD(MAX_RANGE, 64.0); }
    public static int elytraFoldTicks() { return safe(FOLD, 100); }
    public static boolean crystalWard() { return safeB(WARD, true); }
    public static double crystalWardDamage() { return safeD(WARD_DAMAGE, 2.0); }
    public static double crystalWardSpeed() { return safeD(WARD_SPEED, 1.2); }
    public static int crystalWardRange() { return safe(WARD_RANGE, 32); }
    public static double crystalWardTriggerAbove() { return safeD(WARD_ABOVE, 4.0); }
    public static int crystalWardTelegraphTicks() { return safe(WARD_TELEGRAPH, 20); }
    public static double crystalWardCoil() { return safeD(WARD_COIL, 1.7); }
    public static double crystalWardRear() { return safeD(WARD_REAR, 7.0); }
    public static double crystalWardThick() { return safeD(WARD_THICK, 1.5); }
    public static int crystalWardCooldown() { return safe(WARD_COOLDOWN, 160); }
    public static int anchorRange() { return safe(ANCHOR_RANGE, 24); }
    public static double anchorShotSpeed() { return safeD(ANCHOR_SPEED, 1.8); }
    public static int bindTicks() { return safe(BIND, 100); }
    public static double boundHeight() { return safeD(BOUND_HEIGHT, 6.0); }
    public static int anchorRecharge() { return safe(RECHARGE, 600); }
    public static int globalBindCooldown() { return safe(GLOBAL, 600); }
}
