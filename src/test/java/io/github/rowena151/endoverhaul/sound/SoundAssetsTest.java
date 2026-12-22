package io.github.rowena151.endoverhaul.sound;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Every registered sound has a sounds.json entry, every subtitle a lang line, every mod sound file exists. */
class SoundAssetsTest {
    private static final Path ROOT = root(), ASSETS = ROOT.resolve("src/main/resources/assets/endoverhaul");

    /** Tests run in a run folder under the project: walk up to it. */
    private static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isRegularFile(p.resolve("build.gradle"))) p = p.getParent();
        if (p == null) throw new IllegalStateException("no build.gradle above " + Path.of("").toAbsolutePath());
        return p;
    }

    private static JsonObject json(String file) throws IOException {
        return JsonParser.parseString(Files.readString(ASSETS.resolve(file))).getAsJsonObject();
    }

    @Test
    void everySoundIsDefinedAndSubtitled() throws IOException {
        JsonObject sounds = json("sounds.json"), lang = json("lang/en_us.json");
        List<String> bad = new ArrayList<>();
        String src = Files.readString(ROOT.resolve("src/main/java/io/github/rowena151/endoverhaul/registry/ModSounds.java"));
        List<String> names = new ArrayList<>();
        Matcher m = Pattern.compile("reg\\(\"([a-z0-9_.]+)\"\\)").matcher(src);
        while (m.find()) names.add(m.group(1));
        // A block sound set registers its five events: block.<name>.break|step|place|hit|fall.
        Matcher set = Pattern.compile("blockSet\\(\"([a-z0-9_]+)\"\\)").matcher(src);
        while (set.find()) for (String part : new String[] {"break", "step", "place", "hit", "fall"}) names.add("block." + set.group(1) + "." + part);
        int registered = names.size();
        for (String name : names) {
            if (!sounds.has(name)) {
                bad.add("not in sounds.json: " + name);
                continue;
            }
            // Every event has a subtitle, as vanilla's do, but music (zone tracks and discs, which show "Now playing"), beds (loops) and block falls.
            boolean exempt = name.startsWith("music.") || name.startsWith("music_disc.") || name.endsWith(".loop") || name.startsWith("block.") && name.endsWith(".fall");
            if (!exempt && !sounds.getAsJsonObject(name).has("subtitle")) bad.add("no subtitle: " + name);
        }
        assertTrue(registered > 50, "found only " + registered + " registered sounds");
        for (Map.Entry<String, JsonElement> e : sounds.entrySet()) {
            JsonObject def = e.getValue().getAsJsonObject();
            String sub = def.has("subtitle") ? def.get("subtitle").getAsString() : null;
            if (sub != null && !sub.startsWith("subtitles.block.generic.") && !lang.has(sub)) bad.add("no lang line: " + def.get("subtitle").getAsString());
            for (JsonElement s : def.getAsJsonArray("sounds")) {
                if (!s.isJsonObject()) continue;
                JsonObject o = s.getAsJsonObject();
                String name = o.get("name").getAsString();
                boolean event = o.has("type") && o.get("type").getAsString().equals("event");
                if (event || !name.startsWith("endoverhaul:")) continue;
                Path file = ASSETS.resolve("sounds").resolve(name.substring("endoverhaul:".length()) + ".ogg");
                if (!Files.isRegularFile(file)) bad.add("missing file: " + file);
            }
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    /** Rowen, 2026-12-22: every creature has sounds of its own. No creature event may point at a vanilla sound again. */
    @Test
    void noCreatureBorrowsAVanillaSound() throws IOException {
        List<String> bad = new ArrayList<>();
        int creatures = 0;
        for (Map.Entry<String, JsonElement> e : json("sounds.json").entrySet()) {
            if (e.getKey().startsWith("ambient.")) { // a far-off dragon or First must be ours too
                for (JsonElement s : e.getValue().getAsJsonObject().getAsJsonArray("sounds"))
                    if (s.isJsonObject() && s.getAsJsonObject().get("name").getAsString().matches("minecraft:entity[./](ender|phantom|warden).*")) bad.add(e.getKey() + " plays " + s);
            }
            if (!e.getKey().startsWith("entity.")) continue;
            creatures++;
            String own = "endoverhaul:" + e.getKey().replace('.', '/');
            for (JsonElement s : e.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                String name = s.isJsonObject() ? s.getAsJsonObject().get("name").getAsString() : s.getAsString();
                if (!name.startsWith(own)) {
                    bad.add(e.getKey() + " plays " + name);
                    continue;
                }
                Path file = ASSETS.resolve("sounds").resolve(name.substring("endoverhaul:".length()) + ".ogg");
                if (!Files.isRegularFile(file)) {
                    bad.add("missing file: " + file);
                    continue;
                }
                // A sound placed in the world must be mono, or the game plays it at full volume everywhere. The vorbis
                // identification header opens the file: "\1vorbis", a 4-byte version, then the channel count.
                byte[] head = java.util.Arrays.copyOf(Files.readAllBytes(file), 64);
                int at = new String(head, java.nio.charset.StandardCharsets.ISO_8859_1).indexOf("\u0001vorbis");
                if (at < 0 || head[at + 11] != 1) bad.add("not mono vorbis: " + file);
            }
        }
        assertTrue(creatures > 150, "found only " + creatures + " creature sounds");
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }
}
