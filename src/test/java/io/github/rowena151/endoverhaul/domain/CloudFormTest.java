package io.github.rowena151.endoverhaul.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CloudFormTest {
    private static final List<CloudForm.Body> STORM = CloudForm.cell(99, 1, 1, 1, 0, 0, 0, 1, new ArrayList<>());

    /** Many small boxes of nearly one size, and fewer with each level of detail. */
    @Test
    void aCloudIsManySmallBoxesFewerFarOff() {
        int last = Integer.MAX_VALUE;
        for (int detail = 0; detail < CloudForm.DETAILS; detail++) {
            float[] f = CloudForm.build(STORM, 99, detail, CloudForm.STEP);
            int n = f.length / CloudForm.F;
            assertTrue(n > 0 && n < last, "detail " + detail + ": " + n);
            last = n;
            if (detail == 0) for (int o = 0; o < f.length; o += CloudForm.F) assertTrue(f[o + 3] > 2 && f[o + 3] < 6, "half-width " + f[o + 3]);
        }
    }

    /** Crests face the light, undersides do not. */
    @Test
    void theTopIsLighterThanTheFoot() {
        float[] f = CloudForm.build(STORM, 99, 0, CloudForm.STEP);
        double up = 0, down = 0;
        int ups = 0, downs = 0;
        for (int o = 0; o < f.length; o += CloudForm.F) {
            for (int q = 5; q < 9; q++) assertTrue(f[o + q] >= 0 && f[o + q] <= 1);
            assertEquals(1, Math.sqrt(f[o + 9] * f[o + 9] + f[o + 10] * f[o + 10] + f[o + 11] * f[o + 11]), 0.01);
            if (f[o + 10] > 0.6) {
                up += f[o + 6];
                ups++;
            } else if (f[o + 10] < -0.6) {
                down += f[o + 6];
                downs++;
            }
        }
        assertTrue(up / ups > 1.5 * down / downs, up / ups + " vs " + down / downs);
    }

    /** A cloud built in tiles is the cloud built whole: no seam, no box twice. */
    @Test
    void tilesMeetWithoutASeam() {
        Set<List<Float>> whole = boxes(CloudForm.build(STORM, 5, CloudForm.STEP, null)), tiled = new HashSet<>();
        int n = 0;
        for (int i = -40; i < 40; i += 10)
            for (int k = -40; k < 40; k += 10) {
                Set<List<Float>> t = boxes(CloudForm.build(STORM, 5, CloudForm.STEP, new CloudForm.Tile(i, k, 10)));
                n += t.size();
                tiled.addAll(t);
            }
        assertEquals(whole.size(), n);
        assertEquals(whole, tiled);
    }

    private static Set<List<Float>> boxes(float[] f) {
        Set<List<Float>> out = new HashSet<>();
        for (int o = 0; o < f.length; o += CloudForm.F) out.add(List.of(f[o], f[o + 1], f[o + 2], f[o + 3], f[o + 6]));
        return out;
    }
}
