package io.github.rowena151.endoverhaul.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Every item with an item model has a recipe-viewer info page, and every page has its text. */
class InfoPagesTest {
    /** Item models that are not items of their own (a model override of another item). */
    private static final List<String> NOT_ITEMS = List.of("broken_dragonwing_elytra");

    @Test
    void everyItemHasAnInfoPage() throws IOException {
        Path root = Path.of("").toAbsolutePath();
        while (!Files.isRegularFile(root.resolve("build.gradle"))) root = root.getParent();
        Path assets = root.resolve("src/main/resources/assets/endoverhaul");
        JsonObject lang = JsonParser.parseString(Files.readString(assets.resolve("lang/en_us.json"))).getAsJsonObject();
        List<String> bad = new ArrayList<>();
        try (Stream<Path> models = Files.list(assets.resolve("models/item"))) {
            for (Path m : models.toList()) {
                String id = m.getFileName().toString().replace(".json", "");
                if (!NOT_ITEMS.contains(id) && !EndInfo.ids().contains(id)) bad.add("no info page: " + id);
            }
        }
        for (String id : EndInfo.ids()) if (!lang.has("info.endoverhaul." + id)) bad.add("no info text: " + id);
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }
}
