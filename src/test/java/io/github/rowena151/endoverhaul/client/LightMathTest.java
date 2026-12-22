package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LightMathTest {
    @Test
    void openLandIsBrighterAndLampsKeepTheirLight() {
        assertEquals(0.37F, LightMath.ambient(0.25F, 0.25F, 0.37F, 0, 1), 1e-5); // no lamp: the open light itself
        assertEquals(0.25F, LightMath.ambient(0.25F, 0.25F, 0.37F, 0, 0), 1e-5); // a cave: as it was
        assertEquals(0.9F, LightMath.ambient(0.9F, 0.25F, 0.37F, 1, 1), 1e-5); // beside a lamp: as it was
        float was = 0;
        for (int i = 0; i <= 15; i++) { // never darker for a brighter lamp
            float block = i / 15F, c = LightMath.ambient(0.25F + 0.75F * block, 0.25F, 0.37F, block, 1);
            assertTrue(c >= was);
            was = c;
        }
    }

    @Test
    void facesTakeTheirOwnShadeAndSlantsBlend() {
        assertEquals(1, shade(0, 1, 0));
        assertEquals(0.4F, shade(0, -1, 0));
        assertEquals(0.5F, shade(0, 0, -1));
        assertEquals(0.9F, shade(0, 0, 1));
        assertEquals(0.55F, shade(-1, 0, 0));
        assertEquals(0.75F, shade(1, 0, 0));
        float h = (float) Math.sqrt(0.5);
        assertEquals((0.75F + 0.9F) / 2, shade(h, 0, h), 1e-5);
    }

    private static float shade(float x, float y, float z) {
        return LightMath.shade(x, y, z, 1, 0.4F, 0.5F, 0.9F, 0.55F, 0.75F);
    }

    @Test
    void openUnderTheSkyClosedInACave() {
        assertEquals(1, LightMath.open(70, new int[] {68, 68, 70, 74}, 8));
        assertEquals(0, LightMath.open(20, new int[] {68, 68, 70, 74}, 8));
        assertEquals(0.5F, LightMath.open(70, new int[] {68, 120}, 8)); // half under a cliff
        assertEquals(1, LightMath.open(70, new int[] {-64, -64}, 8)); // over the void
    }
}
