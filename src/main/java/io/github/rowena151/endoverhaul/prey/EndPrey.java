package io.github.rowena151.endoverhaul.prey;

/**
 * The small creatures the First hunt (2026-12-17): the Scutter, the Chorus Moth and the Shardmole. A First only goes
 * after one that can be caught now: a moth at rest on a flower, a Shardmole above ground, any Scutter.
 */
public interface EndPrey {
    /** Whether a First could catch it now. */
    boolean huntable();
}
