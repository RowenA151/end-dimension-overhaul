package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import io.github.rowena151.endoverhaul.terrain.Ribbons;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * Previews of the V1-J terrain for tuning: TERRAIN_PREVIEW=/tmp/dir ./gradlew test --tests "*TerrainPreviewTest"
 * writes ribbons.png (top-down over a Ribbon region, shaded by crown height), tall.png (top-down height of the land
 * round the spawn cluster's domain edge, lifted islands brighter) and side.png (a vertical slice through it).
 * TERRAIN_SEED picks the seed. Skips otherwise.
 */
class TerrainPreviewTest {
    @Test
    void preview() throws Exception {
        String dir = System.getenv("TERRAIN_PREVIEW");
        if (dir == null) return;
        long seed = Long.parseLong(System.getenv().getOrDefault("TERRAIN_SEED", "20261214"));
        new File(dir).mkdirs();
        ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
        int e = l.settings().endScale();
        Ribbons rb = Ribbons.of(seed, Ribbons.Settings.DEFAULT);
        // a Ribbon region: walk from the spawn cluster toward its neighbour
        Cluster c0 = l.cluster(0, 0), c1 = l.cluster(1, 0);
        int rx = 0, rz = 0;
        boolean found = false;
        for (int k = 0; k <= 400 && !found; k++) {
            double t = k / 400.0;
            for (int side = -6; side <= 6 && !found; side++) {
                int x = (int) ((c0.centerX() + (c1.centerX() - c0.centerX()) * t) * e), z = (int) ((c0.centerZ() + (c1.centerZ() - c0.centerZ()) * t) * e) + side * 1500;
                double past = EndZones.pastAnyEdge(l, x / (double) e, z / (double) e);
                if (rb.region(x, z, past) >= 1) {
                    rx = x;
                    rz = z;
                    found = true;
                }
            }
        }
        System.out.println("ribbon region at " + rx + "," + rz + " found " + found);
        int half = 1000, n = 1000, step = half * 2 / n;
        BufferedImage img = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
        Ribbons.Column col = new Ribbons.Column();
        int strips = 0, biome = 0;
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                int x = rx - half + i * step, z = rz - half + j * step;
                double past = EndZones.pastAnyEdge(l, x / (double) e, z / (double) e);
                rb.column(x, z, past, col);
                int rgb = 0x120A1C;
                if (col.nearest < Ribbons.Settings.DEFAULT.biomeMargin()) rgb = 0x2A1E3A;
                if (col.layers > 0) {
                    double top = col.maxY();
                    int g = (int) Math.max(60, Math.min(255, 120 + (top - 66) * 4));
                    rgb = col.layers > 1 ? (g << 16) | (g / 2 << 8) | g : (g << 16) | (g << 8) | (int) (g * 0.7);
                    strips++;
                }
                if (col.nearest < Ribbons.Settings.DEFAULT.biomeMargin()) biome++;
                if (ClusterIslandsDensity.height(l, x, z) > 0) rgb = 0x606060;
                img.setRGB(i, j, rgb);
            }
        ImageIO.write(img, "png", new File(dir, "ribbons.png"));
        if (System.getenv("RIBBON_AT") != null) {
            String[] q = System.getenv("RIBBON_AT").split(",");
            int qx = Integer.parseInt(q[0]), qz = Integer.parseInt(q[1]);
            BufferedImage zoom = new BufferedImage(512, 512, BufferedImage.TYPE_INT_RGB);
            for (int i = 0; i < 128; i++)
                for (int j = 0; j < 128; j++) {
                    int x = qx - 64 + i, z = qz - 64 + j;
                    rb.column(x, z, EndZones.pastAnyEdge(l, x / (double) e, z / (double) e), col);
                    int rgb = 0x120A1C;
                    if (col.layers > 0) {
                        int g = (int) Math.max(0, Math.min(255, (col.minY() - 40) * 8));
                        int t = (int) Math.max(0, Math.min(255, (col.maxY() - 50) * 8));
                        rgb = (t << 16) | (g << 8) | 80;
                    }
                    for (int a = 0; a < 4; a++) for (int b = 0; b < 4; b++) zoom.setRGB(i * 4 + a, j * 4 + b, rgb);
                }
            ImageIO.write(zoom, "png", new File(dir, "ribbon-zoom.png"));
        }
        System.out.println("ribbon share " + strips / (double) (n * n) + " biome share " + biome / (double) (n * n));

        // tall terrain: a patch of the domain's outer land, top-down by top height
        TallTerrain.Settings ts = TallTerrain.Settings.DEFAULT;
        TallTerrain tt = TallTerrain.of(seed, ts);
        int tx = c0.centerX() * e + 4000, tz = c0.centerZ() * e + 1500;
        if (System.getenv("TALL_AT") != null) {
            String[] p = System.getenv("TALL_AT").split(",");
            tx = Integer.parseInt(p[0]);
            tz = Integer.parseInt(p[1]);
        }
        int th = 600, tn = 600, ts1 = th * 2 / tn;
        BufferedImage top = new BufferedImage(tn, tn, BufferedImage.TYPE_INT_RGB);
        TallTerrain.Column tc = new TallTerrain.Column();
        int lifted = 0, land = 0, keeled = 0, bestY = 0, bestZ = tz;
        for (int i = 0; i < tn; i++)
            for (int j = 0; j < tn; j++) {
                int x = tx - th + i * ts1, z = tz - th + j * ts1;
                double f = ClusterIslandsDensity.height(l, x, z);
                int rgb = 0x120A1C;
                if (f > 0) {
                    land++;
                    double m = TallTerrainDensity.maskAt(l, ts, x, z);
                    tt.column(x, z, f, TallTerrainDensity.radiusAt(l, x, z), m, tc);
                    double y = TallTerrain.vanillaTop(Math.min(80, f));
                    for (int yy = 124; yy > y; yy--)
                        if (tt.density(tc, yy) > 0) {
                            y = yy;
                            lifted++;
                            if (yy > bestY) {
                                bestY = yy;
                                bestZ = z;
                            }
                            break;
                        }
                    if (tc.keelTop > tc.keelBottom) keeled++;
                    int g = (int) Math.max(40, Math.min(255, 90 + (y - 60) * 5));
                    rgb = (g << 16) | (g << 8) | (int) (g * 0.75);
                    if (m <= 0) rgb = (g / 2 << 16) | (g / 2 << 8) | g;
                }
                top.setRGB(i, j, rgb);
            }
        ImageIO.write(top, "png", new File(dir, "tall.png"));
        System.out.println("tall at " + tx + "," + tz + ": land " + land + " lifted " + lifted + " keeled " + keeled);

        // side: a vertical slice west-east through the middle of that patch, y -48..127
        int sw = 1200, sh = 176;
        System.out.println("side slice at z " + bestZ + " (top " + bestY + ")");
        BufferedImage side = new BufferedImage(sw, sh * 2, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < sw; i++) {
            int x = tx - sw / 2 + i, z = System.getenv("SIDE_Z") != null ? Integer.parseInt(System.getenv("SIDE_Z")) : bestZ;
            double f = ClusterIslandsDensity.height(l, x, z);
            double m = f > 0 ? TallTerrainDensity.maskAt(l, ts, x, z) : 0;
            tt.column(x, z, f, TallTerrainDensity.radiusAt(l, x, z), m, tc);
            double vt = TallTerrain.vanillaTop(Math.min(80, f)), vb = TallTerrain.vanillaBottom(f);
            for (int y = -48; y < 128; y++) {
                int rgb = 0x120A1C;
                if (f > 0 && y >= vb && y <= vt) rgb = 0xA8A27A;
                else if (tt.density(tc, y) > 0) rgb = 0xE8E4B0;
                for (int q = 0; q < 2; q++) side.setRGB(i, (127 - y) * 2 + q, rgb);
            }
        }
        ImageIO.write(side, "png", new File(dir, "side.png"));
    }
}
