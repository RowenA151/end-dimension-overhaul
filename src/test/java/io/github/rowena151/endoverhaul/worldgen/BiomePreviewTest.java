package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * Top-down PNG of the biome layer round the spawn cluster, for tuning (V1-D): BIOME_PREVIEW=/tmp/x.png
 * [BIOME_HALF=End blocks] ./gradlew test --tests "*BiomePreviewTest". Skips otherwise. Land bright, void dim; white dots are nests.
 */
class BiomePreviewTest {
    @Test
    void preview() throws Exception {
        String out = System.getenv("BIOME_PREVIEW");
        if (out == null) return;
        long seed = Long.parseLong(System.getenv().getOrDefault("BIOME_SEED", "20261214"));
        ClusterLattice l = new ClusterLattice(seed, LatticeSettings.DEFAULT);
        String at = System.getenv("BIOME_AT"); // "x,z": print what the rules say there
        if (at != null) {
            String[] xz = at.split(",");
            int x = Integer.parseInt(xz[0].trim()), z = Integer.parseInt(xz[1].trim());
            System.out.println("BIOME at " + x + "," + z + ": " + EndZones.zone(l, x, z, EndZones.Rules.DEFAULT, (a, b, r) -> FirstSites.nearest(l, a, b, r))
                    + " depth " + EndZones.groveDepth(l, x, z, EndZones.Rules.DEFAULT, EndZones.Sites.NONE) + " height " + ClusterIslandsDensity.height(l, x, z)
                    + " potential " + EndZones.potential(l, x / 8.0, z / 8.0, EndZones.Rules.DEFAULT.shape()));
        }
        Cluster c = l.nearestCluster(0, 0);
        int e = l.settings().endScale();
        int cx = c.centerX() * e, cz = c.centerZ() * e;
        int half = Integer.parseInt(System.getenv().getOrDefault("BIOME_HALF", "24000")), n = 900, step = Math.max(1, half * 2 / n);
        int[] col = {0x9A3FD0, 0xC8A050, 0x6E6E7A, 0x40C8D8, 0x1E3C9A, 0xE04040, 0xF0E060};
        EndZones.Sites sites = (x, z, reach) -> FirstSites.nearest(l, x, z, reach);
        BufferedImage img = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
        int[] count = new int[EndZones.Zone.values().length];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                int x = cx - half + i * step, z = cz - half + j * step;
                EndZones.Zone zone = EndZones.zone(l, x, z, EndZones.Rules.DEFAULT, sites);
                count[zone.ordinal()]++;
                boolean land = ClusterIslandsDensity.height(l, x, z, 180, 96, 0.008, 0.0015) > 0;
                int rgb = col[zone.ordinal()];
                if (!land) rgb = (rgb >> 2) & 0x3F3F3F;
                img.setRGB(i, j, rgb);
            }
        for (var d : l.domainsAround(c.centerX(), c.centerZ())) {
            int i = (d.centerX() * e - (cx - half)) / step, j = (d.centerZ() * e - (cz - half)) / step;
            for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++)
                if (i + a >= 0 && i + a < n && j + b >= 0 && j + b < n) img.setRGB(i + a, j + b, d.isWild() ? 0xFFD0D0 : 0xFFFFFF);
        }
        ImageIO.write(img, "png", new File(out));
        System.out.println("BIOME shares (grove, margin, wastes, shelf, deep, obsidian, mushroom): " + java.util.Arrays.toString(count));
    }
}
