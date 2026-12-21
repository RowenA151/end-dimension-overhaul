package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.terrain.Ribbons;
import org.junit.jupiter.api.Test;

/** The Ribbons' Fragment cores (Dec 21): about half the loose lumps beside the strips count as big, and few of those hold a core. */
class RibbonCoreTest {
    @Test
    void someBigLumpsHoldACore() {
        java.util.Set<Long> lumps = new java.util.HashSet<>(), big = new java.util.HashSet<>();
        int cores = 0;
        for (long seed = 1; seed <= 4; seed++) {
            Ribbons r = Ribbons.of(seed, Ribbons.Settings.DEFAULT);
            Ribbons.Column c = new Ribbons.Column();
            int sx = Integer.MIN_VALUE, sz = 0;
            for (int x = -8000; x < 8000 && sx == Integer.MIN_VALUE; x += 64)
                for (int z = -8000; z < 8000; z += 64) {
                    if (!r.mayHold(x, z)) continue;
                    r.column(x, z, 400, c);
                    if (c.strips() > 0) {
                        sx = x;
                        sz = z;
                        break;
                    }
                }
            if (sx == Integer.MIN_VALUE) continue;
            for (int x = sx - 160; x < sx + 160; x++)
                for (int z = sz - 160; z < sz + 160; z++) {
                    r.column(x, z, 400, c);
                    for (int k = 0; k < c.layers; k++) {
                        if (!c.loose[k]) continue;
                        long key = seed * 31 + ((long) c.lumpX[k] << 32 ^ c.lumpZ[k] & 0xFFFFFFFFL);
                        if (!lumps.add(key)) continue;
                        if (c.lumpExtent[k] >= 5.5) {
                            big.add(key);
                            if (RibbonCoreFeature.core(seed, c.lumpX[k], c.lumpZ[k], c.lumpExtent[k], 5.5, 0.1)) cores++;
                        }
                    }
                }
        }
        double bigShare = big.size() / (double) Math.max(1, lumps.size()), coreShare = cores / (double) Math.max(1, big.size());
        System.out.println("ribbon lumps " + lumps.size() + ", big " + bigShare + ", cores " + cores + " (" + coreShare + ")");
        assertTrue(lumps.size() > 30 && bigShare > 0.2 && bigShare < 0.8, "few big lumps: " + big.size() + " of " + lumps.size());
        assertTrue(coreShare < 0.25, "core share " + coreShare + " of " + big.size());
    }
}
