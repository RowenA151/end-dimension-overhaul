package io.github.rowena151.endoverhaul.pond;

/**
 * What a Tear Cube is made of, counted in tiny cubes: a cube of size n is n of them. Joining, splitting and drinking only
 * ever move whole units about, so no round of merge and kill makes more cube than went in. Pure maths, no Minecraft types.
 */
public final class CubeMass {
    private CubeMass() {}

    /** The size cubes of {@code a} and {@code b} make together, or 0 if that is more than {@code cap}. */
    public static int joined(int a, int b, int cap) {
        return a > 0 && b > 0 && a + b <= cap ? a + b : 0;
    }

    /** The sizes of the two pieces a burst cube of {@code size} (2 or more) leaves, the bigger first. */
    public static int[] halves(int size) {
        return new int[] {size - size / 2, size / 2};
    }

    /** How many of the {@code held} liquids a burst cube of {@code size} carried go to its bigger piece: its share, rounded up. */
    public static int bigShare(int held, int size) {
        int big = size - size / 2;
        return Math.min(big, (held * big + size - 1) / size);
    }
}
