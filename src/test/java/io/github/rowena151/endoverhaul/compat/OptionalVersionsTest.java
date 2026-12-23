package io.github.rowena151.endoverhaul.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** An optional mod of any age must let the game start: NeoForge stops it for a version outside the range we give. */
class OptionalVersionsTest {
    private static final Pattern ENTRY = Pattern.compile("modId=\"([^\"]+)\"[^\\[]*?type=\"optional\"[^\\[]*?versionRange=\"([^\"]*)\"");

    @Test
    void optionalModsMayBeAnyVersion() throws IOException {
        Path root = Path.of("").toAbsolutePath();
        while (root != null && !Files.exists(root.resolve("build.gradle"))) root = root.getParent();
        Matcher m = ENTRY.matcher(Files.readString(root.resolve("src/main/templates/META-INF/neoforge.mods.toml")));
        int seen = 0;
        for (; m.find(); seen++) assertEquals("[0,)", m.group(2), m.group(1) + " asks for a version: switch its support off through OptionalMod instead");
        assertTrue(seen > 20, "only " + seen + " optional mods read");
    }
}
