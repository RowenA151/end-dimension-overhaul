package io.github.rowena151.endoverhaul.domain;

import java.util.List;

/**
 * The shape and light of one storm cloud, pure (no Minecraft types). A cloud starts as a few soft bodies ({@link Body}, from
 * {@link BreathDeck}'s puffs and sheets). They run together into one billowing mass, its surface roughened by noise, and that
 * mass is built from many small boxes of nearly one size, each set a little off its place in the grid. Only the skin is kept:
 * what lies deep inside is never seen. The boxes are see-through and overlap, so a cloud is solid where it is thick and shows
 * its single blocks where it thins out (the look Rowen likes in the Better Clouds mod, 2026-12-24; none of its code is here).
 *
 * <p>The light is worked out here too, once per cloud: each box by how much cloud lies between it and the End's pale light
 * (from the south-east and above, as {@code client/EndLight}) and by whether it stands on a crest or lies in a fold, so heaps shade each other and neighbours never differ at random.
 */
public final class CloudForm {
    private CloudForm() {}

    /** One soft body: its middle, its half-width, its half-height and how dense it is (0..1). */
    public record Body(double x, double y, double z, double wide, double tall, double density) {}

    /**
     * Floats a box takes in {@link #build}'s answer: x, y, z, half-width, half-height, how solid the cloud is there (0..1), its light (0..1), a number (0..1) for its churn and
     * another that changes only slowly across the cloud, for its hue, and the way out of the cloud there (x, y, z).
     */
    public static final int F = 12;

    /** Width of the finest boxes' grid, blocks, and a grid's height as a share of its width. */
    public static final double STEP = 6.0, FLAT = 0.66;
    /** How many times wider the grid is at each level of detail, finest first. */
    private static final double[] LEVELS = {1.0, 1.6, 2.6, 4.2, 7.0};
    public static final int DETAILS = LEVELS.length;

    /** The mass stands where the bodies' summed density passes this. */
    private static final double SKIN = 0.30;
    /** Blocks round a point that tell whether it stands on a crest or lies in a fold. */
    private static final double ROUND = 22;
    /** The way to the light: south-east and up. */
    private static final double LX = 0.45, LY = 0.77, LZ = 0.45;

    /** A storm cell's bodies: its puffs and the sheets that join it to its neighbours. {@code tall} times as tall. */
    public static List<Body> cell(long shape, double grow, double strength, double towerShare, double x, double y, double z, double tall, List<Body> out) {
        for (BreathDeck.Puff p : BreathDeck.puffs(shape, grow, strength, towerShare)) {
            double st = Math.sqrt(Math.max(0.2, p.stretch()));
            // (A soft body looks smaller than its reach, so it reaches a little farther than the puff it stands for.)
            out.add(new Body(x + p.x(), (y + p.y()) * tall, z + p.z(), p.r() * st * 1.35, p.r() / st * 1.2 * tall, p.core() ? 0.85 : 0.5));
        }
        for (BreathDeck.Sheet s : BreathDeck.sheets(shape, grow, strength))
            out.add(new Body(x + s.x(), (y + s.y() - 5) * tall, z + s.z(), s.half() * 1.25, 9 * tall, 0.7 * s.density()));
        return out;
    }

    /** The boxes of the mass that {@code bodies} make, {@link #F} floats each, at {@code detail} (0 finest .. {@link #DETAILS} - 1); {@code step} is the finest grid's width. */
    public static float[] build(List<Body> bodies, long seed, int detail, double step) {
        return build(bodies, seed, step * LEVELS[Math.max(0, Math.min(DETAILS - 1, detail))], null);
    }

    /** Grid points round a {@link Tile} that its boxes' light still reads. */
    private static final int ROUND_TILE = 7;

    /** One square of a cloud too wide to build in one go: the grid points from {@code i} and {@code k}, {@code size} each way. Side by side the squares meet without a seam. */
    public record Tile(int i, int k, int size) {}

    /** The boxes of the mass that {@code bodies} make on a grid {@code s} wide, all of it or only a {@code tile}. */
    static float[] build(List<Body> bodies, long seed, double s, @javax.annotation.Nullable Tile tile) {
        double v = s * FLAT;
        double x0 = 1e9, y0 = 1e9, z0 = 1e9, x1 = -1e9, y1 = -1e9, z1 = -1e9;
        for (Body b : bodies) {
            x0 = Math.min(x0, b.x() - b.wide());
            x1 = Math.max(x1, b.x() + b.wide());
            y0 = Math.min(y0, b.y() - b.tall());
            y1 = Math.max(y1, b.y() + b.tall());
            z0 = Math.min(z0, b.z() - b.wide());
            z1 = Math.max(z1, b.z() + b.wide());
        }
        if (bodies.isEmpty() || x1 <= x0) return new float[0];
        // The grid sits on whole steps of the cloud's own frame, with an empty rim, so a box stays put as the cloud grows.
        int gx = (int) Math.floor(x0 / s) - 1, gy = (int) Math.floor(y0 / v) - 1, gz = (int) Math.floor(z0 / s) - 1;
        int nx = (int) Math.ceil(x1 / s) + 2 - gx, ny = (int) Math.ceil(y1 / v) + 2 - gy, nz = (int) Math.ceil(z1 / s) + 2 - gz;
        if (tile != null) {
            int ax = Math.max(gx, tile.i() - ROUND_TILE), az = Math.max(gz, tile.k() - ROUND_TILE);
            nx = Math.min(gx + nx, tile.i() + tile.size() + ROUND_TILE) - ax;
            nz = Math.min(gz + nz, tile.k() + tile.size() + ROUND_TILE) - az;
            gx = ax;
            gz = az;
            if (nx < 3 || nz < 3) return new float[0];
        }
        if ((long) nx * ny * nz > 4_000_000L) return new float[0];
        float[] sum = new float[nx * ny * nz];
        for (Body b : bodies) {
            // A body smaller than the grid would fall between its points: it is then as wide as they stand apart.
            double w = Math.max(b.wide(), s * 0.8), h = Math.max(b.tall(), v * 0.8);
            int i0 = Math.max(0, (int) Math.ceil((b.x() - w) / s) - gx), i1 = Math.min(nx - 1, (int) Math.floor((b.x() + w) / s) - gx);
            int j0 = Math.max(0, (int) Math.ceil((b.y() - h) / v) - gy), j1 = Math.min(ny - 1, (int) Math.floor((b.y() + h) / v) - gy);
            int k0 = Math.max(0, (int) Math.ceil((b.z() - w) / s) - gz), k1 = Math.min(nz - 1, (int) Math.floor((b.z() + w) / s) - gz);
            for (int j = j0; j <= j1; j++) {
                double dy = ((j + gy) * v - b.y()) / h, qy = dy * dy;
                for (int k = k0; k <= k1; k++) {
                    double dz = ((k + gz) * s - b.z()) / w, qz = qy + dz * dz;
                    if (qz >= 1) continue;
                    int row = (j * nz + k) * nx;
                    for (int i = i0; i <= i1; i++) {
                        double dx = ((i + gx) * s - b.x()) / w, q = qz + dx * dx;
                        if (q < 1) sum[row + i] += (float) (b.density() * (1 - q) * (1 - q));
                    }
                }
            }
        }
        // How far each point is inside the mass (above 0), billows and all.
        float[] in = new float[sum.length];
        for (int j = 0, at = 0; j < ny; j++)
            for (int k = 0; k < nz; k++)
                for (int i = 0; i < nx; i++, at++) {
                    if (sum[at] <= 0.02F) {
                        in[at] = -1;
                        continue;
                    }
                    double x = (i + gx) * s, y = (j + gy) * v, z = (k + gz) * s;
                    double rough = 0.66 * noise(seed, x / 32, y / 22, z / 32) + 0.34 * noise(seed + 7, x / 14, y / 11, z / 14);
                    in[at] = (float) (sum[at] * (1 + 0.9 * rough) - SKIN);
                }
        // How much of the space round a point is cloud, from a table of sums: half of it on a flat side, less on a crest, more in a fold.
        int px = nx + 1, pz = nz + 1;
        int[] table = new int[px * pz * (ny + 1)];
        for (int j = 0, at = 0; j < ny; j++)
            for (int k = 0; k < nz; k++) {
                int row = 0;
                for (int i = 0; i < nx; i++, at++) {
                    if (in[at] > 0) row++;
                    int t = ((j + 1) * pz + k + 1) * px + i + 1;
                    table[t] = row + table[t - px] + table[t - px * pz] - table[t - px * pz - px];
                }
            }
        int wideR = Math.max(1, (int) Math.round(ROUND / s)), tallR = Math.max(1, (int) Math.round(ROUND / v));
        int max = 256, n = 0;
        float[] out = new float[max * F];
        for (int j = 1, layer = nx * nz; j < ny - 1; j++)
            for (int k = 1; k < nz - 1; k++)
                for (int i = 1; i < nx - 1; i++) {
                    int at = (j * nz + k) * nx + i;
                    if (in[at] <= 0) continue;
                    if (tile != null && (i + gx < tile.i() || i + gx >= tile.i() + tile.size() || k + gz < tile.k() || k + gz >= tile.k() + tile.size())) continue;
                    if (in[at - 1] > 0 && in[at + 1] > 0 && in[at - nx] > 0 && in[at + nx] > 0 && in[at - layer] > 0 && in[at + layer] > 0) continue;
                    int solid = 0;
                    for (int b = -1; b <= 1; b++)
                        for (int c = -1; c <= 1; c++)
                            for (int a = -1; a <= 1; a++) if (in[at + b * layer + c * nx + a] > 0) solid++;
                    double shade = 0;
                    for (int m = 1; m <= 6; m++) {
                        // Toward the light in steps of one finest box and more, so every level of detail is lit alike.
                        double far = 5.0 * m + 1.5 * m * m;
                        int a = i + (int) Math.round(LX * far / s), b = j + (int) Math.round(LY * far / v), c = k + (int) Math.round(LZ * far / s);
                        if (a >= nx || b >= ny || c >= nz) break;
                        if (a == i && b == j && c == k) continue;
                        shade += Math.max(0, Math.min(1, in[(b * nz + c) * nx + a] / 0.25)) * (5.0 + 3.0 * m);
                    }
                    int ia = Math.max(0, i - wideR), ib = Math.min(nx, i + wideR + 1), ja = Math.max(0, j - tallR), jb = Math.min(ny, j + tallR + 1), ka = Math.max(0, k - wideR),
                            kb = Math.min(nz, k + wideR + 1);
                    int filled = 0;
                    for (int c = 0; c < 8; c++)
                        filled += ((c & 1) + (c >> 1 & 1) + (c >> 2) & 1) == 1 ? table[((((c & 1) != 0 ? jb : ja) * pz + ((c & 2) != 0 ? kb : ka)) * px) + (c > 3 ? ib : ia)]
                                : -table[((((c & 1) != 0 ? jb : ja) * pz + ((c & 2) != 0 ? kb : ka)) * px) + (c > 3 ? ib : ia)];
                    double open = Math.max(0, Math.min(1, (0.72 - filled / (double) ((2 * wideR + 1) * (2 * wideR + 1) * (2 * tallR + 1))) / 0.47));
                    double ox = Math.max(-1, in[at - 1]) - Math.max(-1, in[at + 1]), oy = Math.max(-1, in[at - layer]) - Math.max(-1, in[at + layer]), oz = Math.max(-1, in[at - nx]) - Math.max(-1, in[at + nx]);
                    double len = Math.max(1.0E-6, Math.sqrt(ox * ox + oy * oy + oz * oz));
                    if (n == max) out = java.util.Arrays.copyOf(out, (max *= 2) * F);
                    long id = BreathDeck.mix(BreathDeck.mix(seed, i + gx), BreathDeck.mix(j + gy, k + gz));
                    double thick = Math.min(1, solid / 18.0), size = s * (0.68 + 0.16 * BreathDeck.unit(id, 1)) * (0.7 + 0.3 * Math.min(1, in[at] / 0.12));
                    int o = n++ * F;
                    out[o] = (float) ((i + gx + 0.5 * (BreathDeck.unit(id, 2) - 0.5)) * s);
                    out[o + 1] = (float) ((j + gy + 0.6 * (BreathDeck.unit(id, 3) - 0.5)) * v);
                    out[o + 2] = (float) ((k + gz + 0.5 * (BreathDeck.unit(id, 4) - 0.5)) * s);
                    out[o + 3] = (float) size;
                    out[o + 4] = (float) (size * FLAT);
                    out[o + 5] = (float) thick;
                    out[o + 6] = (float) (Math.exp(-shade / 26.0) * (0.2 + 0.8 * open));
                    out[o + 7] = (float) BreathDeck.unit(id, 5);
                    out[o + 8] = (float) (0.5 + 0.5 * noise(seed + 13, (i + gx) * s / 60, (j + gy) * v / 60, (k + gz) * s / 60));
                    out[o + 9] = (float) (ox / len);
                    out[o + 10] = (float) (oy / len);
                    out[o + 11] = (float) (oz / len);
                }
        return java.util.Arrays.copyOf(out, n * F);
    }

    /** Smooth between the corners of a grid of ones: -1 .. 1. */
    static double noise(long seed, double x, double y, double z) {
        long i = (long) Math.floor(x), j = (long) Math.floor(y), k = (long) Math.floor(z);
        double u = ease(x - i), v = ease(y - j), w = ease(z - k);
        double low = lerp(w, lerp(u, corner(seed, i, j, k), corner(seed, i + 1, j, k)), lerp(u, corner(seed, i, j, k + 1), corner(seed, i + 1, j, k + 1)));
        double high = lerp(w, lerp(u, corner(seed, i, j + 1, k), corner(seed, i + 1, j + 1, k)), lerp(u, corner(seed, i, j + 1, k + 1), corner(seed, i + 1, j + 1, k + 1)));
        return lerp(v, low, high) * 2 - 1;
    }

    private static double corner(long seed, long i, long j, long k) {
        long h = seed + i * 0x9E3779B97F4A7C15L + j * 0xC2B2AE3D27D4EB4FL + k * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
    }

    private static double ease(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }
}
