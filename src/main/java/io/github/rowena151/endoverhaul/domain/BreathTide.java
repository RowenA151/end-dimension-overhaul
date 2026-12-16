package io.github.rowena151.endoverhaul.domain;

/**
 * The breath tide: the height of a domain's cloud layer follows the moon. Highest at full moon (mean + amplitude),
 * lowest at new moon (mean − amplitude), sliding between them through the eight-day cycle. Pure, so it unit tests.
 */
public final class BreathTide {
    private BreathTide() {}

    /** Ticks in a full lunar cycle: eight Minecraft days. */
    public static final long CYCLE = 8L * 24000L;
    /** Day time of the middle of the first night, when the full moon is overhead. */
    private static final long FULL_MOON = 18000L;

    /** Cloud height at {@code dayTime} (the level's day time, which carries the moon phase). */
    public static double height(long dayTime, int mean, int amplitude) {
        double phase = Math.floorMod(dayTime - FULL_MOON, CYCLE) / (double) CYCLE;
        return mean + amplitude * Math.cos(2.0 * Math.PI * phase);
    }

    /** The tide's height as a fraction: 1 at full moon, 0 at new moon. */
    public static double fraction(long dayTime) {
        return level(dayTime);
    }

    /** How high the tide stands at {@code dayTime}: 1 at full moon, 0 at new moon. The breath storm is heaviest at 1. */
    public static double level(long dayTime) {
        double phase = Math.floorMod(dayTime - FULL_MOON, CYCLE) / (double) CYCLE;
        return 0.5 + 0.5 * Math.cos(2.0 * Math.PI * phase);
    }
}
