package io.github.rowena151.endoverhaul.registry;

/**
 * The world's own set pieces (vaults, cores, altars, hearts, frames): anything can be broken, not everything can be taken
 * (Rowen, 2026-12-22). They mine like vanilla's vault: over a minute of digging that no tool speeds up, and nothing drops.
 * Blasts, dragons and Withers still leave them, so breaking one is always a player's own doing. Only what is no block at
 * all stays out of reach: portal films, tears and rising water.
 */
public final class Sturdy {
    private Sturdy() {}

    /** Vanilla's vault and trial spawner. */
    public static final float HARDNESS = 50.0F;
    public static final float BLAST = 3_600_000.0F;
    /** How fast a Rift Gate half that its link still holds is mined, next to a free one. */
    public static final float HELD_GATE_SPEED = 0.2F;
}
