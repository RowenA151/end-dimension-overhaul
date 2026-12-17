package io.github.rowena151.endoverhaul.city;

/**
 * A broken tower's top as a rigid body (docs/10): tipped about the edge of its stump by an angle, toward one of the
 * four sides, then dropped straight down onto whatever it came to rest on. Small angles lean a top that still stands
 * on its stump; angles near a right angle lay it down beside the tower. Pure maths, no Minecraft types: the leaned top
 * is drawn backward, each target block asking which block of the upright top lands there, so every chunk writes only
 * its own blocks and needs nothing from its neighbours.
 *
 * <p>Positions are continuous: block (x, y, z) fills [x, x + 1) and so on, its centre at x + 0.5.
 *
 * @param px     the pivot: the stump's edge on the side the top tips toward (x)
 * @param py     the pivot's height: the bottom of the lowest block that moved
 * @param pz     the pivot (z)
 * @param dx     the side it tips toward, a unit step along x or z (-1, 0 or 1)
 * @param dz     as {@code dx}, along z
 * @param angle  how far it tipped from upright, in degrees (90: lying flat)
 * @param drop   how far it fell straight down after tipping (blocks, 0 or less)
 */
public record CityLean(double px, double py, double pz, int dx, int dz, double angle, int drop) {
    public CityLean {
        if (Math.abs(dx) + Math.abs(dz) != 1) throw new IllegalArgumentException("a tower tips toward one side: " + dx + ", " + dz);
    }

    /** Where the centre of upright block (x, y, z) ends up: {x, y, z}, continuous. */
    public double[] forward(int x, int y, int z) {
        double cx = x + 0.5 - px, cy = y + 0.5 - py, cz = z + 0.5 - pz;
        double u = cx * dx + cz * dz, v = -cx * dz + cz * dx; // along the tip, across it
        double a = Math.toRadians(angle), c = Math.cos(a), s = Math.sin(a);
        double u2 = u * c + cy * s, h2 = -u * s + cy * c;
        return new double[] {px + u2 * dx - v * dz, py + h2 + drop, pz + u2 * dz + v * dx};
    }

    /** The upright block whose centre lands nearest the centre of block (x, y, z) once tipped: {x, y, z}. */
    public int[] source(int x, int y, int z) {
        double cx = x + 0.5 - px, cy = y + 0.5 - py - drop, cz = z + 0.5 - pz;
        double u2 = cx * dx + cz * dz, v = -cx * dz + cz * dx;
        double a = Math.toRadians(angle), c = Math.cos(a), s = Math.sin(a);
        double u = u2 * c - cy * s, h = u2 * s + cy * c;
        return new int[] {floor(px + u * dx - v * dz), floor(py + h), floor(pz + u * dz + v * dx)};
    }

    /** The block a continuous position falls in. */
    public static int floor(double v) {
        return (int) Math.floor(v);
    }

    /**
     * A direction pointing one way in the upright top, after tipping: 0 up, 1 down, 2 toward the side it tipped to
     * (the along axis, +), 3 away from it, 4 and 5 across. For {@code angle} under 45 degrees nothing turns; past 45 an
     * upright thing lies along the tip and so on (a block keeps to the nearest of the six directions).
     */
    public int turn(int dir) {
        if (angle < 45 || angle > 135 || dir >= 4) return dir;
        return switch (dir) {
            case 0 -> 2; // up now points along the fall
            case 1 -> 3;
            case 2 -> 1; // what faced the fall now faces down
            case 3 -> 0;
            default -> dir;
        };
    }
}
