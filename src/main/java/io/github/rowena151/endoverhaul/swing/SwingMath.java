package io.github.rowena151.endoverhaul.swing;

/**
 * The Swingline's rope, as pure maths (no Minecraft types, so it unit tests): a maximum-length constraint, never a
 * spring and never a pull. Vectors are {@code double[3]} changed in place.
 */
public final class SwingMath {
    private SwingMath() {}

    /** How close to its full length (blocks) the rope counts as taut, for pumping. */
    public static final double TAUT_EPS = 0.05;

    /**
     * Holds {@code pos} within {@code length} of the anchor. Beyond it, the point goes back onto the sphere and only the
     * outward part of {@code vel} is removed; inside it (a slack rope) nothing changes. Returns whether the rope acted.
     */
    public static boolean constrain(double[] pos, double[] vel, double ax, double ay, double az, double length) {
        double dx = pos[0] - ax, dy = pos[1] - ay, dz = pos[2] - az;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d <= length || d < 1.0E-9) return false;
        double nx = dx / d, ny = dy / d, nz = dz / d;
        pos[0] = ax + nx * length;
        pos[1] = ay + ny * length;
        pos[2] = az + nz * length;
        double out = vel[0] * nx + vel[1] * ny + vel[2] * nz;
        if (out > 0) {
            vel[0] -= nx * out;
            vel[1] -= ny * out;
            vel[2] -= nz * out;
        }
        return true;
    }

    /** Whether a point is at (or past) the rope's full length. */
    public static boolean taut(double[] pos, double ax, double ay, double az, double length) {
        double dx = pos[0] - ax, dy = pos[1] - ay, dz = pos[2] - az;
        return Math.sqrt(dx * dx + dy * dy + dz * dz) >= length - TAUT_EPS;
    }

    /**
     * A pump: pushes {@code vel} by {@code accel} along the input direction {@code (ix, 0, iz)} flattened onto the plane
     * across the rope, so it only ever adds swing and never reels in or out.
     */
    public static void pump(double[] vel, double[] pos, double ax, double ay, double az, double ix, double iz, double accel) {
        double dx = pos[0] - ax, dy = pos[1] - ay, dz = pos[2] - az;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d < 1.0E-9 || accel <= 0) return;
        double nx = dx / d, ny = dy / d, nz = dz / d;
        double along = ix * nx + iz * nz;
        double tx = ix - nx * along, ty = -ny * along, tz = iz - nz * along;
        double t = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (t < 1.0E-6) return;
        vel[0] += tx / t * accel;
        vel[1] += ty / t * accel;
        vel[2] += tz / t * accel;
    }

    /**
     * The most speed a pump may build: the speed that would carry the player back up to the anchor's height and no
     * higher ({@code v^2 = 2 g h}, h how far below the anchor along gravity). So W/A/S/D never swing anyone above their
     * anchor ("gains height only by climbing"). {@code gy} is gravity's pull along y (positive pulls down, negative up
     * in a flipped field); returns 0 at or above the anchor, so no pump there.
     */
    public static double pumpCeiling(double[] pos, double ay, double gy) {
        double below = gy >= 0 ? ay - pos[1] : pos[1] - ay;
        if (below <= 0 || gy == 0) return 0;
        return Math.sqrt(2.0 * Math.abs(gy) * below);
    }

    /** Caps the speed of {@code vel} at {@code max}. */
    public static void cap(double[] vel, double max) {
        double s = Math.sqrt(vel[0] * vel[0] + vel[1] * vel[1] + vel[2] * vel[2]);
        if (s > max && s > 0) {
            double k = max / s;
            vel[0] *= k;
            vel[1] *= k;
            vel[2] *= k;
        }
    }

    /** The rope length a hook latches at, or is reeled to. */
    public static double clampLength(double length, double min, double max) {
        return Math.max(min, Math.min(max, length));
    }

    /** Extra wear for a catch: {@code perHalf} for each 0.5 blocks a tick of fall speed, from the distance fallen. */
    public static int catchWear(double fallDistance, double gravity, int perHalf) {
        if (fallDistance <= 0 || gravity <= 0 || perHalf <= 0) return 0;
        double speed = Math.sqrt(2.0 * gravity * fallDistance);
        return (int) Math.floor(speed / 0.5) * perHalf;
    }
}
