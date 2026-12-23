package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Models a block picks from by chance must all name the same render type. Sodium rolls once for the layer and again for the
 * model, so with two layers a cut-out model can land in the solid one, where its clear pixels are drawn: glowing Duskcaps
 * had whole faces of cream and pink under BSL (2026-12-23).
 */
class ModelLayersTest {
    @Test
    void modelsPickedByChanceShareALayer() throws IOException {
        Path root = Path.of("").toAbsolutePath();
        while (root != null && !Files.exists(root.resolve("build.gradle"))) root = root.getParent();
        Path assets = root.resolve("src/main/resources/assets/endoverhaul");
        int seen = 0;
        Map<String, TreeSet<String>> mixed = new TreeMap<>();
        List<Path> states;
        try (var files = Files.list(assets.resolve("blockstates"))) {
            states = files.filter(f -> f.toString().endsWith(".json")).toList();
        }
        for (Path file : states) {
            JsonObject json = read(file);
            List<JsonElement> picks = new ArrayList<>();
            if (json.has("variants")) json.getAsJsonObject("variants").entrySet().forEach(e -> picks.add(e.getValue()));
            if (json.has("multipart")) json.getAsJsonArray("multipart").forEach(p -> picks.add(p.getAsJsonObject().get("apply")));
            for (JsonElement pick : picks) {
                if (!(pick instanceof JsonArray some)) continue;
                seen++;
                TreeSet<String> layers = new TreeSet<>();
                for (JsonElement one : some) layers.add(layer(assets, one.getAsJsonObject().get("model").getAsString()));
                if (layers.size() > 1) mixed.put(file.getFileName().toString(), layers);
            }
        }
        assertTrue(seen > 20, "only " + seen + " picks read");
        assertEquals(Map.of(), mixed, "give every model of these the same render_type");
    }

    /** The render type a model names, itself or through its parents; "" for none, which leaves it to the block. */
    private static String layer(Path assets, String model) throws IOException {
        while (model.startsWith("endoverhaul:")) {
            JsonObject json = read(assets.resolve("models/" + model.substring("endoverhaul:".length()) + ".json"));
            if (json.has("render_type")) return json.get("render_type").getAsString().replace("minecraft:", "");
            if (!json.has("parent")) break;
            model = json.get("parent").getAsString();
        }
        return "";
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
