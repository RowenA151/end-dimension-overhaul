package io.github.rowena151.endoverhaul.biomelife;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import org.junit.jupiter.api.Test;

class UrnRulesTest {
    @Test
    void theDefaultsParseIntoFourBiomes() {
        var m = UrnRules.parse(UrnRules.DEFAULTS);
        assertEquals(4, m.size());
        assertEquals(0.05, m.get("endoverhaul:ribbons"), 1e-9);
    }

    @Test
    void badEntriesAreSkippedAndChancesClamped() {
        var m = UrnRules.parse(List.of("endoverhaul:ribbons=2", "nonamespace=0.5", "endoverhaul:x=", "endoverhaul:y=abc", "=0.3", " endoverhaul:z = -1 "));
        assertEquals(1.0, m.get("endoverhaul:ribbons"), 1e-9);
        assertEquals(0.0, m.get("endoverhaul:z"), 1e-9);
        assertFalse(m.containsKey("nonamespace"));
        assertEquals(2, m.size());
    }

    @Test
    void eachBiomeHasItsOwnLootTable() {
        assertEquals("pots/wayfarer_void_kelp_forest", UrnRules.lootPath("endoverhaul:void_kelp_forest"));
        assertEquals("endoverhaul", UrnRules.lootNamespace("endoverhaul:void_kelp_forest"));
    }
}
