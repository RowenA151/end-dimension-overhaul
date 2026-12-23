package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.client.LampPick.Spot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LampPickTest {
    /** A floor with its top at the middle of the box, {@code lamps} of it (or over it) crying obsidian: x, height over the floor, z. */
    private static byte[] floor(byte ground, int[]... lamps) {
        byte[] box = new byte[LampPick.EDGE * LampPick.EDGE * LampPick.EDGE];
        for (int x = 0; x < LampPick.EDGE; x++) for (int y = 0; y <= FLOOR; y++) for (int z = 0; z < LampPick.EDGE; z++) box[LampPick.at(x, y, z)] = ground;
        for (int[] l : lamps) box[lamp(l)] = LampPick.LAMP;
        return box;
    }

    private static final int FLOOR = LampPick.EDGE / 2;

    private static int lamp(int... l) {
        return LampPick.at(LampPick.REACH + l[0], FLOOR + l[1], LampPick.REACH + l[2]);
    }

    @Test
    void lampsShineOnlyWhereTheyLightGround() {
        int[] standing = {8, 2, 8};
        assertEquals(Set.of(lamp(standing)), LampPick.light(floor(LampPick.GROUND, standing), 1, 0));
        assertEquals(Set.of(), LampPick.light(floor(LampPick.OPEN, standing), 1, 0), "over nothing");
        assertEquals(Set.of(), LampPick.light(floor(LampPick.DARK, standing), 1, 0), "over rock that shows no light");
        assertEquals(Set.of(lamp(standing)), LampPick.light(floor(LampPick.DARK, standing), 40, 0.03), "the only light over obsidian");
        assertEquals(Set.of(), LampPick.light(floor(LampPick.GROUND, new int[] {8, -3, 8}), 0, 0), "walled in");
    }

    @Test
    void aSectionFullOfItIsThinnedOut() {
        List<int[]> all = new ArrayList<>();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 1; y < 6; y += 2) all.add(new int[] {x, y, z});
        Set<Integer> lit = LampPick.light(floor(LampPick.GROUND, all.toArray(int[][]::new)), 0, 0);
        assertTrue(!lit.isEmpty() && lit.size() <= LampPick.MOST, lit.size() + " of " + all.size());
    }

    @Test
    void oneSetFlushInTheGroundLightsTheStepsRoundIt() {
        int[] flush = {8, 0, 8};
        byte[] box = floor(LampPick.GROUND, flush);
        for (int x = LampPick.REACH + 10; x < LampPick.EDGE; x++) for (int z = 0; z < LampPick.EDGE; z++) box[LampPick.at(x, FLOOR + 1, z)] = LampPick.GROUND;
        assertEquals(Set.of(lamp(flush)), LampPick.light(box, 0.5, 0));
    }

    @Test
    void ofAThickClumpAFewShineAndALoneOneStaysLit() {
        List<int[]> clump = new ArrayList<>();
        for (int x = 0; x < 6; x++) for (int y = 1; y < 5; y++) for (int z = 0; z < 6; z++) clump.add(new int[] {x, y, z});
        int[] alone = {15, 1, 15};
        clump.add(alone);
        Set<Integer> lit = LampPick.light(floor(LampPick.GROUND, clump.toArray(int[][]::new)), 40, 0);
        assertTrue(lit.contains(lamp(alone)), "the one far from the others went out");
        assertTrue(lit.size() > 4 && lit.size() < 60, lit.size() + " of " + clump.size());
    }

    @Test
    void neighboursShareALampBesideThem() {
        Map<Spot, Integer> open = new HashMap<>();
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) open.put(new Spot(x, 0, z), 2);
        var lamp = LampPick.share(open, p -> false);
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
        var lamp = LampPick.share(Map.of(a, 1, corner, 2, wall, 0), p -> false);
        assertEquals(a, lamp.get(a));
        assertEquals(corner, lamp.get(corner));
        assertTrue(!lamp.containsKey(wall), "one walled in is asked for nothing");
    }

    @Test
    void berriesOnAVineShareTheirLampInTheAirBetweenThem() {
        Spot low = new Spot(5, 1, 5), high = new Spot(5, 3, 5), between = new Spot(5, 2, 5);
        var lamp = LampPick.share(Map.of(low, 63, high, 63), between::equals);
        assertEquals(Map.of(low, between, high, between), lamp);
        assertEquals(Map.of(low, low, high, high), LampPick.share(Map.of(low, 1, high, 2), between::equals), "closed to each other");
    }
}
