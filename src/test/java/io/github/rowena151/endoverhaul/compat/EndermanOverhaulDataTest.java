package io.github.rowena151.endoverhaul.compat;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.rowena151.endoverhaul.lattice.DomainLife;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Enderman Overhaul is optional: every piece of data for it does nothing unless it is loaded. */
class EndermanOverhaulDataTest {
    private static Path data() {
        Path root = Path.of("").toAbsolutePath();
        while (!Files.isRegularFile(root.resolve("build.gradle"))) root = root.getParent();
        return root.resolve("src/main/resources/data/endoverhaul");
    }

    @Test
    void everyBiomeModifierIsConditionalOnTheMod() throws IOException {
        Path dir = data().resolve("neoforge/biome_modifier/compat/endermanoverhaul");
        List<Path> files;
        try (Stream<Path> s = Files.list(dir)) {
            files = s.toList();
        }
        assertFalse(files.isEmpty());
        for (Path f : files) {
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            boolean gated = false;
            for (JsonElement c : o.getAsJsonArray("neoforge:conditions")) {
                JsonObject co = c.getAsJsonObject();
                gated |= "neoforge:mod_loaded".equals(co.get("type").getAsString()) && "endermanoverhaul".equals(co.get("modid").getAsString());
            }
            assertTrue(gated, f.getFileName() + " is not gated on endermanoverhaul");
            String body = o.toString();
            assertTrue(body.contains("endermanoverhaul:end_enderman") || body.contains("endermanoverhaul:end_islands_enderman"),
                    f.getFileName() + " names none of its End variants");
        }
    }

    @Test
    void itsEntityTagEntriesAreOptional() throws IOException {
        JsonObject tag = JsonParser.parseString(Files.readString(data().resolve("tags/entity_type/enderman_overhaul/end_variants.json"))).getAsJsonObject();
        for (JsonElement v : tag.getAsJsonArray("values")) {
            assertTrue(v.isJsonObject() && !v.getAsJsonObject().get("required").getAsBoolean(), "a required entry breaks the tag without the mod: " + v);
        }
    }

    @Test
    void spawnsLeanToLife() {
        assertEquals(0.25, DomainLife.spawnShare(0, 0.25), 1e-9);
        assertEquals(1, DomainLife.spawnShare(1, 0.25), 1e-9);
        assertTrue(DomainLife.spawnShare(0.5, 0.25) > DomainLife.spawnShare(0.2, 0.25));
        assertEquals(1, DomainLife.spawnShare(0.3, 1), 1e-9, "share 1: no leaning at all");
    }
}
