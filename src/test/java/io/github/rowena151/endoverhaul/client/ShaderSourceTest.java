package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Veil (inside Sable, so in many packs) parses and rewrites every core shader: ours keep clear of the two things it gets wrong. */
class ShaderSourceTest {
    private static final Pattern BARE_RETURN = Pattern.compile("\\breturn\\s*;");

    @Test
    void veilCanReadOurShaders() throws IOException {
        Path root = Path.of("").toAbsolutePath();
        while (!Files.exists(root.resolve("build.gradle"))) root = root.getParent();
        List<Path> shaders;
        try (Stream<Path> files = Files.walk(root.resolve("src/main/resources/assets/endoverhaul/shaders"))) {
            shaders = files.filter(f -> f.toString().matches(".*\\.(vsh|fsh|glsl)")).toList();
        }
        assertFalse(shaders.isEmpty());
        List<String> faults = new ArrayList<>();
        for (Path shader : shaders) {
            String source = Files.readString(shader).replaceAll("//[^\n]*", "").replaceAll("(?s)/\\*.*?\\*/", "");
            if (BARE_RETURN.matcher(source).find()) faults.add(shader.getFileName() + ": a bare return (Veil leaves the shader out)");
            for (String choice : bracketedChoices(source)) faults.add(shader.getFileName() + ": brackets Veil drops, put it in a variable: " + choice);
        }
        assertEquals(List.of(), faults);
    }

    @Test
    void findsTheChoicesVeilBreaks() {
        assertEquals(List.of("(far ? 1.0 : (a + b))"), bracketedChoices("x = exp(-depth * (far ? 1.0 : (a + b)));"));
        assertEquals(List.of("(k > 0.0 ? a : b)"), bracketedChoices("x = (k > 0.0 ? a : b) * 2.0;"));
        assertEquals(List.of(), bracketedChoices("x = vec2(k > 1.5 ? a : b, (c + d)); y = k > 0.0 ? a : b;"));
    }

    /** Every pair of brackets that only groups a {@code a ? b : c} (a call's brackets stay where they are). */
    private static List<String> bracketedChoices(String source) {
        List<String> found = new ArrayList<>();
        for (int open = source.indexOf('('); open >= 0; open = source.indexOf('(', open + 1)) {
            String before = source.substring(0, open).stripTrailing();
            if (!before.isEmpty() && Character.isJavaIdentifierPart(before.charAt(before.length() - 1)) && !before.endsWith("return")) continue;
            int depth = 0;
            boolean choice = false;
            for (int i = open; i < source.length(); i++) {
                char c = source.charAt(i);
                if (c == '(') depth++;
                if (c == '?' && depth == 1) choice = true;
                if (c == ')' && --depth == 0) {
                    if (choice) found.add(source.substring(open, i + 1));
                    break;
                }
            }
        }
        return found;
    }
}
