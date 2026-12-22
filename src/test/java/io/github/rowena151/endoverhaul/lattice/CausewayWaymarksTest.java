package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The First's road over their causeways: one span a stone, every n-th with a milestone, each once, whichever box asks. */
class CausewayWaymarksTest {
    private static WellCauseways grid() {
        // a well in every 256 region, near its middle
        return new WellCauseways(42L, 256, WellCauseways.Params.DEFAULT, (i, j) -> new int[] {i * 256 + 128 + (i * 7 + j * 13) % 20, j * 256 + 128 + (i * 11 - j * 5) % 20},
                (x, z, r) -> true);
    }

    @Test
    void everyStoneCarriesOneSpanAndEveryFifthAMilestoneWhicheverChunkAsks() {
        WellCauseways cw = grid();
        // the whole area at once, and chunk by chunk: the same spans
        List<WellCauseways.Span> whole = cw.spans(0, 0, 1023, 1023, 5);
        Set<WellCauseways.Span> byChunk = new HashSet<>();
        int total = 0;
        for (int cx = 0; cx < 64; cx++)
            for (int cz = 0; cz < 64; cz++) {
                List<WellCauseways.Span> got = cw.spans(cx * 16, cz * 16, cx * 16 + 15, cz * 16 + 15, 5);
                total += got.size();
                byChunk.addAll(got);
            }
        assertEquals(whole.size(), total, "a span was counted in two chunks or none");
        assertEquals(new HashSet<>(whole), byChunk);
        long marked = whole.stream().filter(WellCauseways.Span::milestone).count();
        assertTrue(marked > 10, "only " + marked + " milestones over 1024 blocks");
        assertTrue(marked * 5 <= whole.size() + 5 * 32, "more milestones than every 5th stone");
        assertTrue(cw.spans(0, 0, 1023, 1023, 0).stream().noneMatch(WellCauseways.Span::milestone));
        for (var s : whole) assertTrue(!s.stone().pebble(), "a road over a pebble");
    }

    @Test
    void theRoadRunsOnAlongItsLink() {
        WellCauseways cw = grid();
        List<WellCauseways.Span> spans = cw.spans(0, 0, 1023, 1023, 5);
        List<WellCauseways.Link> links = new ArrayList<>();
        for (int i = -1; i < 5; i++) for (int j = -1; j < 5; j++) links.addAll(List.of(cw.links(i, j)));
        for (var s : spans) {
            assertEquals(1, Math.hypot(s.ux(), s.uz()), 1e-9);
            var l = links.stream().filter(k -> List.of(k.stones()).contains(s.stone())).findFirst().orElseThrow();
            double along = (s.ux() * (l.bx() - l.ax()) + s.uz() * (l.bz() - l.az())) / l.length();
            assertTrue(along > 0.6, "a span turned " + Math.toDegrees(Math.acos(along)) + " degrees off its link");
        }
    }

    @Test
    void neighbouringSpansShareTheGapBetweenThem() {
        // each span keeps to its own half of the way to the next, so both must hold the same distance
        List<WellCauseways.Span> spans = grid().spans(0, 0, 1023, 1023, 5);
        int pairs = 0;
        for (var a : spans)
            for (var b : spans) {
                double d = Math.hypot(a.stone().x() - b.stone().x(), a.stone().z() - b.stone().z());
                if (b.k() != a.k() + 1 || Math.abs(a.ahead() - d) > 1e-9) continue;
                assertEquals(d, b.back(), 1e-9);
                pairs++;
            }
        assertTrue(pairs > spans.size() / 2, "only " + pairs + " neighbouring pairs of " + spans.size() + " spans");
    }
}
