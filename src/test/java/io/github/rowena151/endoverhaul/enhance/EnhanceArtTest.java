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
    /** How many pictures a kind has: a piece of armor one without a trim and one with, everything else one for each slot. */
    private static int pictures(String kind) {
        return switch (kind) {
            case "elytra" -> 1;
            case "helmet", "chestplate", "leggings", "boots" -> 2;
            default -> 3;
        };
    }

    /** Fewer pixels than this can't be told from dirt on the item. */
    private static final int LEAST = 5;

    @Test
    void everyKindOfGearShowsEveryEnhancementInEverySlot() throws IOException {
        JsonObject kinds = index().getAsJsonObject("kinds");
        assertTrue(kinds.keySet().containsAll(Set.of("sword", "pickaxe", "axe", "shovel", "hoe", "bow", "bow_drawn", "bow_full", "crossbow", "crossbow_loaded", "mace", "trident", "trident_held",
                "slingshot", "shield", "helmet", "chestplate", "leggings", "boots", "elytra")), "kinds of gear: " + kinds.keySet());
        BufferedImage sheet = image("gear");
        List<String> bare = new ArrayList<>();
        for (String kind : kinds.keySet()) for (int e = 0; e < ENHANCEMENTS.size(); e++) for (int zone = 0; zone < pictures(kind); zone++) {
            JsonArray at = kinds.getAsJsonArray(kind);
            int n = 0;
            for (int y = 0; y < at.get(1).getAsInt(); y++) for (int x = 0; x < 16; x++) if (sheet.getRGB((e * 3 + zone) * 16 + x, at.get(0).getAsInt() + y) >>> 24 != 0) n++;
            if (n < LEAST) bare.add(kind + " " + ENHANCEMENTS.get(e) + " picture " + (zone + 1) + ": " + n + " pixels");
        }
        assertEquals(List.of(), bare);
    }

    /** At level III the gear is still what is seen: a fine inlay, close on it, little beside it (Rowen, 2026-12-25: "significantly too thick"). */
    @Test
    void heldGearStaysMostlyBare() throws IOException {
        JsonObject kinds = index().getAsJsonObject("kinds");
        BufferedImage sheet = image("gear");
        List<String> thick = new ArrayList<>();
        for (String kind : kinds.keySet()) for (int e = 0; e < ENHANCEMENTS.size() && pictures(kind) == 3; e++) {
            int top = kinds.getAsJsonArray(kind).get(0).getAsInt(), height = kinds.getAsJsonArray(kind).get(1).getAsInt(), painted = 0, beside = 0, deepest = 0;
            for (int y = 0; y < height; y++) for (int x = 0; x < 96; x++) { // the fixed ones, then the loose ones
                int alpha = sheet.getRGB(e * 48 + x % 48 + (x < 48 ? 0 : 336), top + y) >>> 24;
                if (alpha == 0) continue;
                painted++;
                if ((255 - alpha & 32) != 0) beside++;
                deepest = Math.max(deepest, 255 - alpha & 15);
            }
            if (painted > (kind.equals("shield") ? 54 : 30) || beside > 6 || deepest > 2) thick.add(kind + " " + ENHANCEMENTS.get(e) + ": " + painted + " pixels, " + beside + " beside it, " + deepest + " eighths deep");
        }
        assertEquals(List.of(), thick);
    }

    @Test
    void everyWornPieceIsPaintedAndItsPartsExist() throws IOException {
        JsonObject index = index();
        for (String e : ENHANCEMENTS) {
            for (String sheet : new String[] {"outer", "inner", "outer_trim", "inner_trim", "wings"}) {
                BufferedImage im = image(e + "_" + sheet);
                assertEquals(64, im.getWidth());
                assertEquals(32, im.getHeight());
            }
            JsonObject worn = index.getAsJsonObject("worn").getAsJsonObject(e), parts = index.getAsJsonObject("parts").getAsJsonObject(e);
            assertEquals(Set.of("head", "chest", "legs", "feet"), worn.keySet(), e);
            worn.entrySet().forEach(slot -> slot.getValue().getAsJsonArray().forEach(p -> assertTrue(parts.has(p.getAsJsonObject().get("part").getAsString()), e + " " + slot.getKey() + " " + p)));
        }
    }

    /** The metal stays most of what is seen of a piece, and more of it with a trim (Rowen, 2026-12-24: "a bit overdone"). */
    @Test
    void wornArmorStaysMostlyBare() throws IOException {
        for (String e : ENHANCEMENTS) for (String sheet : new String[] {"outer", "inner"}) {
            int plain = painted(e + "_" + sheet), trimmed = painted(e + "_" + sheet + "_trim");
            assertTrue(trimmed > 0 && trimmed <= plain, e + " " + sheet + ": " + trimmed + " pixels with a trim, " + plain + " without");
            assertTrue(plain < (sheet.equals("outer") ? 648 : 280) * 0.4, e + " " + sheet + " covers " + plain + " pixels"); // as many as vanilla's iron has
        }
    }

    private static int painted(String sheet) throws IOException {
        BufferedImage im = image(sheet);
        int n = 0;
        for (int y = 0; y < 32; y++) for (int x = 0; x < 64; x++) if (im.getRGB(x, y) >>> 24 != 0) n++;
        return n;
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
