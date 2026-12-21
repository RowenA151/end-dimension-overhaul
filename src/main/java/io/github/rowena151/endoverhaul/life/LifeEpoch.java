package io.github.rowena151.endoverhaul.life;

import java.util.concurrent.atomic.AtomicLong;

/**
 * The life-spot epoch: bumped whenever a life source that is not a dragon changes (a Dragon Heart set down or taken, a
 * brood egg taken from a Wyrm Clutch, a Heart Hollow's Heart taken or set back, a vein woken under a cradle). It is part
 * of every chunk's life key ({@link LifeEnv#key}), so a bump has every loaded chunk check its life again. The dragons'
 * own changes need no bump: each domain's state, kill time, seeding and fading strength are in the key already (a
 * per-domain epoch read straight off the registry). Not saved: a chunk's key just mismatches once after a restart.
 */
public final class LifeEpoch {
    private LifeEpoch() {}

    private static final AtomicLong EPOCH = new AtomicLong();

    public static void bump() {
        EPOCH.incrementAndGet();
    }

    public static long get() {
        return EPOCH.get();
    }
}
