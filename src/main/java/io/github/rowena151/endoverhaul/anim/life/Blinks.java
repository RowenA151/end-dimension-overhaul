package io.github.rowena151.endoverhaul.anim.life;

/**
 * Stateless timing for blinks and twitches: time is cut into slots of about the mean interval; each slot holds one
 * event at a seeded moment (so every viewer sees the same blink, with no sync). Pure maths.
 */
public final class Blinks {
    private Blinks() {}

    /** How shut the eyes are at {@code time} (0 open .. 1 shut): a quick close and a slightly slower open, sometimes twice. */
    public static float closed(float time, int seed, float interval, float duration, float doubleChance) {
        float iv = Math.max(0.5F, interval);
        long slot = (long) Math.floor(time / iv);
        float best = 0;
        for (long s = slot - 1; s <= slot; s++) {
            long h = mix(s * 0x9E3779B97F4A7C15L ^ seed * 0xC2B2AE3D27D4EB4FL);
            float at = s * iv + unit(h) * iv * 0.8F;
            best = Math.max(best, lid(time - at, duration));
            if (unit(mix(h)) < doubleChance) best = Math.max(best, lid(time - at - duration * 1.6F, duration));
        }
        return best;
    }

    private static float lid(float t, float duration) {
        if (t < 0 || t > duration) return 0;
        float u = t / duration;
        return u < 0.35F ? u / 0.35F : 1 - (u - 0.35F) / 0.65F;
    }

    /** A damped flick at a seeded moment in each slot of about {@code interval} seconds: -1..1, 0 between flicks. */
    public static float flick(float time, int seed, float interval, float freq) {
        float iv = Math.max(0.5F, interval);
        long slot = (long) Math.floor(time / iv);
        float sum = 0;
        for (long s = slot - 1; s <= slot; s++) {
            long h = mix(s * 0xD1B54A32D192ED03L ^ seed * 0x94D049BB133111EBL);
            if (unit(mix(h ^ 0x5DEECE66DL)) < 0.35F) continue; // some slots stay still, so flicks don't feel metronomic
            float t = time - (s * iv + unit(h) * iv * 0.7F);
            if (t < 0 || t > 1.2F) continue;
            float sign = (h & 1) == 0 ? 1 : -1;
            sum += sign * (float) (Math.exp(-t * 4.5) * Math.sin(2 * Math.PI * freq * t));
        }
        return Math.max(-1, Math.min(1, sum));
    }

    /** Does a {@link #flick} of this seed and interval begin after {@code from}, by {@code to}? */
    public static boolean flicked(float from, float to, int seed, float interval) {
        float iv = Math.max(0.5F, interval);
        for (long s = (long) Math.floor(from / iv) - 1; s <= (long) Math.floor(to / iv); s++) {
            long h = mix(s * 0xD1B54A32D192ED03L ^ seed * 0x94D049BB133111EBL);
            if (unit(mix(h ^ 0x5DEECE66DL)) < 0.35F) continue;
            float at = s * iv + unit(h) * iv * 0.7F;
            if (at > from && at <= to) return true;
        }
        return false;
    }

    private static float unit(long h) {
        return (h >>> 40) / (float) (1L << 24);
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
