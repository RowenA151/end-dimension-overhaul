package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.patchbiome.PatchSearch;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.terrain.InvertedShelf;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/** The smoke test's Inverted Shelf check (1.0.0): its biome turns up, its big islands hang their range, and things hang from it. */
public final class InvertedShelfSmoke {
    private InvertedShelfSmoke() {}

    /** Blocks the hanging rock must reach below the vanilla bottom at the spot the check picks. */
    static final int MIN_HANG = 12;

    /**
     * An island column in the Inverted Shelf whose hanging rock reaches at least {@link #MIN_HANG} blocks under its
     * vanilla bottom (x, z, predicted bottom y), the nearest to the spawn Eyrie; null if none within reach.
     */
    public static int[] spot(ClusterLattice l) {
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale();
        InvertedShelf.Column col = new InvertedShelf.Column();
        int[] best = {0};
        int[] at = PatchSearch.nearest(l, c0.centerX() * e, c0.centerZ() * e, EndZones.Zone.INVERTED, 60000, 60, (x, z) -> {
            double f = TallTerrainDensity.hangingColumn(l, x, z, col);
            if (!col.any() || col.bottom > TallTerrain.vanillaBottom(f) - MIN_HANG) return false;
            best[0] = (int) Math.ceil(col.bottom);
            return true;
        });
        return at == null ? null : new int[] {at[0], at[1], best[0]};
    }

    /**
     * The nearest hanging Inverted Shelf island to the spawn Eyrie inside a living main domain (seeded life at least
     * {@code minLife}), as {@link #spot} reports it; null if none within {@code reach} End blocks. The tour's alive views
     * and the smoke log use it.
     */
    public static int[] aliveSpot(ClusterLattice l, int reach, double minLife) {
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale();
        InvertedShelf.Column col = new InvertedShelf.Column();
        return PatchSearch.nearest(l, c0.centerX() * e, c0.centerZ() * e, EndZones.Zone.INVERTED, reach, 50, (x, z) -> {
            if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.domainNear(l, x, z).isWild()
                    || io.github.rowena151.endoverhaul.worldgen.EndBiomes.potential(l, x, z) < minLife) return false;
            double f = TallTerrainDensity.hangingColumn(l, x, z, col);
            return col.any() && col.bottom < TallTerrain.vanillaBottom(f) - 6;
        });
    }

    /** Whether a block is something the decoration hangs under the rock (a Driftvine, an End Rod lantern, a crystal bud). */
    static boolean hangsFrom(net.minecraft.world.level.block.state.BlockState st) {
        return st.is(ModChorus.DRIFTVINE.get()) || st.is(ModChorus.DRIFTVINE_PLANT.get()) || st.is(Blocks.END_ROD)
                || st.is(io.github.rowena151.endoverhaul.registry.ModShelf.SMALL_SHELF_CRYSTAL_BUD.get())
                || st.is(io.github.rowena151.endoverhaul.registry.ModShelf.MEDIUM_SHELF_CRYSTAL_BUD.get());
    }

    /** A column's blocks from {@code lo} to {@code hi} as '#' (solid) and '.' (air), for the log when a column is off. */
    private static String dump(ChunkAccess ch, int x, int z, int lo, int hi) {
        StringBuilder sb = new StringBuilder(lo + ":");
        for (int y = lo; y <= hi; y++) sb.append(ch.getBlockState(new BlockPos(x, y, z)).isAir() ? '.' : '#');
        return sb.toString();
    }

    static void hangs(ServerLevel end, ClusterLattice l) {
        int[] at = spot(l);
        if (at == null) throw new AssertionError("no Inverted Shelf island hanging its range within 60000 End blocks of the spawn Eyrie");
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale();
        EndOverhaul.LOGGER.info("SMOKE nearest hanging Inverted Shelf island at {} {} ({} blocks out), predicted bottom y {}", at[0], at[1],
                (int) Math.hypot(at[0] - c0.centerX() * e, at[1] - c0.centerZ() * e), at[2]);
        int[] alive = aliveSpot(l, 80000, 0.3);
        EndOverhaul.LOGGER.info("SMOKE nearest hanging Inverted Shelf island inside a living domain: {}", alive == null ? "none within 80000"
                : alive[0] + " " + alive[1] + " (" + (int) Math.hypot(alive[0] - c0.centerX() * e, alive[1] - c0.centerZ() * e) + " blocks out, life "
                + String.format(java.util.Locale.ROOT, "%.2f", io.github.rowena151.endoverhaul.worldgen.EndBiomes.potential(l, alive[0], alive[1])) + ")");
        ChunkAccess chunk = end.getChunk(at[0] >> 4, at[1] >> 4, ChunkStatus.FULL, true);
        String biome = end.getBiome(new BlockPos(at[0], 64, at[1])).unwrapKey().map(k -> k.location().getPath()).orElse("?");
        if (!biome.equals("inverted_shelf")) throw new AssertionError("an Inverted-zone island at " + at[0] + "," + at[1] + " has biome " + biome);
        // the columns round the spot: rock reaches as low as the maths says (caves may carve a few), and nothing under the floor
        InvertedShelf.Column col = new InvertedShelf.Column();
        int asked = 0, match = 0, deep = 0;
        for (int dx = -6; dx <= 6; dx += 3)
            for (int dz = -6; dz <= 6; dz += 3) {
                int x = at[0] + dx, z = at[1] + dz;
                double f = TallTerrainDensity.hangingColumn(l, x, z, col);
                if (!col.any()) continue;
                asked++;
                ChunkAccess ch = end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
                int lowest = Integer.MAX_VALUE;
                for (int y = (int) io.github.rowena151.endoverhaul.config.InvertedShelfConfig.shape().floor() - 2; y < 80; y++)
                    if (!ch.getBlockState(new BlockPos(x, y, z)).isAir()) {
                        lowest = y;
                        break;
                    }
                // the lowest rock the maths puts here: the range (its shelves too) or what is left of the keel at a patch's edge
                int want = (int) Math.ceil(Math.min(col.minY(), TallTerrainDensity.fadedKeelBottom(l, x, z, col.strength)));
                if (Math.abs(lowest - want) <= 2) match++;
                else if (lowest < want && lowest >= want - io.github.rowena151.endoverhaul.config.InvertedShelfConfig.vineMaxLength() - 2
                        && hangsFrom(ch.getBlockState(new BlockPos(x, lowest, z)))) match++; // a vine, a lantern or a bud under it
                else EndOverhaul.LOGGER.info("SMOKE Inverted Shelf column {} {} off: lowest {} ({}), predicted {} (range bottom {}, {} shelves, strength {}), blocks from y {}", x, z,
                        lowest, lowest == Integer.MAX_VALUE ? "none" : ch.getBlockState(new BlockPos(x, lowest, z)), want, col.bottom, col.shelves, col.strength,
                        dump(ch, x, z, want - 6, (int) TallTerrain.vanillaBottom(f) + 6));
                if (lowest < TallTerrain.vanillaBottom(f) - 6) deep++;
            }
        EndOverhaul.LOGGER.info("SMOKE Inverted Shelf: {} of {} columns round the spot hang as predicted, {} hang deep", match, asked, deep);
        if (asked == 0 || match < asked * 0.7) throw new AssertionError("only " + match + " of " + asked + " Inverted Shelf columns at " + at[0] + "," + at[1] + " hang as predicted");
        // what hangs from it, and End Stone still the ground on top
        int vines = 0, rods = 0, endTops = 0, tops = 0;
        for (int cdx = -1; cdx <= 1; cdx++)
            for (int cdz = -1; cdz <= 1; cdz++) {
                ChunkAccess ch = end.getChunk((at[0] >> 4) + cdx, (at[1] >> 4) + cdz, ChunkStatus.FULL, true);
                for (int bx = 0; bx < 16; bx++)
                    for (int bz = 0; bz < 16; bz++) {
                        int wx = ch.getPos().getMinBlockX() + bx, wz = ch.getPos().getMinBlockZ() + bz;
                        int top = ch.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz);
                        if (top < 8) continue;
                        tops++;
                        if (ch.getBlockState(new BlockPos(wx, top, wz)).is(Blocks.END_STONE)) endTops++;
                        for (int y = (int) io.github.rowena151.endoverhaul.config.InvertedShelfConfig.shape().floor() - 2; y < top - 4; y++) {
                            var st = ch.getBlockState(new BlockPos(wx, y, wz));
                            if (st.is(ModChorus.DRIFTVINE.get()) || st.is(ModChorus.DRIFTVINE_PLANT.get())) vines++;
                            else if (st.is(Blocks.END_ROD)) rods++;
                        }
                    }
            }
        EndOverhaul.LOGGER.info("SMOKE Inverted Shelf growth: {} Driftvine blocks, {} End Rod lanterns; tops {} of {} End Stone", vines, rods, endTops, tops);
        if (vines + rods == 0) throw new AssertionError("nothing hangs from the Inverted Shelf at " + at[0] + "," + at[1]);
        if (endTops * 2 < tops) throw new AssertionError("End Stone is not the ground on the Inverted Shelf's tops (" + endTops + " of " + tops + ")");
    }
}
