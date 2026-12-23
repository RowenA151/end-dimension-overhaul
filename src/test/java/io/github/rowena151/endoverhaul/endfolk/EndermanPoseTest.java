package io.github.rowena151.endoverhaul.endfolk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rowena151.endoverhaul.endfolk.Gestures.Gesture;
import org.junit.jupiter.api.Test;

class EndermanPoseTest {
    private static float far(EndermanPose a, EndermanPose b) {
        float x = Math.abs(a.lean() - b.lean()) + Math.abs(a.hold() - b.hold());
        return Math.max(x, Math.abs(a.arm() * a.hold() - b.arm() * b.hold()));
    }

    /** Nothing jumps from one tenth of a tick to the next, and each ends in the pose the next begins with. */
    @Test
    void movesWithoutJumps() {
        for (Gesture g : new Gesture[] {Gesture.TEAR, Gesture.LIFT, Gesture.THROW, Gesture.BOW, Gesture.COWER, Gesture.GIVE}) {
            int total = g == Gesture.THROW ? 13 : 36;
            for (float t = 0; t < total; t += 0.1F) {
                float jump = far(EndermanPose.at(g, t, total), EndermanPose.at(g, t + 0.1F, total));
                assertTrue(jump < 0.13F, g + " jumps by " + jump + " at " + t);
            }
            if (g != Gesture.THROW) assertTrue(far(EndermanPose.at(g, 0, total), EndermanPose.NONE) < 0.05F, g + " starts with a jerk");
        }
        assertTrue(far(EndermanPose.at(Gesture.TEAR, 36, 36), EndermanPose.at(Gesture.THROW, 0, 13)) < 0.1F, "from the lift to the throw");
        assertTrue(far(EndermanPose.at(Gesture.THROW, 13, 13), EndermanPose.NONE) < 0.05F, "after the throw");
        assertTrue(far(EndermanPose.at(Gesture.BOW, 36, 36), EndermanPose.NONE) < 0.05F, "after a bow");
    }

    /** Its hands get down to the ground (24 pixels under the model's middle) for the block, and over its head with it. */
    @Test
    void handsReachTheGroundAndPassTheHead() {
        EndermanPose down = EndermanPose.at(Gesture.TEAR, 36 * EndermanPose.OUT, 36), up = EndermanPose.at(Gesture.TEAR, 36 * 0.9F, 36);
        float rest = -12 + 28 * (float) Math.cos(-0.5);
        assertTrue(rest + down.shift()[0] > 17, "hands at " + (rest + down.shift()[0]));
        assertTrue(rest + up.shift()[0] < -30, "hands at " + (rest + up.shift()[0]));
        assertEquals(0, EndermanPose.NONE.shift()[0], 1e-4);
        assertEquals(0, EndermanPose.NONE.shift()[1], 1e-4);
    }

    /** The throw comes down where it was aimed, near or far, up or down. */
    @Test
    void throwsLandWhereAimed() {
        for (double[] to : new double[][] {{12, 4, 0}, {5, 7, 3}, {18, -6, -4}, {8, 0, 8}, {1, 12, 0}}) {
            var v = HurlGoal.aim(net.minecraft.world.phys.Vec3.ZERO, new net.minecraft.world.phys.Vec3(to[0], to[1], to[2]), 1.15, HurledBlock.GRAVITY);
            double x = 0, y = 0, z = 0, vx = v.x, vy = v.y, vz = v.z, best = 1e9;
            for (int t = 0; t < 60; t++) {
                for (int i = 0; i <= 10; i++) best = Math.min(best, Math.hypot(Math.hypot(x + vx * i / 10 - to[0], y + vy * i / 10 - to[1]), z + vz * i / 10 - to[2]));
                x += vx;
                y += vy;
                z += vz;
                vx *= 0.99;
                vy = vy * 0.99 - HurledBlock.GRAVITY;
                vz *= 0.99;
            }
            assertTrue(best < 0.4, "missed by " + best);
        }
    }
}
