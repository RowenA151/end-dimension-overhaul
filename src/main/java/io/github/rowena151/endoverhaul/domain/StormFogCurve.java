package io.github.rowena151.endoverhaul.domain;

/**
 * Pure maths of the breath storm's fog (no Minecraft types): how thick it is for a domain of a given age, how it
 * gathers and clears over the storm's life, and how it thins at the storm's edge.
 */
public final class StormFogCurve {
    private StormFogCurve() {}

    /** Blocks of visibility in the storm of a domain that lived {@code days}: thinner for older domains, never below {@code min}. */
    public static int farPlane(int base, double perDay, int min, int days) {
        return (int) Math.max(Math.min(min, base), Math.round(base - Math.max(0, days) * perDay));
    }

    /** 0..1 over the storm's life: eases in over the first {@code fade} ticks and out over the last, 0 outside it. */
    public static float life(long elapsed, int duration, int fade) {
        if (elapsed < 0 || elapsed >= duration) return 0.0F;
        int f = Math.max(1, Math.min(fade, duration / 2));
        double t = Math.min(1.0, Math.min(elapsed, duration - elapsed) / (double) f);
        return (float) (t * t * (3.0 - 2.0 * t));
    }

    /** 0..1 by distance from the storm's centre: full within {@code radius}, thinning to nothing at {@code radius + band}. */
    public static float edge(double distance, double radius, double band) {
        if (distance <= radius) return 1.0F;
        if (band <= 0 || distance >= radius + band) return 0.0F;
        double t = 1.0 - (distance - radius) / band;
        return (float) (t * t * (3.0 - 2.0 * t));
    }

    /** The far plane to draw at {@code strength} (0 = vanilla's, 1 = the storm's own), never beyond vanilla's. */
    public static float blend(float vanilla, float storm, float strength) {
        float s = Math.max(0.0F, Math.min(1.0F, strength));
        return Math.min(vanilla, vanilla + (storm - vanilla) * s);
    }
    /**
     * The fog planes to draw {near, far} at {@code strength} (0 = vanilla's planes untouched, 1 = {@code targetFar}
     * with its near plane at {@code fullNearRatio} of it). The near plane keeps vanilla's near/far ratio and only
     * reaches {@code fullNearRatio} at full strength, so fog never pops in over everything as it starts; it never
     * lies beyond the far plane.
     */
    public static float[] planes(float vanillaNear, float vanillaFar, float targetFar, float strength, float fullNearRatio) {
        float s = Math.max(0.0F, Math.min(1.0F, strength));
        float far = blend(vanillaFar, targetFar, s);
        float ratio = vanillaFar > 1.0E-3F ? Math.max(0.0F, Math.min(1.0F, vanillaNear / vanillaFar)) : fullNearRatio;
        float near = far * (ratio + (fullNearRatio - ratio) * s);
        return new float[] {Math.max(0.0F, Math.min(near, far)), far};
    }

    /** How far toward {@code targetFar} a far plane of {@code far} has come from vanilla's (0..1). */
    public static float strengthOf(float vanillaFar, float targetFar, float far) {
        if (vanillaFar <= targetFar) return far < vanillaFar ? 1.0F : 0.0F;
        return Math.max(0.0F, Math.min(1.0F, (vanillaFar - far) / (vanillaFar - targetFar)));
    }

    /**
     * Frame-rate independent easing: where {@code current} gets to on its way to {@code target} after {@code dt}
     * seconds, closing about 63% of the gap every {@code tau} seconds (0 or less: straight there). NaN current: target.
     */
    public static float ease(float current, float target, double dt, double tau) {
        if (Float.isNaN(current) || tau <= 0) return target;
        double k = 1.0 - Math.exp(-Math.max(0.0, dt) / tau);
        return (float) (current + (target - current) * k);
    }

    /** Smoothstep of {@code t} clamped to 0..1: no corner where a fade starts or ends. */
    public static float smooth(float t) {
        float c = Math.max(0.0F, Math.min(1.0F, t));
        return c * c * (3.0F - 2.0F * c);
    }
}
