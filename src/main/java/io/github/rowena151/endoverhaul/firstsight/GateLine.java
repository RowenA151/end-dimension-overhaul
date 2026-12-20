package io.github.rowena151.endoverhaul.firstsight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * One First-sight gate line (docs/20): from a gate, outward toward its linked pair. Pure maths, no Minecraft types, so
 * it unit tests: a pair in the same dimension gets a line toward it ({@code lineLength} at most, right to it when
 * nearer); a pair in another dimension gets a line straight up ({@code upLength}).
 *
 * @param x the gate's centre
 * @param dx a unit direction
 * @param length blocks
 * @param kind {@link #RIFT} or {@link #FRAME}
 * @param up whether the pair is in another dimension (the line runs straight up)
 */
public record GateLine(double x, double y, double z, double dx, double dy, double dz, double length, int kind, boolean up) {
    /** A Rift Gate (any: placed, lattice or extra). */
    public static final int RIFT = 0;
    /** An End frame or a Threshold frame (its pair is always across the Overworld/End line). */
    public static final int FRAME = 1;

    /** A line from (x, y, z) toward a pair at (tx, ty, tz) in the same dimension; null when the pair stands right there. */
    public static GateLine toward(double x, double y, double z, double tx, double ty, double tz, int kind, double maxLength) {
        double ddx = tx - x, ddy = ty - y, ddz = tz - z;
        double d = Math.sqrt(ddx * ddx + ddy * ddy + ddz * ddz);
        if (d < 1.0 || maxLength <= 0) return null;
        return new GateLine(x, y, z, ddx / d, ddy / d, ddz / d, Math.min(d, maxLength), kind, false);
    }

    /** A line from (x, y, z) straight up: the pair is in another dimension. */
    public static GateLine up(double x, double y, double z, int kind, double upLength) {
        return upLength <= 0 ? null : new GateLine(x, y, z, 0, 1, 0, upLength, kind, true);
    }

    /** The far end of the line. */
    public double[] end() {
        return new double[] {x + dx * length, y + dy * length, z + dz * length};
    }

    /** The {@code max} lines whose gates are nearest (px, py, pz), nearest first (ties by position, so the order is stable). */
    public static List<GateLine> nearest(List<GateLine> lines, double px, double py, double pz, int max) {
        List<GateLine> out = new ArrayList<>(lines);
        out.sort(Comparator.<GateLine>comparingDouble(l -> sq(l.x - px) + sq(l.y - py) + sq(l.z - pz))
                .thenComparingDouble(GateLine::x).thenComparingDouble(GateLine::z).thenComparingDouble(GateLine::y));
        return out.size() > max ? List.copyOf(out.subList(0, Math.max(0, max))) : out;
    }

    /**
     * {@code lines} with the second of any two lines that run over each other dropped: a pair whose halves stand within
     * reach of each other draws one line between them, not two on top of each other.
     */
    public static List<GateLine> withoutOverlaps(List<GateLine> lines) {
        List<GateLine> out = new ArrayList<>(lines.size());
        for (GateLine l : lines) {
            double[] e = l.end();
            boolean twin = false;
            for (GateLine o : out) {
                double[] oe = o.end();
                if (!o.up() && !l.up() && near(o.x, o.y, o.z, e) && near(l.x, l.y, l.z, oe)) {
                    twin = true;
                    break;
                }
            }
            if (!twin) out.add(l);
        }
        return out;
    }

    private static boolean near(double x, double y, double z, double[] p) {
        return sq(x - p[0]) + sq(y - p[1]) + sq(z - p[2]) < 0.25;
    }

    /**
     * How bright a line is at {@code s} blocks along it, at {@code time} seconds: pulses run outward at {@code speed}
     * blocks a second, one every {@code period} blocks, over a steady base; an up line fades out toward its top.
     */
    public static double brightness(double s, double length, boolean up, double time, double speed, double period) {
        double phase = period <= 0 ? 0 : (s - time * speed) / period;
        double pulse = 0.5 + 0.5 * Math.cos(2 * Math.PI * phase);
        double fade = length <= 0 ? 0 : 1.0 - Math.min(1.0, s / length);
        double tail = up ? Math.sqrt(fade) : 0.4 + 0.6 * Math.sqrt(fade);
        return (0.35 + 0.65 * pulse * pulse) * tail;
    }

    private static double sq(double v) {
        return v * v;
    }
}
