package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The surface as a player happens on it: places drawn by lot from the whole End, not the best ones near spawn that the other
 * tours go to. {@code runSmokeTest -PsmokeOnly=surfacemap} draws each from above into {@code run-smoke/surfacemap/}
 * ({@code -PsmokeJvmArgs=-Dendoverhaul.survey=2} for another draw, {@code -Dendoverhaul.surveyAt=X,Z/X,Z} for named places); {@code scripts/tour.sh survey} ({@code client/SurveyTour}) films them.
 */
public final class SurfaceSurvey {
    private SurfaceSurvey() {}

    /** A place on land: its zone, and for a border the zone {@code (bx, bz)} blocks over as well ({@code other} null for none). */
    public record Spot(EndZones.Zone zone, EndZones.Zone other, int x, int z, int bx, int bz) {
        public String name() {
            return (zone + (other == null ? "" : "-to-" + other)).toLowerCase(Locale.ROOT);
        }
    }

    /** How far out from the origin places are drawn, how far a border's two sides lie apart, and half a picture's side. */
    private static final int RANGE = 12000, APART = 24, HALF = 112;

    public static int draw() {
        return Integer.getInteger("endoverhaul.survey", 1);
    }

    /** {@code each} places in every surface zone, or {@code each} borders of every zone with another, by lot. Seed maths only. */
    public static List<Spot> spots(ClusterLattice l, int draw, int each, boolean borders) {
        String at = System.getProperty("endoverhaul.surveyAt", "");
        if (!at.isEmpty()) return borders ? List.of() : java.util.Arrays.stream(at.split("/")).map(p -> {
            int x = Integer.parseInt(p.split(",")[0].trim()), z = Integer.parseInt(p.split(",")[1].trim());
            return new Spot(EndBiomes.zone(l, x, z), null, x, z, 0, 0);
        }).toList();
        Random r = new Random(l.seed() * 31 + draw * 0x9E3779B97F4A7C15L);
        int[] have = new int[EndZones.Zone.values().length];
        List<Spot> out = new ArrayList<>();
        for (int i = 0; i < 60000; i++) {
            int x = r.nextInt(2 * RANGE) - RANGE, z = r.nextInt(2 * RANGE) - RANGE;
            double a = r.nextDouble() * Math.PI * 2;
            int bx = (int) Math.round(Math.cos(a) * APART), bz = (int) Math.round(Math.sin(a) * APART);
            EndZones.Zone zone = EndBiomes.zone(l, x, z), other = borders ? EndBiomes.zone(l, x + bx, z + bz) : null;
            if (have[zone.ordinal()] >= each || other == zone) continue;
            if (borders && zone == EndZones.Zone.WASTES) continue; // most border the Wastes: named from the other side
            if (Double.isNaN(CaveBiomeDensity.ground(l, x, z)) || borders && Double.isNaN(CaveBiomeDensity.ground(l, x + bx, z + bz))) continue;
            have[zone.ordinal()]++;
            out.add(new Spot(zone, other, x, z, bx, bz));
        }
        out.sort(java.util.Comparator.comparing(Spot::zone));
        return out;
    }

    static void maps(MinecraftServer server) {
        ServerLevel end = server.getLevel(Level.END);
        ClusterLattice l = io.github.rowena151.endoverhaul.lattice.EndLattice.get(server);
        File dir = new File("surfacemap");
        dir.mkdirs();
        int n = 0;
        List<Spot> all = new ArrayList<>(spots(l, draw(), 1, false));
        all.addAll(spots(l, draw(), 1, true));
        String only = System.getProperty("endoverhaul.surveyZone", "");
        for (Spot s : all) {
            if (!s.name().contains(only)) continue;
            BufferedImage img = new BufferedImage(4 * HALF, 4 * HALF, BufferedImage.TYPE_INT_RGB);
            int[] above = new int[2 * HALF];
            for (int z = -HALF; z < HALF; z++) {
                int left = 0;
                for (int x = -HALF; x < HALF; x++) {
                    LevelChunk c = end.getChunk((s.x() + x) >> 4, (s.z() + z) >> 4);
                    int y = SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, s.x() + x, s.z() + z) - 1, rgb = 0x080010;
                    if (y > 20) {
                        BlockPos p = new BlockPos(s.x() + x, y, s.z() + z);
                        double light = 0.8 + 0.09 * Math.max(-4, Math.min(4, (left == 0 ? 0 : y - left) + (above[x + HALF] == 0 ? 0 : y - above[x + HALF])));
                        int col = c.getBlockState(p).getMapColor(end, p).col;
                        int[] ch = {(int) Math.min(255, (col >> 16 & 255) * light), (int) Math.min(255, (col >> 8 & 255) * light), (int) Math.min(255, (col & 255) * light)};
                        rgb = ch[0] << 16 | ch[1] << 8 | ch[2];
                    }
                    left = above[x + HALF] = Math.max(0, y);
                    for (int k = 0; k < 4; k++) img.setRGB(2 * (x + HALF) + (k & 1), 2 * (z + HALF) + (k >> 1), rgb);
                }
            }
            try {
                javax.imageio.ImageIO.write(img, "png", new File(dir, String.format(Locale.ROOT, "%02d-%s_%d_%d.png", n++, s.name(), s.x(), s.z())));
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            EndOverhaul.LOGGER.info("SMOKE surface map {} at {} {}", s.name(), s.x(), s.z());
        }
    }
}
