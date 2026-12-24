package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

/**
 * A feature is handed the chunk's corner at the world's floor. {@code minecraft:biome} asked there sees the deep layer's
 * biome, so without a height before it the feature skips whole chunks (rough ground ended in straight walls along the
 * chunk grid, Dec 24): such a feature uses {@code endoverhaul:surface_biome}.
 */
class BiomeFilterTest {
    @Test
    void noBiomeIsAskedForAtTheWorldsFloor() throws IOException {
        var wrong = new ArrayList<String>();
        try (var files = Files.list(root().resolve("src/main/resources/data/endoverhaul/worldgen/placed_feature"))) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".json"))::iterator) {
                boolean height = false;
                for (var e : JsonParser.parseString(Files.readString(f)).getAsJsonObject().getAsJsonArray("placement")) {
                    String type = e.getAsJsonObject().get("type").getAsString();
                    height |= type.equals("minecraft:height_range") || type.equals("minecraft:heightmap");
                    if (type.equals("minecraft:biome") && !height) wrong.add(f.getFileName().toString());
                }
            }
        }
        assertTrue(wrong.isEmpty(), "asks for the biome at the world's floor: " + wrong);
    }

    private static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isRegularFile(p.resolve("build.gradle"))) p = p.getParent();
        return java.util.Objects.requireNonNull(p);
    }
}
