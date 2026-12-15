package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeSettings;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Top-down PNG of the island field around a spawn cluster, for tuning: ISLAND_PREVIEW=/tmp/x.png ./gradlew test --tests "*IslandPreviewTest". Skips otherwise. */
class IslandPreviewTest {
    @Test
    void preview() throws Exception {
        String out = System.getenv("ISLAND_PREVIEW");
        if (out == null) return;
        ClusterLattice l = new ClusterLattice(20261214L, LatticeSettings.DEFAULT);
        Cluster c = l.nearestCluster(0, 0);
        int scale = l.settings().endScale();
        int cx = (int) (c.centerX() * scale), cz = (int) (c.centerZ() * scale);
        int half = 3000, step = 6, n = half * 2 / step;
        BufferedImage img = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
        int land = 0;
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                float h = ClusterIslandsDensity.height(l, cx - half + i * step, cz - half + j * step, 180, 96, 0.008, 0.0015);
                int rgb = h > 0 ? (h >= 80 ? 0xE8E4B0 : 0xA8A27A) : 0x120A1C;
                if (h > 0) land++;
                img.setRGB(i, j, rgb);
            }
        ImageIO.write(img, "png", new File(out));
        System.out.println("land fraction " + (double) land / (n * n) + " sats " + c.satellites().size());
    }
}
