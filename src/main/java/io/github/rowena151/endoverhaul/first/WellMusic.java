package io.github.rowena151.endoverhaul.first;

/**
 * How the notes of note blocks near a Void Well sit with the First (docs/07), pure: against their own F# (a note block's lowest
 * note), a semitone or the tritone is sour and makes them flicker. Music changes nothing but how they carry themselves.
 */
public final class WellMusic {
    private WellMusic() {}

    /** Whether a note block note (0..24, vanilla's {@code note} state) grates on the First. */
    public static boolean sour(int note) {
        int above = Math.floorMod(note, 12);
        return above == 1 || above == 6 || above == 11;
    }
}
