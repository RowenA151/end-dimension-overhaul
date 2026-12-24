package io.github.rowena151.endoverhaul.enhance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Every enhancement is drawn on every kind of gear, in every slot, and on every worn piece (scripts/enhancements.py). */
class EnhanceArtTest {
    private static final List<String> ENHANCEMENTS = List.of("anchored", "drift", "upfall", "chained", "pinned", "rebound", "hushed");
    private static final Set<String> ONE_SLOT = Set.of("helmet", "chestplate", "leggings", "boots", "elytra");
    /** Fewer pixels than this can't be told from dirt on the item. */
    private static final int LEAST = 5;

    @Test
    void everyKindOfGearShowsEveryEnhancementInEverySlot() throws IOException {
        JsonObject kinds = index().getAsJsonObject("kinds");
        assertTrue(kinds.keySet().containsAll(Set.of("sword", "pickaxe", "axe", "shovel", "hoe", "bow", "bow_drawn", "bow_full", "crossbow", "crossbow_loaded", "mace", "trident", "trident_held",
                "slingshot", "shield", "helmet", "chestplate", "leggings", "boots", "elytra")), "kinds of gear: " + kinds.keySet());
        BufferedImage sheet = image("gear");
        List<String> bare = new ArrayList<>();
        for (String kind : kinds.keySet()) for (int e = 0; e < ENHANCEMENTS.size(); e++) for (int zone = 0; zone < (ONE_SLOT.contains(kind) ? 1 : 3); zone++) {
            JsonArray at = kinds.getAsJsonArray(kind);
            int n = 0;
            for (int y = 0; y < at.get(1).getAsInt(); y++) for (int x = 0; x < 16; x++) if (sheet.getRGB((e * 3 + zone) * 16 + x, at.get(0).getAsInt() + y) >>> 24 != 0) n++;
            if (n < LEAST) bare.add(kind + " " + ENHANCEMENTS.get(e) + " slot " + (zone + 1) + ": " + n + " pixels");
        }
        assertEquals(List.of(), bare);
    }

    @Test
    void everyWornPieceIsPaintedAndItsPartsExist() throws IOException {
        JsonObject index = index();
        for (String e : ENHANCEMENTS) {
            for (String sheet : new String[] {"outer", "inner", "wings"}) {
                BufferedImage im = image(e + "_" + sheet);
                assertEquals(64, im.getWidth());
                assertEquals(32, im.getHeight());
            }
            JsonObject worn = index.getAsJsonObject("worn").getAsJsonObject(e), parts = index.getAsJsonObject("parts").getAsJsonObject(e);
            assertEquals(Set.of("head", "chest", "legs", "feet"), worn.keySet(), e);
            worn.entrySet().forEach(slot -> slot.getValue().getAsJsonArray().forEach(p -> assertTrue(parts.has(p.getAsJsonObject().get("part").getAsString()), e + " " + slot.getKey() + " " + p)));
        }
    }

    private static InputStream asset(String path) {
        return Objects.requireNonNull(EnhanceArtTest.class.getResourceAsStream("/assets/endoverhaul/" + path), path);
    }

    private static JsonObject index() throws IOException {
        try (var in = asset("enhancement/gear.json")) {
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static BufferedImage image(String name) throws IOException {
        try (var in = asset("textures/enhancement/" + name + ".png")) {
            return ImageIO.read(in);
        }
    }
}
