package io.github.rowena151.endoverhaul.alive.antic;

/** Scutters, Shardmoles and Chorus Moths, with their kin of the sky and the deep: what each does about a player ({@link Antics}). */
final class SmallAntics {
    private SmallAntics() {}

    static void fill(Antics.Table t) {
        // placeholders that prove the wiring, on clips it had: replace them
        t.of(io.github.rowena151.endoverhaul.registry.ModPrey.SCUTTER.get(), new Antic("perk", Antic.Cue.SEEN, 9, 12), new Antic("greet", Antic.Cue.BOW, 7, 24));
    }
}
