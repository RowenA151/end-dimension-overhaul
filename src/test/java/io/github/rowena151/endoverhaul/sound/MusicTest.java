package io.github.rowena151.endoverhaul.sound;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The End's music: the picking rules, and that the catalogue (music.json) leaves no biome, piece or phrase hanging. */
class MusicTest {
    private static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isRegularFile(p.resolve("build.gradle"))) p = p.getParent();
        return java.util.Objects.requireNonNull(p);
    }

    private static final Path RES = root().resolve("src/main/resources"), ASSETS = RES.resolve("assets/endoverhaul");

    private static MusicBook book() throws IOException {
        try (var in = Files.newBufferedReader(ASSETS.resolve("music.json"))) {
            return MusicBook.read(in);
        }
    }

    @Test
    void picksByWeightAndNotTheSameAgain() {
        Map<String, Integer> w = Map.of("a", 3, "b", 1, "c", 1);
        Random r = new Random(5);
        int a = 0;
        for (int i = 0; i < 5000; i++) if (MusicPicker.pick(w, List.of(), r::nextDouble).equals("a")) a++;
        assertEquals(0.6, a / 5000.0, 0.04);
        var recent = new ArrayDeque<String>();
        for (int i = 0; i < 200; i++) {
            String got = MusicPicker.pick(w, recent, r::nextDouble);
            assertFalse(recent.contains(got), "played again too soon");
            recent.addLast(got);
            if (recent.size() > 2) recent.removeFirst();
        }
        assertEquals("only", MusicPicker.pick(Map.of("only", 1), List.of("only"), r::nextDouble), "one piece may repeat when there is no other");
        for (int i = 0; i < 100; i++) assertEquals("b", MusicPicker.pick(Map.of("a", 3, "b", 1), List.of("a", "b", "a"), r::nextDouble), "a small mood takes turns");
        assertNull(MusicPicker.pick(Map.of(), List.of(), r::nextDouble));
        assertNull(MusicPicker.pick(Map.of("never", 0), List.of(), r::nextDouble));
    }

    @Test
    void blendsAndTunes() {
        assertEquals(Map.of("x", 7, "y", 2, "z", 2), MusicPicker.blend(Map.of("x", 3, "z", 1), 2, Map.of("x", 1, "y", 2)));
        assertEquals(1.0F, MusicPicker.pitch(0));
        assertEquals(0.5F, MusicPicker.pitch(-12), 1e-6);
        float v = 1;
        for (int i = 0; i < 40; i++) v = MusicPicker.ease(v, 0, 40);
        assertEquals(0, v, 1e-4);
        assertEquals(1, MusicPicker.ease(0.99F, 1, 10));
    }

    @Test
    void everyEndBiomeHasMusicAndEveryPieceIsThere() throws IOException {
        MusicBook b = book();
        JsonObject sounds = JsonParser.parseString(Files.readString(ASSETS.resolve("sounds.json"))).getAsJsonObject();
        try (var files = Files.list(RES.resolve("data/endoverhaul/worldgen/biome"))) {
            for (Path f : files.toList()) {
                String id = "endoverhaul:" + f.getFileName().toString().replace(".json", "");
                assertTrue(b.biomes().containsKey(id), "no mood for " + id);
                assertFalse(b.mood(b.biomes().get(id)).isEmpty(), "no pieces for " + id);
            }
        }
        for (String mood : List.of("domain", "sky", "fight", "keeper", "after", "withered")) assertFalse(b.mood(mood).isEmpty(), "no pieces for " + mood);
        Set<String> events = new HashSet<>();
        b.moods().values().forEach(m -> events.addAll(m.keySet()));
        assertTrue(events.containsAll(b.keys().keySet()), "a piece that never plays");
        b.entities().values().forEach(p -> events.add("phrase." + p));
        b.items().values().forEach(p -> events.add("phrase." + p));
        for (String e : events) {
            assertTrue(sounds.has("music.end." + e), "not in sounds.json: music.end." + e);
            String file = sounds.getAsJsonObject("music.end." + e).getAsJsonArray("sounds").get(0).getAsJsonObject().get("name").getAsString();
            assertTrue(Files.isRegularFile(ASSETS.resolve("sounds/" + file.substring("endoverhaul:".length()) + ".ogg")), "no file for " + e);
        }
        // Minecraft plays no slower than half and no faster than double speed; past a few semitones a phrase sounds wrong anyway.
        b.keys().forEach((t, k) -> assertTrue(Math.abs(k) <= 6, t + " is " + k + " semitones off"));
    }
}
