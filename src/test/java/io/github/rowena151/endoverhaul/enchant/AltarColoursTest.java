package io.github.rowena151.endoverhaul.enchant;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AltarColoursTest {
    private static final List<String> ALLOWED = List.of("minecraft:sharpness", "minecraft:efficiency", "minecraft:protection",
            "minecraft:fire_protection", "minecraft:blast_protection", "minecraft:projectile_protection", "minecraft:unbreaking",
            "minecraft:power", "minecraft:looting", "minecraft:fortune", "minecraft:piercing");

    @Test
    void everyAllowedEnchantmentHasItsOwnColour() {
        Set<Integer> seen = new HashSet<>();
        for (String id : ALLOWED) {
            int c = AltarColours.colour(id);
            assertTrue(seen.add(c), id + " shares a colour");
            assertNotEquals(AltarColours.WORN, c);
            assertNotEquals(AltarColours.SPENT, c);
        }
    }

    @Test
    void wornRuneIsWorn() {
        assertEquals(AltarColours.WORN, AltarColours.colour(null));
    }

    @Test
    void modEnchantmentsGetASteadyBrightColour() {
        int a = AltarColours.colour("othermod:lifesteal");
        assertEquals(a, AltarColours.colour("othermod:lifesteal"));
        assertTrue(a >= 0 && a <= 0xFFFFFF);
        int r = a >> 16 & 255, g = a >> 8 & 255, b = a & 255;
        assertTrue(Math.max(r, Math.max(g, b)) > 200, "too dark: " + Integer.toHexString(a));
    }

    @Test
    void hsvPrimaries() {
        assertEquals(0xFF0000, AltarColours.hsvToRgb(0f, 1f, 1f));
        assertEquals(0x00FF00, AltarColours.hsvToRgb(1f / 3, 1f, 1f));
        assertEquals(0x0000FF, AltarColours.hsvToRgb(2f / 3, 1f, 1f));
    }
}
