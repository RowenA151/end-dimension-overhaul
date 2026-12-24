package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.terrain.Dragonfall;
import io.github.rowena151.endoverhaul.worldgen.BigSpireDensity;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.EndCaveDensity;
import io.github.rowena151.endoverhaul.worldgen.LandColumns;
import io.github.rowena151.endoverhaul.worldgen.SpireShape;
import io.github.rowena151.endoverhaul.worldgen.TerrainStackDensity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

/**
 * The End's terrain, laid over whole noise cells (perf pass 2026-12-22), is the terrain the density functions give block by
 * block: checked over every cell of a chunk at a cave of each kind (its room and its shaft), a big spire, a ribbon, a lifted island and domain land.
 */
final class TerrainStackSmoke {
    private TerrainStackSmoke() {}

    static void check(ServerLevel end, ClusterLattice l) {
        // as a chunk's noise has it: the holders the data comes in unwrapped
        DensityFunction terrain = end.getChunkSource().randomState().router().finalDensity()
                .mapAll(f -> f instanceof DensityFunctions.HolderHolder h ? h.function().value() : f);
        if (!(terrain instanceof TerrainStackDensity) && net.neoforged.fml.ModList.get().isLoaded("c2me")) {
            // C2ME swaps the whole function for its own compiled one; the benchmark's terrain hashes cover it there
            EndOverhaul.LOGGER.info("SMOKE terrain stack: compiled by C2ME, nothing to compare");
            return;
        }
        if (!(terrain instanceof TerrainStackDensity stack)) throw new IllegalStateException("the End's final density is not a terrain stack");
        List<int[]> spots = spots(l);
        int[] moved = new int[stack.steps().size()];
        int cells = 0;
        for (int[] s : spots)
            for (int y = end.getMinBuildHeight() / 4 * 4; y < end.getMinBuildHeight() + 192; y += 4)
                for (int i = 0; i < 4; i++) {
                    String bad = stack.foldMismatch((s[0] >> 4 << 4) + (i & 1) * 8, y, (s[1] >> 4 << 4) + (i >> 1) * 8, moved);
                    if (bad != null) throw new IllegalStateException(bad);
                    cells++;
                }
        EndOverhaul.LOGGER.info("SMOKE terrain stack: {} cells at {} spots the same whole and block by block; cells each step changed: {}", cells, spots.size(), java.util.Arrays.toString(moved));
        // a step no spot showed at work proves nothing: tall terrain, caves, cave biomes, the sea floor, spires, the deep layer, breaches
        for (int s = 0; s < moved.length; s++) if (moved[s] == 0) throw new IllegalStateException("no cell tried holds anything of step " + s + ": " + stack.steps().get(s).with().getClass().getSimpleName());
    }

    /** {@link LandColumns}, by which dungeons and quarries find their ground, tells of the same land as the game's own columns, in whatever order it is asked. */
    static void columns(ServerLevel end, ClusterLattice l) {
        var gen = end.getChunkSource().getGenerator();
        var random = end.getChunkSource().randomState();
        Random r = new Random(5);
        int blocks = 0, solid = 0;
        for (int[] s : spots(l)) {
            LandColumns land = new LandColumns(gen, end, random);
            int[][] at = new int[6][];
            var columns = new NoiseColumn[at.length];
            for (int i = 0; i < at.length; i++) {
                at[i] = new int[] {s[0] + r.nextInt(24) - 12, s[1] + r.nextInt(24) - 12};
                columns[i] = gen.getBaseColumn(at[i][0], at[i][1], end, random);
            }
            // from 10 below the world to 10 above it, all six columns mixed up, as a plan jumps from place to place
            List<int[]> asked = new ArrayList<>();
            for (int i = 0; i < at.length; i++) for (int y = end.getMinBuildHeight() - 10; y < end.getMaxBuildHeight() + 10; y++) asked.add(new int[] {i, y});
            Collections.shuffle(asked, r);
            int[] top = new int[at.length];
            Arrays.fill(top, end.getMinBuildHeight() - 1);
            for (int[] a : asked) {
                int i = a[0], x = at[i][0], y = a[1], z = at[i][1];
                var b = columns[i].getBlock(y);
                boolean rock = !b.isAir() && b.getFluidState().isEmpty();
                if (land.solid(x, y, z) != rock) throw new IllegalStateException("at " + x + " " + y + " " + z + " the game's column has " + b + ", LandColumns says rock: " + !rock);
                if (rock) top[i] = Math.max(top[i], y);
                if (rock) solid++;
                blocks++;
            }
            for (int i = 0; i < at.length; i++) {
                int told = land.top(at[i][0], at[i][1]);
                if (told != top[i]) throw new IllegalStateException("top of " + at[i][0] + " " + at[i][1] + " is " + top[i] + ", LandColumns says " + told);
            }
        }
        if (solid == 0) throw new IllegalStateException("no rock at any spot");
        EndOverhaul.LOGGER.info("SMOKE land columns: {} blocks told right, {} of them rock", blocks, solid);
    }

    private static List<int[]> spots(ClusterLattice l) {
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), ox = c0.centerX() * e, oz = c0.centerZ() * e;
        List<int[]> spots = new ArrayList<>();
        spots.add(new int[] {ox + 2600, oz - 1500});
        CaveSites sites = CaveBiomeDensity.sites(l);
        for (int k = 0; k < sites.kinds().size(); k++) {
            CaveSites.Site s = nearest(sites, k, ox, oz);
            if (s == null) continue;
            spots.add(new int[] {s.x(), s.z()});
            spots.add(new int[] {s.x() + (int) s.rx(), s.z()});
            spots.add(new int[] {s.sx() + 8, s.sz() + 8});
        }
        // land big enough for ordinary caves, which not every spot of it has
        int big = 0;
        for (int ring = 4; ring <= 60 && big < 8; ring++)
            for (int a = 0; a < 16 && big < 8; a++) {
                int x = ox + (int) (Math.cos(a * Math.PI / 8 + ring) * ring * 64), z = oz + (int) (Math.sin(a * Math.PI / 8 + ring) * ring * 64);
                if (EndCaveDensity.mask(l, x, z) < EndOverhaulConfig.cavesMinIslandHeight()) continue;
                spots.add(new int[] {x, z});
                big++;
            }
        SpireShape spire = BigSpireDensity.nearest(l, ox, oz, 60);
        if (spire != null) spots.add(new int[] {(int) spire.x(), (int) spire.z()});
        for (int[] s : new int[][] {VerticalTerrainSmoke.ribbonSpot(l), VerticalTerrainSmoke.liftedSpot(l)}) if (s != null) spots.add(s);
        Dragonfall.Site fall = BoneShoalsSmoke.nearest(l);
        if (fall != null) for (int u = -40; u <= 40; u += 40) spots.add(new int[] {(int) fall.wx(u, 20), (int) fall.wz(u, 20)});
        return spots;
    }

    private static CaveSites.Site nearest(CaveSites sites, int k, int ox, int oz) {
        int cell = sites.kinds().get(k).cell(), cx = Math.floorDiv(ox, cell), cz = Math.floorDiv(oz, cell);
        for (int r = 0; r < 60; r++)
            for (int i = -r; i <= r; i++)
                for (int j = -r; j <= r; j++) {
                    CaveSites.Site s = Math.max(Math.abs(i), Math.abs(j)) == r ? sites.site(k, cx + i, cz + j) : null;
                    if (s != null) return s;
                }
        return null;
    }
}
