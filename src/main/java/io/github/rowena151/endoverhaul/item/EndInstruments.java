package io.github.rowena151.endoverhaul.item;

/**
 * The vanilla Clock in the End (2026-12-18): it reads the Overworld's time of day (the End's own day time follows the
 * Overworld's; its dimension type fixes the sun, so vanilla's clock spins). Pure maths, no Minecraft types.
 */
public final class EndInstruments {
    private EndInstruments() {}

    /** The Overworld's celestial angle for a day time, 0..1 (vanilla DimensionType#timeOfDay with no fixed time). */
    public static double overworldTimeOfDay(long dayTime) {
        double d0 = frac(dayTime / 24000.0 - 0.25);
        double d1 = 0.5 - Math.cos(d0 * Math.PI) / 2.0;
        return (d0 * 2.0 + d1) / 3.0;
    }

    /** A clock face that eases toward its target like vanilla's (one step per game tick). */
    public static final class Wobble {
        private double rotation, rota;
        private long lastTick = Long.MIN_VALUE;
        private boolean started;

        public double step(long gameTime, double target) {
            if (!started) {
                // First look: show the time at once rather than spinning up from noon.
                rotation = target;
                started = true;
            }
            if (gameTime != lastTick) {
                lastTick = gameTime;
                double d = positiveModulo(target - rotation + 0.5, 1.0) - 0.5;
                rota += d * 0.1;
                rota *= 0.9;
                rotation = positiveModulo(rotation + rota, 1.0);
            }
            return rotation;
        }
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    static double positiveModulo(double v, double m) {
        return ((v % m) + m) % m;
    }
}
