package io.github.rowena151.endoverhaul.terrain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumMap;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** The Obsidian Wastes' melted ground: pure maths. */
class MeltedGlassTest {
    private static final MeltedGlass.Settings S = new MeltedGlass.Settings(0.9, 0.3, 0.5, 0.5);

    @Test
    void glassKeepsItsShareAndItsPartsLieInOrder() {
        Random r = new Random(3);
        var n = new EnumMap<MeltedGlass.Part, Integer>(MeltedGlass.Part.class);
        double weeps = 0;
        int all = 200_000, glass = 0;
        for (int k = 0; k < all; k++) {
            double rank = r.nextDouble(), in = MeltedGlass.in(rank, 0.1);
            var part = MeltedGlass.part(S, rank, 0.1, r.nextDouble(), r.nextDouble());
            n.merge(part, 1, Integer::sum);
            boolean isGlass = part != MeltedGlass.Part.NONE && part != MeltedGlass.Part.SCORCHED;
            assertEquals(in > 0, isGlass);
            if (part == MeltedGlass.Part.RIM) assertTrue(in < S.rim());
            if (part == MeltedGlass.Part.HEART) assertTrue(in > S.heart());
            if (isGlass) {
                glass++;
                weeps += MeltedGlass.crying(0.3, in);
            }
        }
        assertEquals(0.1, glass / (double) all, 0.005);
        assertEquals(0.3, weeps / glass, 0.01, "the sheets weep more or less in all than asked");
        assertEquals(0.06, n.get(MeltedGlass.Part.SCORCHED) / (double) all, 0.01, "two thirds of the burnt band");
        assertEquals(0, MeltedGlass.crying(0.3, 0.3), "the edge weeps");
        assertEquals(1, MeltedGlass.crying(0.3, 0.9), "the heart is not whole");
    }

    @Test
    void nothingWhereThereIsNoGlass() {
        assertEquals(MeltedGlass.Part.NONE, MeltedGlass.part(S, 1, 0, 0, 0));
        assertEquals(MeltedGlass.Part.NONE, MeltedGlass.part(S, 0.5, 0.1, 0, 0));
        assertEquals(MeltedGlass.Part.NONE, MeltedGlass.part(new MeltedGlass.Settings(0, 0.3, 0.5, 0.5), 0.899, 0.1, 0, 0));
    }
}
