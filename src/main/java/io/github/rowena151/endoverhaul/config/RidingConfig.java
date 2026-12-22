package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * How riding feels and how its controls are taught (Rowen 2026-12-22), in {@link EndOverhaulConfig}'s STARTUP spec under
 * {@code riding}. The view and sound values are read by the rider's own game; the rest by the server.
 */
public final class RidingConfig {
    private RidingConfig() {}

    private static ModConfigSpec.BooleanValue LESSONS, WYRM_STICK;
    private static ModConfigSpec.IntValue DELAY, SHOW, REPEAT;
    private static ModConfigSpec.DoubleValue GLIDE_STEER, FOV, FOV_FROM, FOV_FULL, WIND, CAMERA_DRIFTER, CAMERA_DRIFTER_RISE, CAMERA_LITH;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Riding: the short lines that teach a mount's controls, and how riding looks and sounds.").push("riding");
        LESSONS = b.comment("Whether a rider is told a mount's controls on the action bar, by the keys they have set. Each line stops for good once they have done what it says.")
                .define("lessons", true);
        DELAY = b.comment("Ticks after getting on before the first line (vanilla's own \"Press ... to dismount\" shows first).").defineInRange("lessonDelayTicks", 60, 0, 1200);
        SHOW = b.comment("Ticks a line stays up.").defineInRange("lessonShowTicks", 120, 20, 1200);
        REPEAT = b.comment("Ticks from one showing of a line to the next, while its rider has not done it.").defineInRange("lessonRepeatTicks", 500, 40, 72000);
        WYRM_STICK = b.comment("Whether a tamed Elder Wyrm obeys only a rider holding a Breathbloom on a Stick. Off: it obeys any rider, and the stick only spurs it on.")
                .define("elderWyrmNeedsStick", false);
        GLIDE_STEER = b.comment("Share of a gliding Vaulter's sideways speed that turns to where it faces each tick, so its rider can steer the way down (0: it only drifts straight on).")
                .defineInRange("vaulterGlideSteer", 0.1, 0.0, 1.0);
        FOV = b.comment("How much a rider's view widens at full speed (0.12 is 12%; scaled by the FOV Effects setting; 0 turns it off).").defineInRange("speedView", 0.12, 0.0, 1.0);
        FOV_FROM = b.comment("Blocks a tick a mount moves before its rider's view starts to widen.").defineInRange("speedViewFrom", 0.45, 0.0, 10.0);
        FOV_FULL = b.comment("Blocks a tick at which it is widest and the wind is loudest.").defineInRange("speedViewFull", 1.8, 0.05, 10.0);
        WIND = b.comment("Loudest the wind gets for a rider in the air (0 turns it off).").defineInRange("windVolume", 0.45, 0.0, 1.0);
        CAMERA_DRIFTER = b.comment("Blocks the third-person camera stands back from a Void Drifter's rider (vanilla's is 4).").defineInRange("drifterCameraDistance", 7.0, 4.0, 32.0);
        CAMERA_DRIFTER_RISE = b.comment("How much of a Void Drifter rider's upward look the third-person camera follows: 1 is all of it, as in vanilla, which puts the camera under its body.").defineInRange("drifterCameraRise", 0.2, 0.0, 1.0);
        CAMERA_LITH = b.comment("Blocks the third-person camera stands back from a Lith's rider.").defineInRange("lithCameraDistance", 8.0, 4.0, 32.0);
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

    public static boolean lessons() { return safeB(LESSONS, true); }
    public static int lessonDelay() { return safe(DELAY, 60); }
    public static int lessonShow() { return safe(SHOW, 120); }
    public static int lessonRepeat() { return Math.max(lessonShow(), safe(REPEAT, 500)); }
    public static boolean elderWyrmNeedsStick() { return safeB(WYRM_STICK, false); }
    public static double vaulterGlideSteer() { return safeD(GLIDE_STEER, 0.1); }
    public static double speedView() { return safeD(FOV, 0.12); }
    public static double speedViewFrom() { return safeD(FOV_FROM, 0.45); }
    public static double speedViewFull() { return Math.max(speedViewFrom() + 0.01, safeD(FOV_FULL, 1.8)); }
    public static double windVolume() { return safeD(WIND, 0.45); }
    public static double drifterCamera() { return safeD(CAMERA_DRIFTER, 7.0); }
    public static double drifterCameraRise() { return safeD(CAMERA_DRIFTER_RISE, 0.2); }
    public static double lithCamera() { return safeD(CAMERA_LITH, 8.0); }
}
