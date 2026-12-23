package io.github.rowena151.endoverhaul.terrain;

import java.util.SplittableRandom;

/**
 * A wind fin (Dec 22): a tall blade of End Stone standing edge-on to the wind on a Ribbon, its upwind edge worn back into a
 * long slope and its top swept out downwind, like a shark's fin. The wind has bored an eye through some of the big ones,
 * and in the lee of each lies a drift of what it dropped there (Dec 23). Pure: the same roll gives the same fin.
 */
public final class WindFin {
    /** Most blocks a fin's foot reaches down to find its ground, and the most it may be from its middle. */
    public static final int ROOT = 4, MAX_HEIGHT = 18, MAX_REACH = 16;
    /** Shortest fin with room for an eye. */
    public static final int EYE_HEIGHT = 10;

    public final int height;
    /** Whether the wind has bored through it. */
    public final boolean eye;
    private final double length, wx, wz, sweep, eyeUp, eyeWide, eyeTall;

    /**
     * @param wind     the way the wind blows, an angle
     * @param eyeShare share of the fins tall enough for one that have an eye
     */
    public WindFin(long roll, int height, double wind, double eyeShare) {
        SplittableRandom r = new SplittableRandom(roll);
        this.height = Math.min(MAX_HEIGHT, height);
        length = this.height * (0.85 + 0.25 * r.nextDouble());
        sweep = 0.25 + 0.2 * r.nextDouble();
        double a = wind + (r.nextDouble() - 0.5) * 0.12;
        wx = Math.cos(a);
        wz = Math.sin(a);
        eye = this.height >= EYE_HEIGHT && r.nextDouble() < eyeShare;
        eyeUp = (this.height - 1) * (0.36 + 0.06 * r.nextDouble());
        double t = eyeUp / (this.height - 1);
        eyeWide = Math.min((back(t) - front(t)) * 0.25, (back(t) - front(t)) / 2 - 1.6); // a rim two blocks thick at least
        eyeTall = this.height * (0.15 + 0.03 * r.nextDouble());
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
        if (along < front - 0.35 || along > back + 0.35 || eye(along, up) < 1) return false;
        // thickest at the foot and along the middle, worn to an edge up and downwind
        double middle = 1 - Math.abs(2 * (along - front) / Math.max(1, back - front) - 1);
        return across <= 0.72 + (0.35 + 0.085 * height * (1 - t)) * Math.max(0, middle);
    }

    /** How far out from the eye's middle a spot on the blade lies: under 1 in the open eye, a little over it on its rim. */
    private double eye(double along, double up) {
        if (!eye) return 9;
        double t = eyeUp / (height - 1), middle = (front(t) + back(t)) / 2 + 0.5;
        return Math.hypot((along - middle) / eyeWide, (up - eyeUp) / eyeTall);
    }

    /** Whether the block is on the eye's rim, worn smooth. */
    public boolean rim(int dx, int k, int dz) {
        return eye(dx * wx + dz * wz, k) < 1.5;
    }

    /** The {dx, k, dz} of its eye's middle. */
    public int[] eyeMiddle() {
        double t = eyeUp / (height - 1), middle = (front(t) + back(t)) / 2 + 0.5;
        return new int[] {(int) Math.round(middle * wx), (int) Math.round(eyeUp), (int) Math.round(middle * wz)};
    }

    /**
     * What the wind has dropped behind the fin at column (dx, dz): half blocks of drift, 0 at its fringe, where only
     * loose bits lie, or -1 outside it. A tail that starts at the blade's downwind foot and runs out to nothing.
     */
    public int drift(int dx, int dz) {
        double along = dx * wx + dz * wz - back(0), across = Math.abs(-dx * wz + dz * wx);
        double tail = Math.min(height * 0.95, MAX_REACH - 1 - back(0)), t = Math.max(0, along) / tail;
        if (along < -1.5 || t >= 1) return -1;
        double side = across / ((1.3 + 0.11 * height) * Math.pow(1 - t, 0.6));
        if (side >= 1.4) return -1;
        return side >= 1 ? 0 : (int) Math.round(Math.min(5, 1.5 + height * 0.2) * Math.pow(1 - t, 0.9) * (1 - side * side));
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
