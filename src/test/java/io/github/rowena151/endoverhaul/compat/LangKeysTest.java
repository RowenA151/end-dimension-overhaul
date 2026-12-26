package io.github.rowena151.endoverhaul.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The lang file (T22a): no key twice (Gson keeps the last one silently), every whole key the code or data names
 * exists, and every Jade line has its name in Jade's settings. Registry names (blocks, items, entities, effects,
 * potions) are checked against the live registries by {@code CoverageGameTests}.
 */
class LangKeysTest {
    private static final Path ROOT = root();
    private static final Path LANG = ROOT.resolve("src/main/resources/assets/endoverhaul/lang/en_us.json");

    private static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isRegularFile(p.resolve("build.gradle"))) p = p.getParent();
        if (p == null) throw new IllegalStateException("no build.gradle above " + Path.of("").toAbsolutePath());
        return p;
    }

    /** Jade never wraps and stands at the top of the screen; a tooltip is one line (docs/THEME.md). */
    @Test
    void hoverLinesAndTooltipsAreShort() throws IOException {
        List<String> bad = new ArrayList<>();
        JsonObject lang = JsonParser.parseString(Files.readString(LANG)).getAsJsonObject();
        for (String k : lang.keySet()) {
            int most = k.startsWith("jade.endoverhaul.") ? 42 : k.startsWith("tooltip.endoverhaul.") ? 60 : Integer.MAX_VALUE;
            String text = lang.get(k).getAsString();
            if (text.length() > most) bad.add(k + " (" + text.length() + ", at most " + most + "): " + text);
        }
        assertTrue(bad.isEmpty(), "too long for one line: " + bad);
    }

    /** A message or a tooltip of one sentence ends without a period, as Minecraft's do on the action bar. */
    @Test
    void oneSentenceEndsWithoutAPeriod() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(LANG)).getAsJsonObject();
        List<String> bad = lang.keySet().stream().filter(k -> k.startsWith("message.endoverhaul.") || k.startsWith("tooltip.endoverhaul."))
                .filter(k -> lang.get(k).getAsString().matches("[^.]*\\.")).toList();
        assertTrue(bad.isEmpty(), "one sentence, so no period: " + bad);
    }

    /** One word for one thing, and Minecraft's own: Sneak, Use, and American spelling. */
    @Test
    void theWordsAreMinecrafts() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(LANG)).getAsJsonObject();
        var not = java.util.regex.Pattern.compile("\\b([Cc]rouch(ing|ed)?|[RrLl](igh|ef)t-click|[Cc]entred|[Ff]ibres?|\\w*[Tt]abilis\\w*|\\w*([Cc]olour|[Aa]rmour|[Nn]eighbour)\\w*|[Gg]rey(ed|s)?)\\b");
        List<String> bad = new ArrayList<>();
        for (String k : lang.keySet()) {
            var m = not.matcher(lang.get(k).getAsString());
            if (m.find()) bad.add(k + ": " + m.group());
        }
        assertTrue(bad.isEmpty(), "say Sneak, use, and color, armor, gray: " + bad);
    }

    /** Recipe viewers and effect mods show what an effect does from its ".description". */
    @Test
    void everyEffectSaysWhatItDoes() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(LANG)).getAsJsonObject();
        List<String> bad = lang.keySet().stream().filter(k -> k.matches("effect\\.endoverhaul\\.[a-z_]+") && !lang.has(k + ".description")).toList();
        assertTrue(bad.isEmpty(), "effects without a description: " + bad);
    }

    @Test
    void noKeyIsDefinedTwice() throws IOException {
        List<String> dup = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        try (JsonReader r = new JsonReader(new StringReader(Files.readString(LANG)))) {
            r.beginObject();
            while (r.hasNext()) {
                String k = r.nextName();
                r.skipValue();
                if (!seen.add(k)) dup.add(k);
            }
            r.endObject();
        }
        assertTrue(dup.isEmpty(), "lang keys defined twice: " + dup);
    }

    @Test
    void everyKeyTheCodeAndDataNameExists() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(LANG)).getAsJsonObject();
        List<String> bad = new ArrayList<>();
        // A whole literal key: "<kind>.endoverhaul.<rest>" not followed by + (a key built at run time is checked elsewhere).
        Pattern literal = Pattern.compile("\"([a-z]+\\.endoverhaul\\.[a-z0-9_.]*[a-z0-9_])\"(\\s*\\+)?");
        Pattern translate = Pattern.compile("\"translate\"\\s*:\\s*\"([^\"]+)\"");
        try (Stream<Path> files = Files.walk(ROOT.resolve("src/main"))) {
            for (Path f : files.filter(Files::isRegularFile).toList()) {
                String name = f.toString();
                if (name.contains("/gametest/") || name.endsWith("en_us.json")) continue;
                if (name.endsWith(".java")) {
                    Matcher m = literal.matcher(Files.readString(f));
                    while (m.find()) if (m.group(2) == null && !lang.has(m.group(1))) bad.add(f.getFileName() + ": " + m.group(1));
                } else if (name.endsWith(".json") && name.contains("/data/")) {
                    Matcher m = translate.matcher(Files.readString(f));
                    while (m.find()) if (!lang.has(m.group(1))) bad.add(f.getFileName() + ": " + m.group(1));
                }
            }
        }
        // Every Jade provider's id has its name in Jade's plugin settings.
        Pattern uid = Pattern.compile("EndOverhaul\\.id\\(\"([a-z_]+)\"\\)|^\\s+[A-Z_]+\\(\"([a-z_]+)\"\\)", Pattern.MULTILINE);
        for (String jade : new String[] {"JadeCompat.java", "JadeLines.java"}) {
            Matcher m = uid.matcher(Files.readString(ROOT.resolve("src/main/java/io/github/rowena151/endoverhaul/compat/" + jade)));
            while (m.find()) {
                String id = m.group(1) != null ? m.group(1) : m.group(2);
                if (!lang.has("config.jade.plugin_endoverhaul." + id)) bad.add("Jade setting has no name: " + id);
            }
        }
        assertTrue(bad.isEmpty(), "missing lang keys:\n" + String.join("\n", bad));
    }
}
