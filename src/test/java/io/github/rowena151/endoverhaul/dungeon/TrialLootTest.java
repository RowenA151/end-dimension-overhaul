package io.github.rowena151.endoverhaul.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** A won trial always pays one thing worth the fight: the first pool of each trial dungeon's table is its prize, and it never fails. */
class TrialLootTest {
    private static final Path DATA = root().resolve("src/main/resources/data/endoverhaul");
    /** The dungeons of the deep, the sky and the caves' Strayed Halls have tables of their own kind. */
    private static final List<String> OTHERS = List.of("drowned_reliquary", "elder_aerie", "starward_observatory", "strayed_");
    /** What one picks up by the armful outside: fine beside a prize, never the prize. */
    private static final List<String> PLAIN = List.of("worn_end_stone", "end_stone", "chorus_fruit", "tendril_pods", "void_tendril", "driftberries", "duskcap", "string", "chain", "obsidian",
            "crying_obsidian", "fen_ash", "breath_gel", "ender_pearl", "amethyst_shard", "end_rod", "purpur_block", "chorus_pith", "shulker_shell");

    private static Path root() {
        Path root = Path.of("").toAbsolutePath();
        while (!Files.exists(root.resolve("src/main/resources"))) root = root.getParent();
        return root;
    }

    @Test
    void everyTrialPaysAPrize() throws IOException {
        List<Path> themes;
        try (Stream<Path> all = Files.list(DATA.resolve("dungeon_themes"))) {
            themes = all.filter(p -> OTHERS.stream().noneMatch(o -> p.getFileName().toString().startsWith(o))).toList();
        }
        assertTrue(themes.size() > 20, "themes found: " + themes.size());
        for (Path theme : themes) {
            String loot = JsonParser.parseString(Files.readString(theme)).getAsJsonObject().get("loot").getAsString();
            surePrize(loot.substring(loot.indexOf(':') + 1));
        }
    }

    /** Every trial's vault has two prizes or more to show, and what it shows is what its first pool pays. */
    @Test
    void everyVaultHasPrizesToShow() throws IOException {
        try (Stream<Path> all = Files.list(DATA.resolve("loot_table/dungeon"))) {
            for (Path p : all.filter(p -> !p.endsWith("common.json")).toList())
                assertTrue(TrialPrizes.named(JsonParser.parseString(Files.readString(p))).size() > 1, p + " shows nothing much");
        }
        assertEquals(List.of("a:b", "a:c"), TrialPrizes.named(JsonParser.parseString("""
                {"pools":[{"entries":[{"type":"minecraft:item","name":"a:b"},{"type":"minecraft:empty"},
                {"type":"minecraft:alternatives","children":[{"type":"minecraft:item","name":"a:c"}]}]},{"entries":[{"type":"minecraft:item","name":"a:d"}]}]}""")));
    }

    /** The surface's one-time finds hold something to come for too, however the rest falls. */
    @Test
    void theLastVaultsOfTheDeadPayAPrize() throws IOException {
        for (String table : List.of("vault/decaying_city", "chests/eyrie_spire")) surePrize(table);
    }

    /** The first pool of {@code table} gives one thing every time, and nothing one picks up outside. */
    private static void surePrize(String table) throws IOException {
        JsonObject prize = first(table);
        assertFalse(prize.has("conditions"), table + ": its prize can fail");
        assertEquals(1, prize.get("rolls").getAsInt(), table + ": one prize a win");
        assertTrue(prize.getAsJsonArray("entries").size() > 1, table + ": always the same prize");
        for (var e : prize.getAsJsonArray("entries")) {
            assertFalse(e.getAsJsonObject().has("conditions"), table + ": its prize can fail");
            String item = e.getAsJsonObject().get("name").getAsString();
            assertFalse(PLAIN.contains(item.substring(item.indexOf(':') + 1)), table + " pays plain " + item);
        }
    }

    @Test
    void everyWinPaysExperience() throws IOException {
        JsonObject pool = first("dungeon/common");
        assertFalse(pool.has("conditions"));
        assertEquals("minecraft:experience_bottle", pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
        assertEquals(1, pool.getAsJsonArray("entries").size());
    }

    private static JsonObject first(String table) throws IOException {
        return JsonParser.parseString(Files.readString(DATA.resolve("loot_table/" + table + ".json"))).getAsJsonObject().getAsJsonArray("pools").get(0).getAsJsonObject();
    }
}
