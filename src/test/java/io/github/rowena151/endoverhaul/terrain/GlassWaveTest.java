package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GlassWaveTest {
    @Test
    void holdsTogetherAndCanBeWalkedUnder() {
        for (int n = 0; n < 400; n++) {
            GlassWave w = GlassWave.roll(n, n * 0.37, 5.5, 8);
            GlassWave.Part[][][] shape = w.shape();
            Set<List<Integer>> all = new HashSet<>(), reached = new HashSet<>();
            int hot = 0, sheltered = 0, high = 0;
            for (int x = 0; x < shape.length; x++)
                for (int z = 0; z < shape.length; z++) {
                    boolean roof = false;
                    for (int h = w.top(); h >= 1; h--) {
                        if (shape[x][h][z] == GlassWave.Part.NONE) continue;
                        all.add(List.of(x, h, z));
                        high = Math.max(high, h);
                        if (shape[x][h][z] == GlassWave.Part.HOT) hot++;
                        roof |= h > 3;
                    }
                    if (roof && shape[x][1][z] == GlassWave.Part.NONE && shape[x][2][z] == GlassWave.Part.NONE) sheltered++;
                }
            ArrayDeque<List<Integer>> next = new ArrayDeque<>();
            for (List<Integer> b : all) if (b.get(1) == 1 && reached.add(b)) next.add(b);
            while (!next.isEmpty()) {
                List<Integer> b = next.poll();
                for (int[] d : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    List<Integer> o = List.of(b.get(0) + d[0], b.get(1) + d[1], b.get(2) + d[2]);
                    if (all.contains(o) && reached.add(o)) next.add(o);
                }
            }
            assertEquals(all.size(), reached.size(), "wave " + n + " has loose blocks");
            assertTrue(high >= 5 && high <= w.top(), "wave " + n + " is " + high + " high");
            assertTrue(sheltered >= 8, "wave " + n + " covers only " + sheltered + " places");
            assertTrue(hot > 5 && hot * 3 < all.size(), "wave " + n + ": " + hot + " of " + all.size() + " glow");
        }
    }
}
