package io.github.rowena151.endoverhaul.patchbiome;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Groups of tapering blades grown from one foot (Dec 22), for the open biomes: the Obsidian Wastes' shard fans, a row of
 * blades that all lean the way the land flows, and the Crystal Shelf's crystal clusters, a tall blade with shorter ones
 * splayed round it. Pure (no Minecraft types): the same {@code roll} gives the same blades on any world-gen thread.
 */
public final class BladeFan {
    private BladeFan() {}

    private static final long FLOW_SALT = 0x510E527FADE682D1L;

    /** The way an Obsidian Wastes patch's shards lean at End (x, z), an angle: it turns slowly, over {@code scale} blocks. */
    public static double flow(long seed, int x, int z, int scale) {
        return io.github.rowena151.endoverhaul.ground.GroundMath.noise(seed ^ FLOW_SALT, x, z, scale) * Math.PI * 2;
    }

    /**
     * A row of {@code countMin..countMax} blades set across {@code flow}, all leaning along it by about {@code lean} blocks
     * per block up, the tallest ({@code minH..maxH}) near the middle and the rest falling away to the row's ends.
     */
    public static List<ShardCrown.Blade> row(long roll, double flow, int minH, int maxH, int countMin, int countMax, double lean) {
        SplittableRandom r = new SplittableRandom(roll);
        int n = countMin + r.nextInt(Math.max(1, countMax - countMin + 1));
        int tall = minH + r.nextInt(Math.max(1, maxH - minH + 1));
        double cx = -Math.sin(flow), cz = Math.cos(flow), at = -(n - 1) * 0.5 + (r.nextDouble() - 0.5);
        List<ShardCrown.Blade> out = new ArrayList<>();
        for (int i = 0; i < n; i++, at += 1) {
            double fall = 1 - 0.75 * Math.abs(at) / Math.max(1, n * 0.5 + 0.5);
            int h = Math.max(2, (int) Math.round(tall * Math.min(1, fall * (0.8 + 0.4 * r.nextDouble()))));
            double off = at * 1.9 + (r.nextDouble() - 0.5) * 0.8, along = (r.nextDouble() - 0.5) * 2.2;
            double a = flow + (r.nextDouble() - 0.5) * 0.7, ln = lean * (0.6 + 0.6 * r.nextDouble());
            out.add(new ShardCrown.Blade(cx * off + Math.cos(flow) * along, cz * off + Math.sin(flow) * along, h,
                    Math.cos(a) * ln, Math.sin(a) * ln, 0.8 + 0.07 * h));
        }
        return out;
    }

    /**
     * A cluster: the tallest blade first, nearly upright and {@code minH..maxH} high (tall ones rare), then
     * {@code sideMin..sideMax} more at a third to two thirds of it, leaning out up to {@code lean} per block.
     */
    public static List<ShardCrown.Blade> cluster(long roll, int minH, int maxH, int sideMin, int sideMax, double lean) {
        SplittableRandom r = new SplittableRandom(roll);
        List<ShardCrown.Blade> out = new ArrayList<>();
        double t = r.nextDouble();
        int tall = minH + (int) Math.round(t * t * Math.max(0, maxH - minH));
        double a0 = r.nextDouble() * Math.PI * 2, l0 = lean * 0.3 * r.nextDouble();
        double foot = 0.75 + 0.075 * tall;
        out.add(new ShardCrown.Blade(0, 0, tall, Math.cos(a0) * l0, Math.sin(a0) * l0, foot));
        int n = sideMin + r.nextInt(Math.max(1, sideMax - sideMin + 1));
        for (int i = 0; i < n; i++) {
            double a = a0 + Math.PI + (i - (n - 1) * 0.5) * Math.PI * 2 / (n + 0.6) + (r.nextDouble() - 0.5) * 0.5;
            double off = foot * (0.7 + 0.4 * r.nextDouble()), ln = lean * (0.5 + 0.5 * r.nextDouble());
            int h = Math.max(2, (int) Math.round(tall * (0.33 + 0.33 * r.nextDouble())));
            out.add(new ShardCrown.Blade(Math.cos(a) * off, Math.sin(a) * off, h, Math.cos(a) * ln, Math.sin(a) * ln, 0.65 + 0.07 * h));
        }
        return out;
    }

    /** Farthest any block of these blades lies from their middle, sideways. */
    public static double reach(List<ShardCrown.Blade> blades) {
        double m = 0;
        for (ShardCrown.Blade b : blades)
            for (int k = 0; k <= b.height(); k++) m = Math.max(m, Math.hypot(b.x(k), b.z(k)) + b.halfWidth(k) + 1);
        return m;
    }

    /** Blocks a blade's foot is rooted into the ground, and so how far below the fan's own ground a blade may still find some. */
    public static final int ROOT = 4;

    /** Whether a blade of a fan on the ground block (x, y, z) has ground of its own: past an island's rim it would hang in the air. */
    public static boolean grounded(ShardCrown.Blade b, int x, int y, int z, Put solid) {
        int px = (int) Math.floor(x + 0.5 + b.x(0)), pz = (int) Math.floor(z + 0.5 + b.z(0));
        for (int k = 0; k <= ROOT; k++) if (solid.at(px, y - k, pz)) return true;
        return false;
    }

    /** Where a drawn blade's blocks go; answers whether the block was set. */
    @FunctionalInterface
    public interface Put {
        boolean at(int x, int y, int z);
    }

    /**
     * Draws a blade whose crown's middle column is (x, z) on ground whose top block is {@code y}, rooted {@code root}
     * blocks down: every block of it joined face to face, however it leans. Its tip block is (tip[0], y + 1 + height,
     * tip[1]). Returns whether anything was set.
     */
    public static boolean draw(ShardCrown.Blade b, int x, int y, int z, int root, int[] tip, Put put) {
        boolean placed = false;
        int lastX = Integer.MIN_VALUE, lastZ = 0;
        for (int k = -root; k <= b.height(); k++) {
            double bx = x + 0.5 + b.x(Math.max(k, 0)), bz = z + 0.5 + b.z(Math.max(k, 0)), w = b.halfWidth(Math.max(k, 0));
            int px = (int) Math.floor(bx), pz = (int) Math.floor(bz);
            // where the lean steps over, fill under the new column so the blade stays joined face to face
            if (lastX != Integer.MIN_VALUE && (px != lastX || pz != lastZ)) {
                placed |= put.at(px, y + k, pz);
                placed |= put.at(px, y + k, lastZ);
            }
            lastX = px;
            lastZ = pz;
            int reach = (int) Math.ceil(w) + 1;
            for (int dx = -reach; dx <= reach; dx++)
                for (int dz = -reach; dz <= reach; dz++) {
                    double cx = px + dx + 0.5 - bx, cz = pz + dz + 0.5 - bz;
                    if ((dx != 0 || dz != 0) && cx * cx + cz * cz > w * w) continue;
                    placed |= put.at(px + dx, y + 1 + k, pz + dz);
                }
            tip[0] = px;
            tip[1] = pz;
        }
        return placed;
    }
}
