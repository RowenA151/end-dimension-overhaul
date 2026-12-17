package io.github.rowena151.endoverhaul.lattice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The life value: full to 70% of a domain's radius, halving every 5%, nothing past 105%, summed and capped at 1. */
class LifeValueTest {
    private static final DomainLife.Shape S = DomainLife.Shape.DEFAULT;

    @Test
    void shapeOfOneDomain() {
        assertEquals(1.0, S.at(0, 100));
        assertEquals(1.0, S.at(70, 100));
        assertEquals(0.5, S.at(75, 100), 1e-9);
        assertEquals(0.25, S.at(80, 100), 1e-9);
        assertEquals(Math.pow(0.5, 6), S.at(100, 100), 1e-9);
        assertTrue(S.at(104.9, 100) > 0);
        assertEquals(0.0, S.at(105.1, 100));
        assertEquals(0.0, S.at(10, 0));
    }

    @Test
    void overlappingDomainsAddUpToOne() {
        var a = new DomainLife.Source(0, 0, 100, 1);
        var b = new DomainLife.Source(150, 0, 100, 1);
        // 75 from each: half from each
        assertEquals(1.0, DomainLife.life(75, 0, List.of(a, b), S), 1e-9);
        assertEquals(1.0, DomainLife.life(0, 0, List.of(a, b), S));
        // 80 from a (0.25), 70 from b (1): capped
        assertEquals(1.0, DomainLife.life(80, 0, List.of(a, b), S));
        assertEquals(0.25, DomainLife.life(-80, 0, List.of(a, b), S), 1e-9);
        assertEquals(0.0, DomainLife.life(1000, 0, List.of(a, b), S));
    }

    @Test
    void aSlainDragonsLifeFades() {
        long fade = 72000;
        assertEquals(1.0, DomainLife.fade(0, fade));
        assertEquals(0.5, DomainLife.fade(36000, fade), 1e-9);
        assertEquals(0.0, DomainLife.fade(72000, fade));
        assertEquals(0.0, DomainLife.fade(100000, fade));
        assertEquals(0.0, DomainLife.fade(5, 0));
        var dying = new DomainLife.Source(0, 0, 100, DomainLife.fade(18000, fade));
        assertEquals(0.75, DomainLife.life(10, 0, List.of(dying), S), 1e-9);
    }
}
