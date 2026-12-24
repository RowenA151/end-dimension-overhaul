package io.github.rowena151.endoverhaul.terrain;

import io.github.rowena151.endoverhaul.under.CaveShapes;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Where the tear sea's amethyst grows and how one stand of it is shaped: beds with bare black sea between them, tall stands in a
 * bed's middle and low ones toward its edge. A stand is one great crystal, leaning a little, with smaller ones leaning out from the same foot.
 * Pure maths, no Minecraft types, thread safe.
 */
public final class CrystalReef {
    private final Simplex beds;
    private final double scale, share;

    public CrystalReef(long seed, double scale, double share) {
        beds = new Simplex(seed ^ 0x5245454653454121L);
        this.scale = scale;
        this.share = share;
    }

    /** How deep in a bed column (x, z) lies: 0 outside, up to 1 in the middle. */
    public double depth(double x, double z) {
        // the edge that leaves this share inside, fitted to the noise (CrystalReefTest measures it)
        double n = beds.noise(x / scale, z / scale) * 0.85 + beds.noise(x / scale * 2.7 + 40, z / scale * 2.7) * 0.15, edge = 0.626 - 1.25 * share;
        return n <= edge ? 0 : Math.min(1, (n - edge) / (0.85 - edge));
    }

    /**
     * The crystals of a stand with its foot at (x, y, z), the great one first: {@code tall} blocks from foot to tip, {@code thick} in
     * radius, {@code others} smaller ones round it that lean out by up to {@code spread} radians and reach at most {@code reach} blocks sideways.
     */
    public static List<CaveShapes.Crystal> stand(double x, double y, double z, double tall, double thick, int others, double spread, double reach, RandomGenerator r) {
        List<CaveShapes.Crystal> out = new ArrayList<>();
        double from = r.nextDouble() * Math.PI * 2;
        out.add(crystal(x, y, z, from, 0.08 + 0.24 * r.nextDouble(), tall, thick, reach, r.nextDouble()));
        for (int i = 0; i < others; i++) {
            // spread round the foot, never two in one direction; the more one leans the shorter it is
            double a = from + Math.PI + (i - (others - 1) / 2.0) * Math.PI * 2 / (others + 0.6) + (r.nextDouble() - 0.5) * 0.5, lean = spread * (0.45 + 0.55 * r.nextDouble());
            double len = tall * (0.92 - 0.45 * lean / spread) * (0.7 + 0.3 * r.nextDouble()), w = Math.max(0.6, thick * (0.45 + 0.3 * r.nextDouble()));
            out.add(crystal(x + Math.cos(a) * thick * 0.6, y, z + Math.sin(a) * thick * 0.6, a, lean, len, w, reach, r.nextDouble()));
        }
        return out;
    }

    private static CaveShapes.Crystal crystal(double x, double y, double z, double way, double lean, double length, double radius, double reach, double spin) {
        double out = Math.sin(lean), len = out * length > reach ? reach / out : length;
        return new CaveShapes.Crystal(x, y, z, Math.cos(way) * out, Math.cos(lean), Math.sin(way) * out, len, radius, spin * Math.PI);
    }
}
