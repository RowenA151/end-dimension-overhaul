package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * The End's biome source asks its vertical rules in the dimension JSON's {@code "vertical"} order (docs/21), and the
 * underground's rules overlap: the cave biomes must win inside their chambers, the Inverted Shelf must win its band under
 * a hanging range (down to y -14) over the deep layer, and {@code deep_shelf} (up to y -8 under everything) goes last.
 */
class TheEndVerticalOrderTest {
    private static final Set<String> CAVES = Set.of("endoverhaul:weeping_grotto", "endoverhaul:lantern_hollow", "endoverhaul:crystal_hollow",
            "endoverhaul:heart_hollow", "endoverhaul:deep_breach");

    private static List<String> rules() throws Exception {
        Path p = Path.of("src/main/resources/data/minecraft/dimension/the_end.json");
        for (Path d = Path.of("").toAbsolutePath(); d != null && !Files.exists(p); d = d.getParent()) p = d.resolve("src/main/resources/data/minecraft/dimension/the_end.json");
        String json = Files.readString(p);
        int at = json.indexOf("\"vertical\"");
        List<String> out = new ArrayList<>();
        if (at < 0) return out;
        Matcher m = Pattern.compile("\"rule\"\\s*:\\s*\"([^\"]+)\"").matcher(json.substring(at, json.indexOf(']', at)));
        while (m.find()) out.add(m.group(1));
        return out;
    }

    @Test
    void cavesThenShelfThenDeepLayer() throws Exception {
        List<String> order = rules();
        int shelf = order.indexOf("endoverhaul:inverted_shelf"), deep = order.indexOf("endoverhaul:deep_shelf");
        if (deep >= 0) assertEquals(order.size() - 1, deep, "deep_shelf lies under everything: list it last " + order);
        for (int i = 0; i < order.size(); i++)
            if (CAVES.contains(order.get(i)) && shelf >= 0) assertTrue(i < shelf, order.get(i) + " must come before inverted_shelf " + order);
    }
}
