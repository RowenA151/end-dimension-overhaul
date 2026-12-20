package io.github.rowena151.endoverhaul.prey;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PreyLifeTest {
    @Test
    void lifeIsFullInsideThenHalvesThenStops() {
        assertEquals(1.0, PreyLife.life(0.0, 0.7, 0.05, 1.05), 1e-9);
        assertEquals(1.0, PreyLife.life(0.7, 0.7, 0.05, 1.05), 1e-9);
        assertEquals(0.5, PreyLife.life(0.75, 0.7, 0.05, 1.05), 1e-9);
        assertEquals(0.25, PreyLife.life(0.8, 0.7, 0.05, 1.05), 1e-9);
        assertEquals(Math.pow(0.5, 7), PreyLife.life(1.05, 0.7, 0.05, 1.05), 1e-9);
        assertEquals(0.0, PreyLife.life(1.06, 0.7, 0.05, 1.05), 1e-9);
        assertEquals(0.0, PreyLife.life(Double.NaN, 0.7, 0.05, 1.05), 1e-9);
    }

    @Test
    void shareRunsFromTheWildShareToAll() {
        assertEquals(0.6, PreyLife.share(0, 0.6), 1e-9);
        assertEquals(1.0, PreyLife.share(1, 0.6), 1e-9);
        assertEquals(0.8, PreyLife.share(0.5, 0.6), 1e-9);
        assertEquals(1.0, PreyLife.share(3, 0.6), 1e-9);
    }
}
