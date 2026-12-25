package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The action bar is one line that never wraps: what is wider than the screen is cut off at both ends. The narrowest
 * common screens are 1080p at GUI scale 4 (480 px) and the game's first window (427 px), so every line fits the second.
 */
class ActionBarWidthTest {
    private static final int WIDEST = 420;
    /** Room for what the game fills in: a number, a key or a direction. */
    private static final int ARGUMENT = 40;
    /** An Ingestor's line has an item's name in it. */
    private static final int NAME = 110;

    /** Lines that go to chat, which wraps. */
    private static final Set<String> CHAT = Set.of("message.endoverhaul.dungeon.cleared", "message.endoverhaul.dungeon.cleared_second",
            "message.endoverhaul.dungeon.cleared_wild", "message.endoverhaul.dungeon.cleared_cooldown", "message.endoverhaul.ingestor.refuses",
            "message.endoverhaul.onlooker.death", "message.endoverhaul.sky.opened", "message.endoverhaul.gathered_heart.kept", "message.endoverhaul.gathered_heart.kept_elsewhere");

    @Test
    void everyActionBarLineFitsTheScreen() throws Exception {
        List<String> wide = new ArrayList<>();
        int seen = 0;
        try (var in = new InputStreamReader(ActionBarWidthTest.class.getResourceAsStream("/assets/endoverhaul/lang/en_us.json"), StandardCharsets.UTF_8)) {
            JsonObject lang = JsonParser.parseReader(in).getAsJsonObject();
            for (String key : lang.keySet()) {
                if (!key.matches("(message|trip|sky|riding)\\.endoverhaul\\..*") || CHAT.contains(key)) continue;
                seen++;
                int w = width(lang.get(key).getAsString(), key.contains(".ingestor.") ? NAME : ARGUMENT);
                if (w > WIDEST) wide.add(w + " px: " + key);
            }
        }
        assertTrue(seen > 200, "only " + seen + " lines found");
        assertTrue(wide.isEmpty(), "cut off on a small screen (shorten them, or send them to chat and name them here): " + wide);
    }

    /** The width of {@code s} in the game's default font, each %s taken as {@code argument} wide. */
    private static int width(String s, int argument) {
        int w = 0;
        for (String part : s.replaceAll("%(\\d+\\$)?s", "\0").split("")) w += part.equals("\0") ? argument : part.isEmpty() ? 0 : glyph(part.charAt(0));
        return w;
    }

    private static int glyph(char c) {
        if ("!',.:;i|".indexOf(c) >= 0) return 2;
        if ("`l".indexOf(c) >= 0) return 3;
        if (" \"()*I[]t{}".indexOf(c) >= 0) return 4;
        if ("<>fk".indexOf(c) >= 0) return 5;
        return c == '@' || c == '~' ? 7 : 6;
    }
}
