package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.TerrainShapeConfig;
import io.github.rowena151.endoverhaul.gametest.VerticalTerrainSmoke;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity;
import java.util.List;
import net.minecraft.server.MinecraftServer;

/**
 * Tour stops for V1-J (scripts/tour.sh v1j): the Ribbons from afar and close, a lifted island's cliffs and keel, a
 * stacked island and an arch, each found from the seed by the same maths world gen uses.
 */
final class TerrainTour {
    private TerrainTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    private static String tp(double x, double y, double z, double fx, double fy, double fz) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + fx + " " + fy + " " + fz;
    }

    /** A unit direction from (x, z) whose spot {@code dist} out, and the way there past the island's edge, holds no island. */
    private static double[] openSide(ClusterLattice l, int x, int z, int dist) {
        double[] best = {1, 0};
        int bestClear = -1;
        for (int a = 0; a < 16; a++) {
            double dx = Math.cos(a * Math.PI / 8), dz = Math.sin(a * Math.PI / 8);
            int clear = 0;
            for (int k = dist / 2; k <= dist + 10; k += 5)
                if (io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, (int) (x + dx * k), (int) (z + dz * k)) <= -20) clear++;
            if (clear > bestClear) {
                bestClear = clear;
                best = new double[] {dx, dz};
            }
        }
        return best;
    }

    /**
     * Up to four views of loose rubble lumps near the strip spot (x, z): each {lumpX, lumpY, lumpZ, camX, camY, camZ},
     * the camera a dozen blocks off on a side with no ribbon rock in the way, by turns a little above and below the lump.
     */
    private static List<double[]> rubbleViews(ClusterLattice l, int x, int z) {
        List<double[]> out = new java.util.ArrayList<>();
        io.github.rowena151.endoverhaul.terrain.Ribbons.Column c = new io.github.rowena151.endoverhaul.terrain.Ribbons.Column();
        for (int rad = 0; rad < 160 && out.size() < 4; rad += 3)
            for (int a = 0; a < 48 && out.size() < 4; a++) {
                int px = x + (int) (Math.cos(a * Math.PI / 24) * rad), pz = z + (int) (Math.sin(a * Math.PI / 24) * rad);
                TallTerrainDensity.ribbonColumn(l, px, pz, c);
                int k = -1;
                for (int i = 0; i < c.layers; i++) if (c.loose[i] && c.inside[i] > 1.5 && (k < 0 || c.inside[i] > c.inside[k])) k = i;
                if (k < 0 || c.strips() > 0) continue;
                boolean near = false;
                for (double[] o : out) near |= Math.hypot(o[0] - px, o[2] - pz) < 30;
                if (near) continue;
                double ly = (c.top[k] + c.bottom[k]) / 2;
                // a side whose line of sight holds no ribbon rock
                for (int d = 0; d < 16; d++) {
                    double dx = Math.cos(d * Math.PI / 8), dz = Math.sin(d * Math.PI / 8);
                    boolean clear = true;
                    for (int s = 6; s <= 14 && clear; s++) {
                        TallTerrainDensity.ribbonColumn(l, (int) Math.floor(px + dx * s), (int) Math.floor(pz + dz * s), c);
                        clear = c.layers == 0;
                    }
                    if (!clear) continue;
                    // alternately from a little above (its top) and from below (its tapered underside)
                    out.add(new double[] {px + 0.5, ly, pz + 0.5, px + 0.5 + dx * 13, ly + (out.size() % 2 == 0 ? 4 : -2), pz + 0.5 + dz * 13});
                    break;
                }
            }
        return out;
    }

    static void stops(MinecraftServer server, VisualPassTour.Sink sink) {
        ClusterLattice l = EndLattice.get(server);
        String[] setup = {"gamemode spectator @s", "time set 6000", "effect give @s minecraft:night_vision infinite 0 true"};
        int[] r = VerticalTerrainSmoke.ribbonSpot(l);
        if (r != null) {
            int x = r[0], z = r[1], y = r[2];
            sink.add("v1j-ribbons-arrive", List.of(setup[0], setup[1], setup[2], tp(x - 90.5, y + 45, z - 90.5, x, y, z)), 300, null);
            sink.add("v1j-ribbons-wide", List.of(tp(x - 90.5, y + 45, z - 90.5, x, y, z)), 100, null);
            sink.add("v1j-ribbons-low", List.of(tp(x - 90.5, y + 12, z + 40.5, x, y - 4, z)), 200, null);
            sink.add("v1j-ribbons-close", List.of(tp(x - 22.5, y + 9, z - 18.5, x, y, z)), 120, null);
            // straight over the strip (its edges and crown from above) and level with it from the side (its edge profile)
            sink.add("v1j-ribbons-top", List.of(tp(x - 3.5, y + 26, z - 3.5, x, y, z)), 120, null);
            sink.add("v1j-ribbons-side", List.of(tp(x - 26.5, y + 2, z + 0.5, x, y, z)), 120, null);
            sink.add("v1j-ribbons-under", List.of(tp(x - 40.5, y - 22, z - 30.5, x, y - 4, z)), 120, null);
            sink.add("v1j-ribbons-dark", List.of("effect clear @s minecraft:night_vision", tp(x - 90.5, y + 45, z - 90.5, x, y, z)), 120, null);
            // the loose rubble off the strip's edge, close up: the first few lumps found round the strip spot
            List<double[]> rubble = rubbleViews(l, x, z);
            for (int k = 0; k < rubble.size(); k++) {
                double[] v = rubble.get(k);
                sink.add("v1j-ribbons-rubble" + k, List.of(setup[2], tp(v[3], v[4], v[5], v[0], v[1], v[2])), 120, null);
            }
        }
        int[] t = VerticalTerrainSmoke.liftedSpot(l, 22);
        if (t != null) {
            int x = t[0], z = t[1], y = t[2];
            double[] d = openSide(l, x, z, 110);
            sink.add("v1j-tall-arrive", List.of(setup[0], setup[1], setup[2], tp(x + d[0] * 110, y - 6, z + d[1] * 110, x, y - 20, z)), 300, null);
            sink.add("v1j-tall-side", List.of(tp(x + d[0] * 110, y - 6, z + d[1] * 110, x, y - 20, z)), 100, null);
            sink.add("v1j-tall-high", List.of(tp(x + d[0] * 100 + d[1] * 40, y + 45, z + d[1] * 100 - d[0] * 40, x, y - 10, z)), 160, null);
            sink.add("v1j-tall-keel", List.of(tp(x + d[0] * 90, -5, z + d[1] * 90, x, 25, z)), 160, null);
            sink.add("v1j-tall-dark", List.of("effect clear @s minecraft:night_vision", tp(x + d[0] * 110, y - 6, z + d[1] * 110, x, y - 20, z)), 120, null);
        }
        // the nearest stacked island and arch to the spawn Eyrie, cell by cell outward
        TallTerrain.Settings ts = TerrainShapeConfig.tallTerrain();
        int e = l.settings().endScale(), cell = TerrainShapeConfig.features().cell();
        Cluster c = l.cluster(0, 0);
        int ci0 = Math.floorDiv(c.centerX() * e, cell), cj0 = Math.floorDiv(c.centerZ() * e, cell);
        TallTerrain.Floater fl = null;
        TallTerrain.Arch ar = null;
        for (int ring = 1; ring < 60 && (fl == null || ar == null); ring++)
            for (int a = -ring; a <= ring; a++)
                for (int b = -ring; b <= ring; b++) {
                    if (Math.max(Math.abs(a), Math.abs(b)) != ring) continue;
                    Object o = TallTerrainDensity.cell(l, ts, ci0 + a, cj0 + b, cell);
                    if (o instanceof TallTerrain.Floater f && fl == null) fl = f;
                    if (o instanceof TallTerrain.Arch q && ar == null) ar = q;
                }
        if (fl != null) {
            sink.add("v1j-stacked-arrive", List.of(setup[0], setup[1], setup[2], tp(fl.x() - 70.5, fl.y() - 4, fl.z() - 50.5, fl.x(), fl.y() - 12, fl.z())), 300, null);
            sink.add("v1j-stacked", List.of(tp(fl.x() - 70.5, fl.y() - 4, fl.z() - 50.5, fl.x(), fl.y() - 12, fl.z())), 100, null);
            sink.add("v1j-stacked-above", List.of(tp(fl.x() + 50.5, fl.y() + 30, fl.z() + 40.5, fl.x(), fl.y() - 15, fl.z())), 120, null);
        }
        if (ar != null) {
            double px = -Math.sin(ar.angle()), pz = Math.cos(ar.angle()); // across the span
            double cy = ar.base() + ar.rise() * 0.6;
            sink.add("v1j-arch-arrive", List.of(setup[0], setup[1], setup[2], tp(ar.x() + px * 60.5, cy, ar.z() + pz * 60.5, ar.x(), cy, ar.z())), 300, null);
            sink.add("v1j-arch", List.of(tp(ar.x() + px * 60.5, cy, ar.z() + pz * 60.5, ar.x(), cy, ar.z())), 100, null);
            sink.add("v1j-arch-oblique", List.of(tp(ar.x() + px * 40.5 + 30, cy + 15, ar.z() + pz * 40.5 + 30, ar.x(), cy, ar.z())), 120, null);
        }
    }
}
