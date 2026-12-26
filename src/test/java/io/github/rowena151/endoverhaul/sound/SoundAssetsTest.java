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
            String own = "endoverhaul:entity/" + e.getKey().split("\\.")[1] + "/"; // its own folder: two events may share takes and differ in subtitle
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

    /** The small sounds between calls: every kind a creature's row names is there with several takes and its reach, and no other. */
    @Test
    void everySmallSoundIsThere() throws IOException {
        JsonObject sounds = json("sounds.json");
        List<String> bad = new ArrayList<>();
        java.util.Set<String> creatures = new java.util.TreeSet<>();
        for (String k : sounds.keySet()) if (k.startsWith("entity.")) creatures.add(k.split("\\.")[1]);
        for (String c : creatures) {
            SmallTable.Row row = SmallTable.of(c);
            if (row == null) {
                bad.add(c + " has no small sounds: it is dead between its calls");
                continue;
            }
            for (SmallTable.Kind k : SmallTable.Kind.values()) {
                JsonObject def = sounds.getAsJsonObject("entity." + c + "." + k.id);
                if ((def != null) != row.has(k)) bad.add(c + "." + k.id + (def == null ? " has no sound" : " is never played"));
                if (def == null) continue;
                if (def.getAsJsonArray("sounds").size() < 5) bad.add(c + "." + k.id + " has too few takes: it would show that they repeat");
                for (JsonElement s : def.getAsJsonArray("sounds"))
                    if (s.getAsJsonObject().get("attenuation_distance").getAsInt() != row.reach()) bad.add(c + "." + k.id + " does not carry " + row.reach() + " blocks");
            }
        }
        for (String c : SmallTable.all().keySet()) if (!creatures.contains(c)) bad.add("no such creature: " + c);
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    /** The long sounds under them: every creature the table names has one, no other does, and it carries as far as its row says. */
    @Test
    void everyLongSoundIsThere() throws IOException {
        JsonObject sounds = json("sounds.json");
        List<String> bad = new ArrayList<>();
        for (Map.Entry<String, LongTable.Bed> e : LongTable.all().entrySet()) {
            if (SmallTable.of(e.getKey()) == null) bad.add("no such creature: " + e.getKey());
            JsonObject def = sounds.getAsJsonObject("entity." + e.getKey() + ".bed");
            if (def == null) {
                bad.add(e.getKey() + " has no long sound");
                continue;
            }
            if (def.has("subtitle")) bad.add(e.getKey() + ".bed has a subtitle: it would never leave the list");
            for (JsonElement s : def.getAsJsonArray("sounds")) {
                JsonObject o = s.getAsJsonObject();
                if (o.get("attenuation_distance").getAsInt() != e.getValue().reach()) bad.add(e.getKey() + ".bed does not carry " + e.getValue().reach() + " blocks");
                if (o.has("stream")) bad.add(e.getKey() + ".bed is streamed: the few channels for that are the music's and the biomes'");
            }
        }
        for (String k : sounds.keySet()) if (k.matches("entity\\..+\\.bed") && LongTable.of(k.split("\\.")[1]) == null) bad.add(k + " is never played");
        assertTrue(LongTable.all().size() > 20 && bad.isEmpty(), String.join("\n", bad));
    }

    /** A wing that is still is quiet, one at full speed is not, and one that sleeps is quieter yet. */
    @Test
    void longSoundsFollowTheMoving() {
        LongTable.Bed wing = LongTable.of("skyray");
        assertTrue(wing.loud(0, false) < 0.5F && wing.loud(3, false) > wing.loud(0, false) && wing.loud(100, false) == 1 && wing.loud(0, true) < wing.loud(0, false));
        for (LongTable.Bed b : LongTable.all().values()) assertTrue(b.loud(0, false) <= 1 && b.loud(99, false) <= 1 && b.pitch(99) < 1.1F && b.reach() > 0);
    }

    /** Rowen, 2026-12-22: biomes and weather sound like themselves. Nothing ambient may point at a vanilla sound again. */
    @Test
    void ambienceAndWeatherAreOurOwn() throws IOException {
        List<String> bad = new ArrayList<>();
        int n = 0;
        for (Map.Entry<String, JsonElement> e : json("sounds.json").entrySet()) {
            if (!e.getKey().startsWith("ambient.") && !e.getKey().startsWith("weather.")) continue;
            n++;
            for (JsonElement s : e.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                JsonObject o = s.isJsonObject() ? s.getAsJsonObject() : null;
                String name = o == null ? s.getAsString() : o.get("name").getAsString();
                if (!name.startsWith("endoverhaul:")) bad.add(e.getKey() + " plays " + name);
                // A bed is half a minute long: streamed, or the game holds all of it in memory.
                if (e.getKey().endsWith(".loop") && (o == null || !o.has("stream") || !o.get("stream").getAsBoolean())) bad.add(e.getKey() + " is not streamed");
            }
        }
        assertTrue(n > 40, "found only " + n + " ambient and weather sounds");
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    /** Rowen, 2026-12-22: so do blocks. What a block sounds like when it is broken, stepped on, placed, hit or landed on is the mod's own. */
    @Test
    void blockSoundsAreOurOwn() throws IOException {
        List<String> bad = new ArrayList<>();
        int n = 0;
        for (Map.Entry<String, JsonElement> e : json("sounds.json").entrySet()) {
            if (!e.getKey().matches("block\\.[a-z_]+\\.(break|step|place|hit|fall)")) continue;
            n++;
            for (JsonElement s : e.getValue().getAsJsonObject().getAsJsonArray("sounds"))
                if (!s.isJsonPrimitive() || !s.getAsString().startsWith("endoverhaul:block/")) bad.add(e.getKey() + " plays " + s);
        }
        assertTrue(n > 200, "found only " + n + " block sounds");
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    /** And so does everything else: no event of the mod plays a vanilla sound, re-pitched or not. */
    @Test
    void nothingBorrowsAVanillaSound() throws IOException {
        List<String> bad = new ArrayList<>();
        for (Map.Entry<String, JsonElement> e : json("sounds.json").entrySet())
            for (JsonElement s : e.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                String name = s.isJsonPrimitive() ? s.getAsString() : s.getAsJsonObject().get("name").getAsString();
                if (!name.startsWith("endoverhaul:")) bad.add(e.getKey() + " plays " + name);
            }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    /** Code that plays a chain or crystal by hand uses the End's own (the dragon's chain rattled like vanilla's, 2026-12-22). */
    @Test
    void codePlaysOurChainsAndCrystals() throws IOException {
        java.util.regex.Pattern vanilla = java.util.regex.Pattern.compile("SoundEvents\\.(CHAIN|AMETHYST)_\\w+");
        List<String> bad = new ArrayList<>();
        try (var files = Files.walk(ROOT.resolve("src/main/java"))) {
            for (Path f : files.filter(q -> q.toString().endsWith(".java")).sorted().toList()) {
                var hit = vanilla.matcher(Files.readString(f));
                while (hit.find()) bad.add(f.getFileName() + " plays " + hit.group());
            }
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    /** Each biome is told apart by ear: a bed and far-off sounds that no other biome has. */
    @Test
    void everyBiomeHasItsOwnBed() throws IOException {
        // The Breath Fen's bed follows the life there, so the client plays it (FenAmbience).
        java.util.Set<String> elsewhere = java.util.Set.of("breath_fen");
        JsonObject sounds = json("sounds.json");
        Map<String, String> owner = new java.util.HashMap<>();
        List<String> bad = new ArrayList<>();
        try (var files = Files.list(ROOT.resolve("src/main/resources/data/endoverhaul/worldgen/biome"))) {
            for (Path f : files.sorted().toList()) {
                String biome = f.getFileName().toString().replace(".json", "");
                if (elsewhere.contains(biome)) continue;
                JsonObject fx = JsonParser.parseString(Files.readString(f)).getAsJsonObject().getAsJsonObject("effects");
                if (!fx.has("ambient_sound") || !fx.has("additions_sound") || !fx.has("mood_sound")) {
                    bad.add(biome + " has no bed, far-off sounds or mood");
                    continue;
                }
                for (String id : new String[] {fx.get("ambient_sound").getAsString(), fx.getAsJsonObject("additions_sound").get("sound").getAsString()}) {
                    if (!id.startsWith("endoverhaul:") || !sounds.has(id.substring("endoverhaul:".length()))) bad.add(biome + " plays " + id + ", which is not ours");
                    String other = owner.put(id, biome);
                    if (other != null) bad.add(biome + " and " + other + " share " + id);
                }
            }
        }
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }
}
