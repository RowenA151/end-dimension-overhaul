package io.github.rowena151.endoverhaul.worldgen;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.junit.jupiter.api.Test;

/** endoverhaul:column_cache gives its argument's values exactly, once per column, and never mixes two owners. */
class ColumnCacheDensityTest {
    /** A 2D function that counts its calls; {@code k} tells two instances apart. */
    private record Counting(double k, AtomicInteger calls) implements DensityFunction.SimpleFunction {
        @Override
        public double compute(FunctionContext ctx) {
            calls.incrementAndGet();
            return k * 1000 + ctx.blockX() * 31 + ctx.blockZ();
        }

        @Override
        public double minValue() {
            return -1e9;
        }

        @Override
        public double maxValue() {
            return 1e9;
        }

        @Override
        public net.minecraft.util.KeyDispatchDataCodec<? extends DensityFunction> codec() {
            throw new UnsupportedOperationException();
        }
    }

    @Test
    void exactOncePerColumnAndPerOwner() {
        AtomicInteger ca = new AtomicInteger(), cb = new AtomicInteger();
        Counting fa = new Counting(1, ca), fb = new Counting(2, cb);
        ColumnCacheDensity a = new ColumnCacheDensity(fa), b = new ColumnCacheDensity(fb);
        for (int y = -64; y < 0; y++)
            for (int x = 16; x < 32; x++)
                for (int z = -16; z < 0; z++) {
                    DensityFunction.SinglePointContext p = new DensityFunction.SinglePointContext(x, y, z);
                    assertEquals(fa.compute(p), a.compute(p));
                    assertEquals(fb.compute(p), b.compute(p)); // alternating owners on one thread never mix values
                }
        int columns = 256, rows = 64;
        ca.set(0);
        for (int y = 0; y < rows; y++)
            for (int x = 16; x < 32; x++)
                for (int z = -16; z < 0; z++) a.compute(new DensityFunction.SinglePointContext(x, y, z));
        assertEquals(columns, ca.get(), "one call per column");
    }
}
