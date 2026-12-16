package io.github.rowena151.endoverhaul.weather;

/**
 * The domain weather scheduler, pure maths with no Minecraft types. A domain is in one weather at a time; when a
 * weather ends there is a cooldown of clear sky, then every check rolls the next weather from weights that move from
 * young to old as the domain ages. A Mote Swarm comes only at night and ends at dawn.
 */
public final class WeatherMath {
    private WeatherMath() {}

    /**
     * Per-kind weights, indexed by {@link WeatherKind#ordinal()}, for a young domain and an old one, with the age in
     * days at which a domain counts as old (weights blend linearly in between).
     */
    public record Weights(double[] young, double[] old, double matureDays) {
        public Weights {
            if (young.length != WeatherKind.values().length || old.length != WeatherKind.values().length)
                throw new IllegalArgumentException("one weight per weather kind");
        }

        /** The blended weight of {@code k} at {@code ageDays}. */
        public double at(WeatherKind k, double ageDays) {
            double t = matureDays <= 0 ? 1.0 : Math.max(0.0, Math.min(1.0, ageDays / matureDays));
            return Math.max(0.0, young[k.ordinal()] + (old[k.ordinal()] - young[k.ordinal()]) * t);
        }
    }

    /** Per-kind lengths and cooldowns in ticks, indexed by ordinal (CLEAR's entries are unused). */
    public record Timing(int[] minTicks, int[] maxTicks, int[] cooldownTicks) {}

    /** A domain's weather: what it is, when it started, until when, and when the next may start (after it ends). */
    public record State(WeatherKind kind, long start, long until, long nextAllowed) {
        public static final State CLEAR = new State(WeatherKind.CLEAR, 0L, 0L, 0L);
    }

    /** Whether {@code dayTime} (vanilla day ticks) is night: the moon is up, 13000 to 23000. */
    public static boolean night(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t >= 13000L && t < 23000L;
    }

    /**
     * Picks a weather from {@code roll} in [0, 1). {@code emberBoost} multiplies Ember Fall's weight (the Enhanced
     * Grove's hook); Mote Swarm has no weight by day.
     */
    public static WeatherKind pick(double roll, double ageDays, boolean night, double emberBoost, Weights w) {
        WeatherKind[] all = WeatherKind.values();
        double[] ws = new double[all.length];
        double total = 0;
        for (WeatherKind k : all) {
            double x = w.at(k, ageDays);
            if (k == WeatherKind.EMBER_FALL) x *= Math.max(0.0, emberBoost);
            if (k == WeatherKind.MOTE_SWARM && !night) x = 0;
            ws[k.ordinal()] = x;
            total += x;
        }
        if (total <= 0) return WeatherKind.CLEAR;
        double r = Math.max(0.0, Math.min(roll, 0.999999999)) * total;
        for (WeatherKind k : all) {
            r -= ws[k.ordinal()];
            if (r < 0) return k;
        }
        return all[all.length - 1];
    }

    /** A length in ticks for {@code k} from {@code roll} in [0, 1). */
    public static int duration(WeatherKind k, double roll, Timing t) {
        int lo = t.minTicks()[k.ordinal()], hi = Math.max(lo, t.maxTicks()[k.ordinal()]);
        return lo + (int) Math.floor(Math.max(0.0, Math.min(roll, 0.999999999)) * (hi - lo + 1));
    }

    /**
     * One scheduler check at {@code now}: ends a weather whose time is up (or a Mote Swarm at dawn) and starts the
     * cooldown; once the cooldown is over, rolls the next. {@code pickRoll} picks the kind and {@code lengthRoll} its
     * length. Returns the same state when nothing changes.
     */
    public static State step(State s, long now, boolean night, double ageDays, double emberBoost, double pickRoll, double lengthRoll,
            Weights w, Timing t) {
        if (s.kind() != WeatherKind.CLEAR) {
            boolean over = now >= s.until() || (s.kind() == WeatherKind.MOTE_SWARM && !night);
            return over ? new State(WeatherKind.CLEAR, now, now, now + t.cooldownTicks()[s.kind().ordinal()]) : s;
        }
        if (now < s.nextAllowed()) return s;
        WeatherKind k = pick(pickRoll, ageDays, night, emberBoost, w);
        if (k == WeatherKind.CLEAR) return s;
        return new State(k, now, now + duration(k, lengthRoll, t), now);
    }

    /** Forces {@code k} at {@code now} for {@code ticks} (the admin command); CLEAR ends the weather with no cooldown. */
    public static State force(WeatherKind k, long now, int ticks) {
        return k == WeatherKind.CLEAR ? new State(WeatherKind.CLEAR, now, now, now) : new State(k, now, now + Math.max(1, ticks), now);
    }

    /** Ticks left of a weather at {@code now} (0 when clear or over). */
    public static long remaining(State s, long now) {
        return s.kind() == WeatherKind.CLEAR ? 0 : Math.max(0, s.until() - now);
    }

    /** Ticks between storm strikes: {@code min} to {@code max} from {@code roll}. */
    public static int strikeGap(double roll, int min, int max) {
        int hi = Math.max(min, max);
        return min + (int) Math.floor(Math.max(0.0, Math.min(roll, 0.999999999)) * (hi - min + 1));
    }

    /** A smooth 0..1 ramp in and out over {@code fade} ticks at each end of a weather from {@code start} to {@code until}. */
    public static double intensity(long now, long start, long until, int fade) {
        if (now < start || now >= until) return 0;
        if (fade <= 0) return 1;
        double in = (now - start) / (double) fade, out = (until - now) / (double) fade;
        double x = Math.max(0.0, Math.min(1.0, Math.min(in, out)));
        return x * x * (3 - 2 * x);
    }
}
