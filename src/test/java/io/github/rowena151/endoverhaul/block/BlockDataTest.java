package io.github.rowena151.endoverhaul.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Block data that is easy to leave half done when a block or a tool is added. */
class BlockDataTest {
    private static final Path DATA = root().resolve("src/main/resources/data");

    /** The project: the tests run in a folder below it. */
    private static Path root() {
        Path root = Path.of("").toAbsolutePath();
        while (root != null && !Files.exists(root.resolve("settings.gradle"))) root = root.getParent();
        return java.util.Objects.requireNonNull(root);
    }

    /** Another mod's shears are shears too: loot asks for the tag, not for vanilla's item. */
    @Test
    void lootTakesAnyShears() throws IOException {
        try (var files = Files.walk(DATA.resolve("endoverhaul/loot_table/blocks"))) {
            List<String> vanillaOnly = files.filter(p -> p.toString().endsWith(".json")).filter(p -> read(p).contains("\"minecraft:shears\""))
                    .map(p -> p.getFileName().toString()).toList();
            assertEquals(List.of(), vanillaOnly);
        }
    }

    /** A dragon that can't break Void Slate can't break its stairs, slabs and walls either. */
    @Test
    void dragonsLeaveAllVoidSlate() {
        String immune = read(DATA.resolve("minecraft/tags/block/dragon_immune.json"));
        for (String stone : List.of("cobbled_void_slate", "polished_void_slate", "void_slate_brick", "void_slate_tile"))
            for (String cut : List.of("stairs", "slab", "wall"))
                assertTrue(immune.contains("\"endoverhaul:" + stone + "_" + cut + "\""), stone + "_" + cut);
    }

    private static String read(Path p) {
        try {
            return Files.readString(p);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
