package io.github.rowena151.endoverhaul.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import org.junit.jupiter.api.Test;

/** The guide is the only book with text (plan 2026-12-28): nothing we generate, roll or build may hold a written one. */
class NoBooksWithTextTest {
    private static Path resources() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.exists(p.resolve("build.gradle"))) p = p.getParent();
        if (p == null) throw new IllegalStateException("no build.gradle above " + Path.of("").toAbsolutePath());
        return p.resolve("src/main/resources");
    }

    @Test
    void noLootTableOrStructureHoldsAWrittenBook() throws IOException {
        List<String> found = new ArrayList<>();
        int read = 0;
        try (var files = Files.walk(resources().resolve("data"))) {
            for (Path f : files.filter(Files::isRegularFile).toList()) {
                String name = f.toString();
                byte[] bytes = Files.readAllBytes(f);
                if (name.endsWith(".nbt")) {
                    try (var in = new GZIPInputStream(new ByteArrayInputStream(bytes))) {
                        bytes = in.readAllBytes();
                    }
                } else if (!name.contains("loot")) continue;
                read++;
                if (new String(bytes, StandardCharsets.ISO_8859_1).contains("written_book")) found.add(name);
            }
        }
        assertTrue(read > 50, "read only " + read + " files: has the data moved?");
        assertEquals(List.of(), found);
    }

    @Test
    void theLanguageFileHoldsNoBooksText() throws IOException {
        String lang = Files.readString(resources().resolve("assets/endoverhaul/lang/en_us.json"));
        assertTrue(!lang.contains("\"book.endoverhaul."), "a book's text is left in the language file");
    }
}
