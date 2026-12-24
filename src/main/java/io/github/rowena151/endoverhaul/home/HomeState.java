package io.github.rowena151.endoverhaul.home;

import java.util.Arrays;

/**
 * Who of a nest's owners is alive, how hurt each one is, and since when the nest waits for the next. Pure: the clock and
 * the wait are handed in, so it unit tests.
 */
public final class HomeState {
    /** Health of an owner nobody has hurt yet (it comes with its full health, whatever that is). */
    public static final float WHOLE = Float.MAX_VALUE;
    private static final float DEAD = -1;
    /** No time at all: long before any other. */
    static final long NONE = Long.MIN_VALUE;

    private final float[] health;
    /** When the last owner died, or a heart was set here; {@link #NONE} while an owner lives. */
    private long since = NONE;
    /** Its heart was broken or taken: nobody comes any more. */
    private boolean ended;

    public HomeState(int owners) {
        health = new float[Math.max(1, owners)];
        Arrays.fill(health, WHOLE);
    }

    public int owners() {
        return health.length;
    }

    public boolean alive(int i) {
        return i >= 0 && i < health.length && health[i] > 0;
    }

    public float health(int i) {
        return health[i];
    }

    /** Whether any owner lives. */
    public boolean lived() {
        for (float h : health) if (h > 0) return true;
        return false;
    }

    public boolean ended() {
        return ended;
    }

    public long since() {
        return since;
    }

    /** Whether owner {@code i}'s health changed. */
    public boolean wound(int i, float now) {
        if (!alive(i) || now <= 0 || health[i] == now) return false;
        health[i] = now;
        return true;
    }

    /** Owner {@code i} is dead, or someone's own from now on. */
    public boolean lose(int i, long now) {
        if (!alive(i)) return false;
        health[i] = DEAD;
        if (!lived()) since = now;
        return true;
    }

    public void end() {
        ended = true;
    }

    /** A heart was set here: the nest waits for its next owner from now, unless one still lives. */
    public void restart(long now) {
        ended = false;
        if (!lived()) since = now;
    }

    /** How near the next owner is, 0 to 1; 0 where none will come. */
    public double near(long now, long wait) {
        if (ended || since == NONE) return 0;
        return wait <= 0 ? 1 : Math.clamp((now - since) / (double) wait, 0, 1);
    }

    /** The next owner moves in once the wait is over. Whether one just did. */
    public boolean settle(long now, long wait) {
        if (ended || lived() || near(now, wait) < 1) return false;
        Arrays.fill(health, WHOLE);
        since = NONE;
        return true;
    }

    /** {since, ended, then each owner's health}, for saving. */
    public long[] pack() {
        long[] out = new long[2 + health.length];
        out[0] = since;
        out[1] = ended ? 1 : 0;
        for (int i = 0; i < health.length; i++) out[2 + i] = Float.floatToIntBits(health[i]);
        return out;
    }

    public static HomeState unpack(long[] in) {
        HomeState s = new HomeState(in.length - 2);
        if (in.length < 3) return s;
        s.since = in[0];
        s.ended = in[1] != 0;
        for (int i = 2; i < in.length; i++) s.health[i - 2] = Float.intBitsToFloat((int) in[i]);
        return s;
    }
}
