package io.github.rowena151.endoverhaul.first;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class WellMusicTest {
    @Test
    void onlyASemitoneOrTheTritoneAgainstFSharpIsSour() {
        for (int octave = 0; octave <= 12; octave += 12)
            for (int above = 0; above < 12; above++) // from F#
                assertEquals(above == 1 || above == 6 || above == 11, WellMusic.sour(octave + above), "note " + (octave + above));
    }
}
