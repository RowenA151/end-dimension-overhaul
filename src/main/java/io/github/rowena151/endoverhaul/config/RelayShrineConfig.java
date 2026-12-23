package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Ender Relays' shrines (structures round 4, Dec 23). In {@link EndOverhaulConfig}'s STARTUP spec under
 * {@code relayShrine} (world gen reads it); kept in its own class so the big config file only gains a line.
 */
public final class RelayShrineConfig {
    private RelayShrineConfig() {}

    private static ModConfigSpec.IntValue NEEDLE, CLAW, RIBS, FLOOR;
    private static ModConfigSpec.DoubleValue URN;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The shrine round each generated Ender Relay: a needle with the Relay in its eye, a claw of ribs closing over it, or a fallen needle.").push("relayShrine");
        NEEDLE = b.comment("Height of the needle, in blocks (its broken-off tip hangs over that).").defineInRange("needleHeight", 14, 9, 24);
        CLAW = b.comment("Height of the claw's ribs, in blocks.").defineInRange("clawHeight", 11, 7, 18);
        RIBS = b.comment("Ribs the claw has.").defineInRange("clawRibs", 5, 3, 7);
        FLOOR = b.comment("Radius of the paved round the Relay stands on, in blocks.").defineInRange("floorRadius", 6, 5, 8);
        URN = b.comment("Chance of a First's Urn left by the Relay.").defineInRange("urnChance", 0.6, 0.0, 1.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int needleHeight() { return get(NEEDLE, 14); }
    public static int clawHeight() { return get(CLAW, 11); }
    public static int clawRibs() { return get(RIBS, 5); }
    public static int floorRadius() { return get(FLOOR, 6); }
    public static double urnChance() { return get(URN, 0.6); }
}
