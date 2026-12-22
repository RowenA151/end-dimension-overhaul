package io.github.rowena151.endoverhaul.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ChargeSoundsTest {
    @Test
    void landsWithTheBlow() {
        assertEquals(1F, ChargeSounds.pitch(1.5F, 30), 1e-6);
        assertEquals(2F, ChargeSounds.pitch(1.2F, 12), 1e-6);
        assertEquals(0.5F, ChargeSounds.pitch(1F, 400), 1e-6);
        assertEquals(1F, ChargeSounds.pitch(0F, 20), 1e-6);
    }

    /** Every take is long enough to reach its landing. */
    @Test
    void takesLastUntilTheyLand() throws Exception {
        Path root = Path.of("").toAbsolutePath();
        while (!Files.exists(root.resolve("build.gradle"))) root = root.getParent();
        for (var e : ChargeSounds.LANDS.entrySet()) {
            String[] k = e.getKey().split("\\.");
            Path dir = root.resolve("src/main/resources/assets/endoverhaul/sounds/entity/" + k[1]);
            int takes = 0;
            for (Path ogg; Files.exists(ogg = dir.resolve(k[2] + (takes + 1) + ".ogg")); takes++)
                assertTrue(seconds(ogg) >= e.getValue() - 0.02, ogg + " lasts " + seconds(ogg) + " s, not " + e.getValue());
            assertTrue(takes > 0, "no takes of " + e.getKey());
        }
    }

    /** An Ogg Vorbis file's length: the last page's sample count over the rate in the header. */
    private static double seconds(Path ogg) throws Exception {
        ByteBuffer b = ByteBuffer.wrap(Files.readAllBytes(ogg)).order(ByteOrder.LITTLE_ENDIAN);
        int page = b.limit() - 4;
        while (b.getInt(page) != 0x5367674F) page--; // "OggS"
        return b.getLong(page + 6) / (double) b.getInt(28 + 12);
    }
}
