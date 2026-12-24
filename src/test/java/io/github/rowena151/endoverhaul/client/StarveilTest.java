package io.github.rowena151.endoverhaul.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

class StarveilTest {
    /** The kept grid gives the noise itself, out to the edge of what was asked for. */
    @Test
    void theGridIsTheNoise() {
        Random r = new Random(5);
        PatchGrid grid = new PatchGrid();
        for (int n = 0; n < 200; n++) {
            double x = r.nextDouble() * 4000 - 2000, z = r.nextDouble() * 4000 - 2000, reach = 1 + r.nextDouble() * 8;
            grid.over(x, z, reach);
            for (int k = 0; k < 40; k++) {
                double px = k == 0 ? x + reach : k == 1 ? x - reach : x + (r.nextDouble() * 2 - 1) * reach, pz = k < 2 ? z + reach : z + (r.nextDouble() * 2 - 1) * reach;
                assertEquals(Starveil.patch(px, pz), grid.at(px, pz), 1.0E-5);
            }
        }
    }

    /** The sea's outer ring in floats, straight south, lands a hair past the reach at some places: still on the grid. */
    @Test
    void theEdgeStaysOnTheGrid() {
        PatchGrid grid = new PatchGrid();
        for (int far = 64; far <= 2048; far++) {
            float reach = far * 0.94F;
            double z = Math.ceil(-reach / 210.0) + (double) reach / 210; // the edge itself on a grid line
            for (double cz : new double[] {Math.nextDown(z), z, z - 1e-9, z - 1e-7}) {
                grid.over(0, cz, reach / 210);
                grid.at(0, cz - (double) reach / 210);
                grid.at(0, cz + (double) reach / 210);
            }
        }
    }

    /** No slice of the sea is left out with a point of it on the screen, and one behind the eye is. */
    @Test
    void leavesOutOnlyWhatIsNotSeen() {
        Random r = new Random(7);
        int out = 0;
        for (int n = 0; n < 3000; n++) {
            Matrix4f view = new Matrix4f().perspective((float) Math.toRadians(40 + r.nextInt(70)), 1.8F, 0.05F, 3000)
                    .rotateX((r.nextFloat() - 0.5F) * 3.1F).rotateY(r.nextFloat() * 6.3F);
            double a = r.nextDouble() * 6.3, b = a + 0.0655;
            float reach = 720, up = 8 + r.nextInt(150), low = -up - 5, near = -up + 5, high = 200;
            float x0 = (float) Math.cos(a) * reach, z0 = (float) Math.sin(a) * reach, x1 = (float) Math.cos(b) * reach, z1 = (float) Math.sin(b) * reach;
            if (Starveil.inView(view, low, near, high, x0, z0, x1, z1)) continue;
            out++;
            for (int k = 0; k < 200; k++) {
                float s = r.nextFloat(), t = r.nextFloat() * (1 - s);
                Vector4f p = view.transform(new Vector4f(x0 * s + x1 * t, low + r.nextFloat() * (Mth.lerp(s + t, near, high) - low), z0 * s + z1 * t, 1));
                assertTrue(p.w <= 0 || Math.abs(p.x) > p.w || Math.abs(p.y) > p.w || p.z < -p.w, "left out, but on the screen");
            }
        }
        assertTrue(out > 1000, "hardly any left out: " + out);
    }
}
