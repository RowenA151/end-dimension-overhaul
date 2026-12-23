package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.client.LampPick.Spot;
import io.github.rowena151.endoverhaul.client.LampPick.Way;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LampPickTest {
    @Test
    void lightOnGroundCountsAndLightIntoTheVoidDoesNot() {
        LampPick.Around flat = (x, y, z) -> y < 0 ? Way.GROUND : Way.OPEN, dark = (x, y, z) -> y < 0 ? Way.DARK : Way.OPEN, none = (x, y, z) -> Way.OPEN;
        double low = LampPick.seen(new Spot(0, 2, 0), 0.1, flat), high = LampPick.seen(new Spot(0, 8, 0), 0.1, flat);
        assertTrue(low > high && high > 0, low + " near the ground, " + high + " high over it");
        assertEquals(0, LampPick.seen(new Spot(0, 2, 0), 0, dark));
        double inDark = LampPick.seen(new Spot(0, 2, 0), 0.1, dark);
        assertEquals(low / 10, inDark, 1e-9, "a room of obsidian keeps its lamps");
        assertEquals(0, LampPick.seen(new Spot(0, 2, 0), 0.1, none));
        assertEquals(0, LampPick.seen(new Spot(0, 2, 0), 0.1, (x, y, z) -> Way.GROUND), "walled in");
        // open below only: the crying obsidian on top of it takes its light, whatever ground is over that
        assertEquals(0, LampPick.seen(new Spot(0, 0, 0), 0, (x, y, z) -> y < 0 ? Way.OPEN : y > 3 ? Way.GROUND : y > 1 ? Way.OPEN : Way.DARK));
    }

    @Test
    void aFewOfASheetStayLampsAndEveryPartKeepsSome() {
        Map<Spot, Double> sheet = new HashMap<>();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) sheet.put(new Spot(x, 5, z), 0.1 + 0.01 * ((x * 7 + z * 13) % 5));
        sheet.put(new Spot(3, 12, 3), 0.001);
        var kept = LampPick.best(sheet, 0.02, 4, 3.2);
        assertTrue(kept.size() > 16 && kept.size() < 110, kept.size() + " of 256");
        assertTrue(!kept.contains(new Spot(3, 12, 3)), "one that lights nothing stays a lamp");
        for (Spot p : sheet.keySet()) if (p.y() == 5) assertTrue(kept.stream().anyMatch(q -> p.far(q) <= 4), "nothing shines near " + p);
        assertEquals(1, LampPick.best(Map.of(new Spot(0, 0, 0), 0.5), 0.02, 4, 3.2).size());
    }

    @Test
    void neighboursShareALampBesideThem() {
        Map<Spot, Integer> open = new HashMap<>();
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) open.put(new Spot(x, 0, z), 2);
        var lamp = LampPick.share(open);
        assertEquals(open.keySet(), lamp.keySet());
        lamp.forEach((p, q) -> {
            assertTrue(p.far(q) <= 1, p + " uses " + q);
            assertEquals(q, lamp.get(q), "a lamp uses its own light");
        });
        int lamps = new HashSet<>(lamp.values()).size();
        assertTrue(lamps < 81 / 4, lamps + " lamps for 81 blocks");
    }

    @Test
    void blocksOpenToOtherSidesKeepTheirOwn() {
        Spot a = new Spot(0, 0, 0), corner = new Spot(1, 1, 0), wall = new Spot(0, 0, 1);
        var lamp = LampPick.share(Map.of(a, 1, corner, 2, wall, 0));
        assertEquals(a, lamp.get(a));
        assertEquals(corner, lamp.get(corner));
        assertTrue(!lamp.containsKey(wall), "one walled in is asked for nothing");
    }
}
