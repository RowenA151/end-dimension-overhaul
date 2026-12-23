package io.github.rowena151.endoverhaul.compat;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Alex's Mobs is optional: every piece of data for it does nothing unless it is loaded. */
class AlexsMobsDataTest {
    private static Path data() {
        Path root = Path.of("").toAbsolutePath();
        while (!Files.isRegularFile(root.resolve("build.gradle"))) root = root.getParent();
        return root.resolve("src/main/resources/data");
    }

    private static JsonObject read(Path f) throws IOException {
        return JsonParser.parseString(Files.readString(f)).getAsJsonObject();
    }

    @Test
    void everyModifierIsConditionalOnTheMod() throws IOException {
        for (String kind : List.of("biome_modifier", "structure_modifier")) {
            List<Path> files;
            try (Stream<Path> s = Files.list(data().resolve("endoverhaul/neoforge/" + kind + "/compat/alexsmobs"))) {
                files = s.toList();
            }
            assertFalse(files.isEmpty());
            for (Path f : files) {
                boolean gated = false;
                for (JsonElement c : read(f).getAsJsonArray("neoforge:conditions")) {
                    JsonObject o = c.getAsJsonObject();
                    gated |= "neoforge:mod_loaded".equals(o.get("type").getAsString()) && "alexsmobs".equals(o.get("modid").getAsString());
                }
                assertTrue(gated, f.getFileName() + " is not gated on alexsmobs");
            }
        }
    }

    @Test
    void itsEntriesInOurTagsAreOptional() throws IOException {
        for (String t : List.of("alexs_mobs/end_creatures", "overhead_terror", "watched_over")) {
            int theirs = 0;
            for (JsonElement v : read(data().resolve("endoverhaul/tags/entity_type/" + t + ".json")).getAsJsonArray("values")) {
                if (!v.toString().contains("alexsmobs:")) continue;
                theirs++;
                assertTrue(v.isJsonObject() && !v.getAsJsonObject().get("required").getAsBoolean(), "a required entry breaks " + t + " without the mod: " + v);
            }
            assertTrue(theirs > 0, t + " names none of its creatures");
        }
    }
}
