package io.github.rowena151.endoverhaul.terrain;

import java.util.SplittableRandom;

/**
 * A wind fin (Dec 22): a tall blade of End Stone standing edge-on to the wind on a Ribbon, its upwind edge worn back into a
 * long slope and its top swept out downwind, like a shark's fin. Pure: the same roll gives the same fin.
 */
public final class WindFin {
    /** Most blocks a fin's foot reaches down to find its ground, and the most it may be from its middle. */
    public static final int ROOT = 4, MAX_HEIGHT = 18, MAX_REACH = 16;

    public final int height;
    private final double length, wx, wz, sweep;

    /** @param wind the way the wind blows, an angle */
    public WindFin(long roll, int height, double wind) {
        SplittableRandom r = new SplittableRandom(roll);
        this.height = Math.min(MAX_HEIGHT, height);
        length = this.height * (0.85 + 0.25 * r.nextDouble());
        sweep = 0.25 + 0.2 * r.nextDouble();
        double a = wind + (r.nextDouble() - 0.5) * 0.12;
        wx = Math.cos(a);
        wz = Math.sin(a);
    }

    /** The blade's upwind and downwind edges at height share {@code t}, blocks along the wind from its middle. */
    private double front(double t) {
        return length * (-0.5 + 0.8 * Math.pow(t, 1.35));
    }

    private double back(double t) {
        return length * (0.3 + sweep * t * t * t);
    }

    /** Whether the block at (dx, dz) from the fin's middle, {@code k} up from its foot, is rock; below its foot, its root. */
    public boolean rock(int dx, int k, int dz) {
        if (k >= height || k < -ROOT) return false;
        double up = Math.max(0, k), along = dx * wx + dz * wz, across = Math.abs(-dx * wz + dz * wx), t = up / Math.max(1, height - 1);
        double front = front(t), back = back(t);
        if (along < front - 0.35 || along > back + 0.35) return false;
        // thickest at the foot and along the middle, worn to an edge up and downwind
        double middle = 1 - Math.abs(2 * (along - front) / Math.max(1, back - front) - 1);
        return across <= 0.72 + (0.35 + 0.085 * height * (1 - t)) * Math.max(0, middle);
    }

    /** The {dx, dz} of its foot's upwind and downwind ends, which want ground under them. */
    public int[][] footEnds() {
        return new int[][] {{(int) Math.round(front(0) * wx), (int) Math.round(front(0) * wz)}, {(int) Math.round(back(0) * wx), (int) Math.round(back(0) * wz)}};
    }

    /** Farthest any of its blocks lies from its middle, sideways. */
    public double reach() {
        return Math.hypot(length * Math.max(0.5, 0.3 + sweep) + 0.35, 1.07 + 0.085 * height);
    }
}
