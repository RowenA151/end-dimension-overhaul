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
    /** Frames of one item: the Draconic Compass's needle (like vanilla's compass_00..31), the Chain Crossbow drawn and loaded. */
    private static final java.util.regex.Pattern FRAMES = java.util.regex.Pattern.compile("draconic_compass_\\d\\d|chain_crossbow_(pulling_\\d|arrow|firework)|shell_shield_blocking");

    @Test
    void everyItemHasAnInfoPage() throws IOException {
        Path root = Path.of("").toAbsolutePath();
        while (!Files.isRegularFile(root.resolve("build.gradle"))) root = root.getParent();
        Path assets = root.resolve("src/main/resources/assets/endoverhaul");
        JsonObject lang = JsonParser.parseString(Files.readString(assets.resolve("lang/en_us.json"))).getAsJsonObject();
        List<String> bad = new ArrayList<>();
        try (Stream<Path> models = Files.list(assets.resolve("models/item"))) {
            for (Path m : models.filter(Files::isRegularFile).toList()) {
                String id = m.getFileName().toString().replace(".json", "");
                if (!NOT_ITEMS.contains(id) && !FRAMES.matcher(id).matches() && !EndInfo.ids().contains(id)) bad.add("no info page: " + id);
            }
        }
        for (String id : EndInfo.ids()) if (!lang.has("info.endoverhaul." + id)) bad.add("no info text: " + id);
        // Every End enchantment has a page on its book (T18).
        try (Stream<Path> en = Files.list(root.resolve("src/main/resources/data/endoverhaul/enchantment"))) {
            for (Path e : en.toList()) {
                String id = e.getFileName().toString().replace(".json", "");
                if (!EndInfo.ENCHANTMENTS.contains(id)) bad.add("no info page for enchantment: " + id);
            }
        }
        for (String id : EndInfo.ENCHANTMENTS) if (!lang.has("info.endoverhaul.enchantment." + id)) bad.add("no info text: enchantment " + id);
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }
}
