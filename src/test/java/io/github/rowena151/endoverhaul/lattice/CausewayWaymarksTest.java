package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The First's causeway waymarks (Dec 21): every n-th stone of each link, each once, whichever box asks. */
class CausewayWaymarksTest {
    private static WellCauseways grid() {
        // a well in every 256 region, near its middle
        return new WellCauseways(42L, 256, WellCauseways.Params.DEFAULT, (i, j) -> new int[] {i * 256 + 128 + (i * 7 + j * 13) % 20, j * 256 + 128 + (i * 11 - j * 5) % 20},
                (x, z, r) -> true);
    }

    @Test
    void everyFifthStoneIsMarkedOnceWhicheverChunkAsks() {
        WellCauseways cw = grid();
        // the whole area at once, and chunk by chunk: the same stones
        List<WellCauseways.Stone> whole = cw.waymarks(0, 0, 1023, 1023, 5);
        Set<WellCauseways.Stone> byChunk = new HashSet<>();
        int total = 0;
        for (int cx = 0; cx < 64; cx++)
            for (int cz = 0; cz < 64; cz++) {
                List<WellCauseways.Stone> got = cw.waymarks(cx * 16, cz * 16, cx * 16 + 15, cz * 16 + 15, 5);
                total += got.size();
                byChunk.addAll(got);
            }
        assertTrue(whole.size() > 10, "only " + whole.size() + " waymarks over 1024 blocks");
        assertEquals(whole.size(), total, "a waymark was counted in two chunks or none");
        assertEquals(new HashSet<>(whole), byChunk);
        // every link's stones: the marked ones are exactly each 5th
        List<WellCauseways.Stone> all = new ArrayList<>();
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) for (var l : cw.links(i, j)) all.addAll(List.of(l.stones()));
        assertTrue(whole.size() * 5 <= all.size() + 5 * 32, "more waymarks than every 5th stone");
        assertTrue(cw.waymarks(0, 0, 1023, 1023, 0).isEmpty());
    }
}
