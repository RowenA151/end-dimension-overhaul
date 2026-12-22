package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FogReachTest {
    @Test
    void ordinaryFogIsKept() {
        assertEquals(new FogReach(172.8F, 192), FogReach.of(172.8F, 192, 192));
        assertEquals(new FogReach(4, 40), FogReach.of(4, 40, 192)); // the deep layer's, a storm's
        assertEquals(new FogReach(-8, 96), FogReach.of(-8, 96, 192));
    }

    /** Distant Horizons' "no fog" planes (4.206942E14, 4.206942E19), which crashed the Starveil on 2026-12-22. */
    @Test
    void fogTakenAwayEndsWithTheLand() {
        for (int chunks = 2; chunks <= 32; chunks++) {
            float land = chunks * 16;
            for (FogReach r : new FogReach[] {FogReach.of(4.206942E14F, 4.206942E19F, land), FogReach.of(Float.MAX_VALUE, Float.MAX_VALUE, land),
                    FogReach.of(0, Float.POSITIVE_INFINITY, land), FogReach.of(Float.MAX_VALUE, land, land), FogReach.of(Float.NaN, Float.NaN, land)}) {
                assertEquals(land, r.end());
                assertTrue(r.start() < r.end() && r.start() > 0, r.toString());
            }
        }
    }

    @Test
    void theEndIsAlwaysPastTheStart() {
        assertEquals(new FogReach(50, 51), FogReach.of(50, 50, 192));
        assertEquals(new FogReach(50, 51), FogReach.of(50, 20, 192));
    }
}
