package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Chained Arrows, the Chain Crossbow, the Rebound enchantment and the Shell Shield (Rowen, 2026-12-22), in
 * {@link EndOverhaulConfig}'s STARTUP spec under {@code gear}. Kept in its own class so the big config file only gains a line.
 */
public final class GearConfig {
    private GearConfig() {}

    private static ModConfigSpec.IntValue HOLD, REEL_TICKS, XBOW_DURABILITY, WINDOW, SHELL_WINDOW, REST, REBOUND_WEAR, SHELL_DURABILITY;
    private static ModConfigSpec.DoubleValue SLACK, WIND_IN, STAKE_DEPTH, SNAP, DRAG, GRAVITY, TELEPORT, STRENGTH, REACH, REEL_SPEED, REEL_STOP, REBOUND_SPEED, REBOUND_FIREBALL;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Ranged gear and shields (Rowen, 2026-12-22).").push("gear");
        b.comment("Chained Arrows: the chain stakes what it hits to the ground, and pulls a flier down.").push("chainedArrow");
        HOLD = b.comment("Ticks the stake holds once the chain has wound in.").defineInRange("holdTicks", 100, 1, 6000);
        SLACK = b.comment("Blocks of chain left between the stake and the middle of what it holds.").defineInRange("slack", 2.0, 0.5, 32.0);
        WIND_IN = b.comment("Blocks a tick the chain winds in on a target further off than that (a flier).").defineInRange("windIn", 0.35, 0.02, 4.0);
        STAKE_DEPTH = b.comment("Blocks below the target the chain finds ground to stake to. Further than that, over the void, it only drags its target down.")
                .defineInRange("stakeDepth", 24.0, 1.0, 128.0);
        DRAG = b.comment("Blocks a tick an unstaked chain drags its target down.").defineInRange("dragSpeed", 0.25, 0.0, 4.0);
        SNAP = b.comment("Blocks past the chain's length at which it snaps.").defineInRange("snapAt", 8.0, 1.0, 128.0);
        GRAVITY = b.comment("How fast the arrow drops (a plain arrow: 0.05).").defineInRange("gravity", 0.08, 0.0, 1.0);
        STRENGTH = b.comment("Most blocks a tick the chain moves what strains against it.").defineInRange("strength", 0.9, 0.05, 4.0);
        TELEPORT = b.comment("Blocks in one tick that count as a teleport, which slips this chain and the crossbow's.").defineInRange("teleportAt", 5.0, 1.0, 64.0);
        b.pop();
        b.comment("The Chain Crossbow: a creature its arrow hits is reeled in to you.").push("chainCrossbow");
        REACH = b.comment("Blocks of chain on the crossbow. An arrow that flies further goes on without it.").defineInRange("reach", 20.0, 1.0, 64.0);
        REEL_SPEED = b.comment("Blocks a tick it reels in (less the target's knockback resistance).").defineInRange("reelSpeed", 0.7, 0.05, 4.0);
        REEL_STOP = b.comment("Blocks in front of you it lets go.").defineInRange("reelStop", 1.5, 0.0, 16.0);
        REEL_TICKS = b.comment("Most ticks it pulls before it lets go.").defineInRange("reelTicks", 60, 1, 1200);
        XBOW_DURABILITY = b.comment("Durability (a crossbow: 465).").defineInRange("durability", 620, 1, 100000);
        b.pop();
        b.comment("Rebound, on any shield, and the Shell Shield, which does it unenchanted: a shot met just in time goes back.").push("rebound");
        WINDOW = b.comment("Ticks from starting to raise the shield in which a shot goes back (a shield blocks from the fifth on).").defineInRange("windowTicks", 10, 1, 200);
        SHELL_WINDOW = b.comment("The same for a Shell Shield with Rebound on it.").defineInRange("shellWithReboundTicks", 16, 1, 200);
        REST = b.comment("Ticks the shield must have been down before a raise can send anything back, so tapping it blindly only blocks (0: no rest).")
                .defineInRange("restTicks", 20, 0, 1200);
        REBOUND_FIREBALL = b.comment("Damage a small fireball sent back does to what fire can't hurt (a Blaze), as a plain blow.").defineInRange("fireballBlow", 4.0, 0.0, 100.0);
        REBOUND_SPEED = b.comment("Slowest a returned shot flies, blocks a tick.").defineInRange("minSpeed", 1.5, 0.1, 8.0);
        REBOUND_WEAR = b.comment("Durability a returned shot costs the shield.").defineInRange("wear", 1, 0, 64);
        SHELL_DURABILITY = b.comment("The Shell Shield's durability (a shield: 336).").defineInRange("shellShieldDurability", 504, 1, 100000);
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

    public static int holdTicks() { return i(HOLD, 100); }
    public static double slack() { return d(SLACK, 2.0); }
    public static double windIn() { return d(WIND_IN, 0.35); }
    public static double stakeDepth() { return d(STAKE_DEPTH, 24.0); }
    public static double dragSpeed() { return d(DRAG, 0.25); }
    public static double snapAt() { return d(SNAP, 8.0); }
    public static double strength() { return d(STRENGTH, 0.9); }
    public static double teleportAt() { return d(TELEPORT, 5.0); }
    public static double gravity() { return d(GRAVITY, 0.08); }
    public static double reach() { return d(REACH, 20.0); }
    public static double reelSpeed() { return d(REEL_SPEED, 0.7); }
    public static double reelStop() { return d(REEL_STOP, 1.5); }
    public static int reelTicks() { return i(REEL_TICKS, 60); }
    public static int crossbowDurability() { return i(XBOW_DURABILITY, 620); }
    public static int reboundWindow() { return i(WINDOW, 10); }
    public static int shellReboundWindow() { return i(SHELL_WINDOW, 16); }
    public static int reboundRest() { return i(REST, 20); }
    public static double reboundFireball() { return d(REBOUND_FIREBALL, 4.0); }
    public static double reboundSpeed() { return d(REBOUND_SPEED, 1.5); }
    public static int reboundWear() { return i(REBOUND_WEAR, 1); }
    public static int shellShieldDurability() { return i(SHELL_DURABILITY, 504); }
}
