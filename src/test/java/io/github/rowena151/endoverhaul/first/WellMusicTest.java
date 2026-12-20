package io.github.rowena151.endoverhaul.first;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class WellMusicTest {
    @Test
    void notesInTuneWithFSharpPleaseAndDissonanceCools() {
        assertEquals(1, WellMusic.consonance(0)); // F#
        assertEquals(1, WellMusic.consonance(12)); // F# an octave up
        assertEquals(1, WellMusic.consonance(7)); // C#, the fifth
        assertEquals(0.5, WellMusic.consonance(5)); // B, the fourth
        assertEquals(-1, WellMusic.consonance(1)); // G, a semitone
        assertEquals(-1, WellMusic.consonance(6)); // C, the tritone
        assertEquals(-1, WellMusic.consonance(23));
        assertEquals(0, WellMusic.consonance(2));
    }

    @Test
    void notesBuildUpWithinTheirLimitAndAreForgottenWhenStale() {
        double g = 0;
        for (int i = 0; i < 20; i++) g = WellMusic.addNote(g, true, 0, 0.04, 0.3);
        assertEquals(0.3, g, 1e-9, "the sway stops at its limit");
        g = WellMusic.addNote(g, true, 6, 0.04, 0.3);
        assertEquals(0.26, g, 1e-9, "a tritone takes some back");
        assertEquals(0.04, WellMusic.addNote(0.3, false, 7, 0.04, 0.3), 1e-9, "a stale sway starts over");
        for (int i = 0; i < 20; i++) g = WellMusic.addNote(g, true, 1, 0.04, 0.3);
        assertEquals(-0.3, g, 1e-9);
    }

    @Test
    void hornsParseAndClamp() {
        var t = WellMusic.parseHorns(List.of("minecraft:dream_goat_horn=0.4", "minecraft:call_goat_horn=-3", "bad", "x=notanumber"), 0.5);
        assertEquals(0.4, WellMusic.horn("minecraft:dream_goat_horn", t));
        assertEquals(-0.5, WellMusic.horn("minecraft:call_goat_horn", t));
        assertEquals(0, WellMusic.horn("minecraft:seek_goat_horn", t));
        assertEquals(2, t.size());
    }
}
