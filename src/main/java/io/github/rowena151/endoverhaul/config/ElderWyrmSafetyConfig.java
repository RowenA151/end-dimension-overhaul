package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Elder Wyrm's edge safety (audit 2026-12-19, combat ticket B), in {@link EndOverhaulConfig}'s STARTUP spec under
 * {@code elderWyrmSafety}: steered past the breath's edge out over the void it turns back rather than sinking into it.
 * Kept in its own class so the big config file only gains a line.
 */
public final class ElderWyrmSafetyConfig {
    private ElderWyrmSafetyConfig() {}

    private static ModConfigSpec.BooleanValue ON;
    private static ModConfigSpec.IntValue DROP, GRACE, MESSAGE;
    private static ModConfigSpec.DoubleValue SPEED;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("The Elder Wyrm at the breath's edge (audit 2026-12-19): flown or left out over the void where the breath no longer holds it",
                "up, it keeps its flight and turns back to the last place the breath held it (after edgeGraceTicks, to the last ground it",
                "flew over), whatever its rider steers, and settles only once there is ground under it. It is never lost to the void.").push("elderWyrmSafety");
        ON = b.comment("Whether an Elder Wyrm turns back at the breath's edge over the void (off: it sinks there, into the void).").define("enabled", true);
        DROP = b.comment("Blocks under it searched for ground: with nothing solid within this many blocks below, it is over the void.")
                .defineInRange("edgeDrop", 24, 1, 256);
        GRACE = b.comment("Ticks it makes for the last place the breath held it; still without breath after that (the domain died, the Heart",
                "was taken), it makes for the last ground it flew over instead.").defineInRange("edgeGraceTicks", 100, 0, 72000);
        SPEED = b.comment("Its speed turning back, as a share of elderWyrm.flySpeed.").defineInRange("edgeReturnSpeed", 0.5, 0.05, 4.0);
        MESSAGE = b.comment("Ticks between \"The breath thins here\" on its rider's action bar while it turns back (0: never).")
                .defineInRange("messageTicks", 40, 0, 1200);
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

    public static boolean enabled() { return safeB(ON, true); }
    public static int edgeDrop() { return safe(DROP, 24); }
    public static int edgeGraceTicks() { return safe(GRACE, 100); }
    public static double edgeReturnSpeed() { return safeD(SPEED, 0.5); }
    public static int messageTicks() { return safe(MESSAGE, 40); }
}
