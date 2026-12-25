package io.github.rowena151.endoverhaul.boss;

/**
 * The way the True Wyrm's head has come, and so where the rest of it is: each part of its body goes through the very
 * places the head went through. One mark a tick, with which way was up for it there; anything between is worked out from
 * how far behind the head it lies, so both sides of the game and every frame agree. Pure maths (no Minecraft types).
 */
public final class WyrmTrail {
    /** A place along its body: where the middle of it is, which way is ahead and which is up (unit vectors). */
    public static final class Spot {
        public double x, y, z, fx, fy, fz, ux, uy, uz;

        /** To its right. */
        public double rx() {
            return fy * uz - fz * uy;
        }

        public double ry() {
            return fz * ux - fx * uz;
        }

        public double rz() {
            return fx * uy - fy * ux;
        }
    }

    /** Numbers a mark takes: its place, its up, and how far the head had come by then. */
    private static final int MARK = 7;
    /** How far to each side of a place its direction is read from. */
    private static final double FEEL = 1.3;
    private final double length;
    private double[] marks = new double[MARK * 256];
    private int count;
    private double lastStep;

    /** @param length blocks of its way to remember */
    public WyrmTrail(double length) {
        this.length = length + 4 * FEEL;
    }

    public boolean isEmpty() {
        return count == 0;
    }

    /** Starts afresh, stretched out straight behind a head at (x, y, z) that looks along the level (fx, fz). */
    public void lay(double x, double y, double z, double fx, double fz) {
        count = 0;
        double l = Math.max(1e-6, Math.hypot(fx, fz));
        for (int i = 8; i >= 0; i--) {
            double back = length * i / 8;
            add(x - fx / l * back, y, z - fz / l * back, 0, 1, 0);
        }
        lastStep = 0;
    }

    private void add(double x, double y, double z, double ux, double uy, double uz) {
        if ((count + 1) * MARK > marks.length) {
            int from = first();
            if (from > 0) {
                System.arraycopy(marks, from * MARK, marks, 0, (count - from) * MARK);
                count -= from;
            }
            if ((count + 1) * MARK > marks.length) marks = java.util.Arrays.copyOf(marks, marks.length * 2);
        }
        int i = count * MARK;
        double far = 0;
        if (count > 0) {
            int p = i - MARK;
            lastStep = Math.sqrt(sq(x - marks[p]) + sq(y - marks[p + 1]) + sq(z - marks[p + 2]));
            far = marks[p + 6] + lastStep;
        }
        marks[i] = x;
        marks[i + 1] = y;
        marks[i + 2] = z;
        marks[i + 3] = ux;
        marks[i + 4] = uy;
        marks[i + 5] = uz;
        marks[i + 6] = far;
        count++;
    }

    private static double sq(double v) {
        return v * v;
    }

    /** The oldest mark still needed. */
    private int first() {
        double need = marks[(count - 1) * MARK + 6] - length;
        int i = 0;
        while (i + 1 < count && marks[(i + 1) * MARK + 6] < need) i++;
        return i;
    }

    /** The head has come to (x, y, z). Up turns with it, and it rights itself as it goes. */
    public void push(double x, double y, double z) {
        if (count == 0) {
            lay(x, y, z, 0, 1);
            return;
        }
        int p = (count - 1) * MARK;
        double dx = x - marks[p], dy = y - marks[p + 1], dz = z - marks[p + 2], d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double ux = marks[p + 3], uy = marks[p + 4], uz = marks[p + 5];
        if (d > 1e-5) {
            dx /= d;
            dy /= d;
            dz /= d;
            double k = ux * dx + uy * dy + uz * dz;
            ux -= k * dx;
            uy -= k * dy;
            uz -= k * dz;
            // toward the sky, the more the flatter it swims; from straight upside down over its side
            double level = Math.max(0, 1 - Math.abs(dy)), w = 0.2 * level * Math.min(1, d);
            double sx = -dy * dx, sy = 1 - dy * dy, sz = -dy * dz;
            if (ux * sx + uy * sy + uz * sz < -0.98 * Math.sqrt(sx * sx + sy * sy + sz * sz)) {
                sx -= dz;
                sz += dx;
            }
            ux += w * sx;
            uy += w * sy;
            uz += w * sz;
            double l = Math.sqrt(ux * ux + uy * uy + uz * uz);
            if (l > 1e-6) {
                ux /= l;
                uy /= l;
                uz /= l;
            } else {
                ux = 0;
                uy = 1;
                uz = 0;
            }
        }
        add(x, y, z, ux, uy, uz);
    }

    /**
     * Where its body is {@code behind} blocks behind its head, {@code ago} of a tick before the last mark (0 to 1: a frame
     * between two ticks).
     */
    public Spot at(double behind, double ago, Spot to) {
        double head = marks[(count - 1) * MARK + 6] - lastStep * ago, s = head - behind;
        double[] a = new double[6], b = new double[6], c = new double[6];
        read(s, a);
        read(s + FEEL, b);
        read(s - FEEL, c);
        to.x = a[0];
        to.y = a[1];
        to.z = a[2];
        double fx = b[0] - c[0], fy = b[1] - c[1], fz = b[2] - c[2], l = Math.sqrt(fx * fx + fy * fy + fz * fz);
        if (l < 1e-6) {
            fz = l = 1;
            fx = fy = 0;
        }
        to.fx = fx / l;
        to.fy = fy / l;
        to.fz = fz / l;
        double k = a[3] * to.fx + a[4] * to.fy + a[5] * to.fz, ux = a[3] - k * to.fx, uy = a[4] - k * to.fy, uz = a[5] - k * to.fz;
        l = Math.max(1e-6, Math.sqrt(ux * ux + uy * uy + uz * uz));
        to.ux = ux / l;
        to.uy = uy / l;
        to.uz = uz / l;
        return to;
    }

    /** The mark, or what lies between two, {@code far} along its way; straight on past either end. */
    private void read(double far, double[] to) {
        int lo = 0, hi = count - 1;
        while (hi - lo > 1) {
            int mid = (lo + hi) >>> 1;
            if (marks[mid * MARK + 6] <= far) lo = mid;
            else hi = mid;
        }
        // two marks in one place say nothing of a way: the ones before them do
        while (lo > 0 && marks[hi * MARK + 6] - marks[lo * MARK + 6] < 1e-4) lo--;
        int i = lo * MARK, j = hi * MARK;
        double span = marks[j + 6] - marks[i + 6], t = span < 1e-6 ? 0 : (far - marks[i + 6]) / span, u = Math.max(0, Math.min(1, t));
        for (int k = 0; k < 3; k++) {
            to[k] = marks[i + k] + (marks[j + k] - marks[i + k]) * t;
            to[k + 3] = marks[i + k + 3] + (marks[j + k + 3] - marks[i + k + 3]) * u;
        }
    }

    /** Every {@code step}th mark still needed, oldest first, as (x, y, z) less (ox, oy, oz): for a client that begins to see it. */
    public float[] save(double ox, double oy, double oz, int step) {
        int from = first(), n = (count - 1 - from) / step + 1;
        float[] out = new float[n * 3];
        for (int k = 0; k < n; k++) {
            int i = (count - 1 - (n - 1 - k) * step) * MARK;
            out[k * 3] = (float) (marks[i] - ox);
            out[k * 3 + 1] = (float) (marks[i + 1] - oy);
            out[k * 3 + 2] = (float) (marks[i + 2] - oz);
        }
        return out;
    }

    public void load(float[] saved, double ox, double oy, double oz) {
        count = 0;
        for (int k = 0; k + 2 < saved.length; k += 3) {
            if (count == 0) add(saved[k] + ox, saved[k + 1] + oy, saved[k + 2] + oz, 0, 1, 0);
            else push(saved[k] + ox, saved[k + 1] + oy, saved[k + 2] + oz);
        }
        lastStep = 0;
    }
}
