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
        int[] best = new int[3];
        int[] at = PatchSearch.nearest(l, c0.centerX() * e, c0.centerZ() * e, EndZones.Zone.INVERTED, 60000, 60, (x, z) -> {
            // the spires stand apart: the deepest rock within a few steps of the spot
            double low = Double.POSITIVE_INFINITY;
            for (int dx = -16; dx <= 16; dx += 4)
                for (int dz = -16; dz <= 16; dz += 4) {
                    double f = TallTerrainDensity.hangingColumn(l, x + dx, z + dz, col);
                    if (!col.any() || col.bottom > TallTerrain.vanillaBottom(f) - MIN_HANG || col.bottom >= low) continue;
                    low = col.bottom;
                    best[0] = x + dx;
                    best[1] = z + dz;
                    best[2] = (int) Math.ceil(low);
                }
            return Double.isFinite(low);
        });
        return at == null ? null : best;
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
            return col.any() && col.bottom < TallTerrain.vanillaBottom(f) - 3;
        });
    }

    /** Whether a block is something the decoration hangs under the rock (a Driftvine, an End Rod lantern, a crystal bud). */
    static boolean hangsFrom(net.minecraft.world.level.block.state.BlockState st) {
        return st.is(ModChorus.DRIFTVINE.get()) || st.is(ModChorus.DRIFTVINE_PLANT.get()) || st.is(Blocks.END_ROD)
                || st.is(io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CLUSTER.get())
                || st.is(io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CRYSTAL.get());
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
        // A vertical biome since the change plan of 2026-12-20: the Shelf under the island, the island's own biome on top.
        int band = io.github.rowena151.endoverhaul.worldgen.InvertedShelfRule.top(l, at[0], at[1]);
        if (band == Integer.MIN_VALUE) throw new AssertionError("the Inverted Shelf rule claims nothing under the hanging island at " + at[0] + "," + at[1]);
        int under = Math.max(band - 4, io.github.rowena151.endoverhaul.config.InvertedShelfConfig.biomeFloor() + 2);
        String biome = end.getBiome(new BlockPos(at[0], under, at[1])).unwrapKey().map(k -> k.location().getPath()).orElse("?");
        if (!biome.equals("inverted_shelf")) throw new AssertionError("under the hanging island at " + at[0] + "," + at[1] + " (y " + under + ") the biome is " + biome);
        int surface = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(end.getChunk(at[0] >> 4, at[1] >> 4), Heightmap.Types.WORLD_SURFACE, at[0] & 15, at[1] & 15);
        String onTop = end.getBiome(new BlockPos(at[0], surface, at[1])).unwrapKey().map(k -> k.location().getPath()).orElse("?");
        if (onTop.equals("inverted_shelf")) throw new AssertionError("the Inverted Shelf took the island's top at " + at[0] + "," + at[1]);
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
        int vines = 0, rods = 0, endTops = 0, tops = 0, clusters = 0, guarded = 0, prisms = 0, veins = 0;
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        for (int cdx = -1; cdx <= 1; cdx++)
            for (int cdz = -1; cdz <= 1; cdz++) {
                ChunkAccess ch = end.getChunk((at[0] >> 4) + cdx, (at[1] >> 4) + cdz, ChunkStatus.FULL, true);
                for (int bx = 0; bx < 16; bx++)
                    for (int bz = 0; bz < 16; bz++) {
                        int wx = ch.getPos().getMinBlockX() + bx, wz = ch.getPos().getMinBlockZ() + bz;
                        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, Heightmap.Types.WORLD_SURFACE, bx, bz);
                        if (top < 8) continue;
                        tops++;
                        if (ch.getBlockState(new BlockPos(wx, top, wz)).is(Blocks.END_STONE)) endTops++;
                        for (int y = (int) io.github.rowena151.endoverhaul.config.InvertedShelfConfig.shape().floor() - 2; y < top - 4; y++) {
                            var st = ch.getBlockState(new BlockPos(wx, y, wz));
                            if (st.is(ModChorus.DRIFTVINE.get()) || st.is(ModChorus.DRIFTVINE_PLANT.get())) vines++;
                            else if (st.is(Blocks.END_ROD)) rods++;
                            else if (st.is(io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CLUSTER.get())) {
                                // one with a span is a beam built into a wild dungeon's arena, not a grown cluster
                                if (st.getValue(io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock.SPAN) == 0) found.add(new BlockPos(wx, y, wz));
                            }
                            else if (st.is(io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CRYSTAL.get())) prisms++;
                            else if (st.is(io.github.rowena151.endoverhaul.registry.ModGravity.VEINED_END_STONE.get())) veins++;
                        }
                    }
            }
        // Every grown Upfall Cluster has a Driftvine within reach (a break never leaves you without one to grab).
        int reach = io.github.rowena151.endoverhaul.config.InvertedShelfConfig.vineReach();
        for (BlockPos c : found) {
            clusters++;
            boolean vine = false;
            for (BlockPos q : BlockPos.betweenClosed(c.offset(-reach, -12, -reach), c.offset(reach, 26, reach))) {
                var st = end.getBlockState(q);
                if (st.is(ModChorus.DRIFTVINE.get()) || st.is(ModChorus.DRIFTVINE_PLANT.get())) {
                    vine = true;
                    break;
                }
            }
            if (vine) guarded++;
        }
        EndOverhaul.LOGGER.info("SMOKE Inverted Shelf growth: {} Driftvine blocks, {} End Rod lanterns, {} Upfall Clusters ({} with a vine in reach), {} chandelier prism blocks, {} veined blocks; tops {} of {} End Stone",
                vines, rods, clusters, guarded, prisms, veins, endTops, tops);
        if (vines + rods == 0) throw new AssertionError("nothing hangs from the Inverted Shelf at " + at[0] + "," + at[1]);
        if (clusters > 0 && veins < clusters * 2) throw new AssertionError("only " + veins + " veined blocks round " + clusters + " Upfall Clusters at " + at[0] + "," + at[1]);
        if (clusters > 0 && guarded * 10 < clusters * 8)
            throw new AssertionError("only " + guarded + " of " + clusters + " Upfall Clusters at " + at[0] + "," + at[1] + " have a Driftvine within reach");
        walkable(l, at);
        chandelier(end, l, alive != null ? alive : at);
    }

    /**
     * The planned Upfall Clusters under the island let you walk all of its underside and catch you when you step off its
     * edge, by the maths alone (a quiet place's smaller fields): {@code at} an island column.
     */
    static void walkable(ClusterLattice l, int[] at) {
        int cell = io.github.rowena151.endoverhaul.config.InvertedShelfConfig.crystalCell(), reach = 40;
        double share = io.github.rowena151.endoverhaul.config.GravityConfig.quietFieldShare(), r = io.github.rowena151.endoverhaul.config.GravityConfig.clusterFieldWidth() * share,
                len = io.github.rowena151.endoverhaul.config.GravityConfig.clusterFieldLength() * share, behind = io.github.rowena151.endoverhaul.config.GravityConfig.ceilingReach();
        InvertedShelf.Column col = new InvertedShelf.Column();
        java.util.List<double[]> crystals = new java.util.ArrayList<>();
        for (int i = Math.floorDiv(at[0] - reach - 24, cell); i <= Math.floorDiv(at[0] + reach + 24, cell); i++)
            for (int j = Math.floorDiv(at[1] - reach - 24, cell); j <= Math.floorDiv(at[1] + reach + 24, cell); j++) {
                int[] p = io.github.rowena151.endoverhaul.patchbiome.InvertedShelfFeature.crystalSpot(l, i, j);
                if (p == null) continue;
                TallTerrainDensity.hangingColumn(l, p[0], p[1], col);
                crystals.add(new double[] {p[0] + 0.5, Math.ceil(col.minY()) - 0.5, p[1] + 0.5});
            }
        int ceiling = 0, held = 0, edge = 0, caught = 0;
        for (int x = at[0] - reach; x <= at[0] + reach; x += 2)
            for (int z = at[1] - reach; z <= at[1] + reach; z += 2) {
                double f = TallTerrainDensity.hangingColumn(l, x, z, col);
                if (col.any()) {
                    ceiling++;
                    if (in(crystals, x + 0.5, Math.ceil(col.bottom) - 1.8, z + 0.5, r, len, behind)) held++;
                    continue;
                }
                // a step off the edge: open air within 3 blocks of the range
                if (f > 8) continue;
                boolean by = false;
                for (int d = 0; d < 4 && !by; d++) {
                    TallTerrainDensity.hangingColumn(l, x + (d == 0 ? 3 : d == 1 ? -3 : 0), z + (d == 2 ? 3 : d == 3 ? -3 : 0), col);
                    by = col.any();
                }
                if (!by) continue;
                edge++;
                if (in(crystals, x + 0.5, 12, z + 0.5, r, len, 0)) caught++;
            }
        EndOverhaul.LOGGER.info("SMOKE Inverted Shelf walk: {} crystals; {} of {} ceiling spots in a field, {} of {} spots just off the edge", crystals.size(), held, ceiling, caught, edge);
        if (held < ceiling * 0.95) throw new AssertionError("only " + held + " of " + ceiling + " spots on the Inverted Shelf's ceiling at " + at[0] + "," + at[1] + " lie in a flip field");
        if (caught < edge * 0.85) throw new AssertionError("only " + caught + " of " + edge + " spots off the island's edge at " + at[0] + "," + at[1] + " are caught by a flip field");
    }

    private static boolean in(java.util.List<double[]> crystals, double x, double y, double z, double r, double len, double behind) {
        for (double[] c : crystals) if (io.github.rowena151.endoverhaul.gravity.FlipMath.inField(x - c[0], y - c[1], z - c[2], 0, -1, 0, r, len, behind)) return true;
        return false;
    }

    /**
     * An Upfall Chandelier hangs where the pure pick says, near {@code at} (the living-domain spot when there is one): of
     * the picked chunks in the cells round it, nearest first, one of the first three carries at least
     * {@code chandelierPrismsMin} prisms (a picked chunk by a structure is left bare, so it may take the next).
     */
    /**
     * Logs why a planned chandelier chunk is bare: the column maths at its middle, the first rock over the floor, the
     * biomes in the chunk and any structure on or by it (the feature leaves a chunk alone where one reaches down there).
     */
    static void diag(ServerLevel end, ClusterLattice l, int[] p) {
        int x = p[0] + 7, z = p[1] + 7;
        InvertedShelf.Column col = new InvertedShelf.Column();
        double f = TallTerrainDensity.hangingColumn(l, x, z, col);
        int ruleTop = io.github.rowena151.endoverhaul.worldgen.InvertedShelfRule.top(l, x, z);
        ChunkAccess ch = end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        int floor = (int) Math.floor(io.github.rowena151.endoverhaul.config.InvertedShelfConfig.shape().floor()) - 1;
        int rock = Integer.MIN_VALUE;
        for (int y = floor; y < 200; y++) if (!ch.getBlockState(new BlockPos(x, y, z)).isAir()) { rock = y; break; }
        boolean structs = false;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            var c = end.getChunk((x >> 4) + i, (z >> 4) + j, ChunkStatus.FULL, true);
            if (!c.getAllReferences().isEmpty() || !c.getAllStarts().isEmpty()) { structs = true; EndOverhaul.LOGGER.info("SMOKE chandelier diag: structure refs in chunk {} {}: {} {}", (x>>4)+i, (z>>4)+j, c.getAllReferences().keySet(), c.getAllStarts().keySet()); }
        }
        java.util.Set<String> biomes = new java.util.TreeSet<>();
        for (int y = end.getMinBuildHeight(); y < end.getMaxBuildHeight(); y += 4)
            for (int dx = 0; dx < 16; dx += 4) for (int dz = 0; dz < 16; dz += 4)
                biomes.add(end.getBiome(new BlockPos(p[0] + dx, y, p[1] + dz)).unwrapKey().map(k -> k.location().getPath() + "").orElse("?"));
        EndOverhaul.LOGGER.info("SMOKE chandelier diag: pick {} {}: f {} ruleTop {} col top {} bottom {} minY {} shelves {} strength {} vanillaBottom {}; floor {} first rock {} ({}), biome under it {}; structures near {}; biomes in chunk {}; dump {}",
                p[0], p[1], f, ruleTop, col.top, col.bottom, col.minY(), col.shelves, col.strength, TallTerrain.vanillaBottom(f), floor, rock,
                rock == Integer.MIN_VALUE ? "-" : ch.getBlockState(new BlockPos(x, rock, z)),
                rock == Integer.MIN_VALUE ? "-" : end.getBiome(new BlockPos(x, rock - 1, z)).unwrapKey().map(k -> k.location().getPath()).orElse("?"),
                structs, biomes, dump(ch, x, z, floor - 4, 80));
    }

    static void chandelier(ServerLevel end, ClusterLattice l, int[] at) {
        int cell = io.github.rowena151.endoverhaul.config.InvertedShelfConfig.chandelierCell();
        int cx = Math.floorDiv(at[0], cell), cz = Math.floorDiv(at[1], cell);
        java.util.List<int[]> picks = new java.util.ArrayList<>();
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                int[] p = io.github.rowena151.endoverhaul.patchbiome.InvertedShelfFeature.chandelierChunk(l, cx + dx, cz + dz);
                if (p != null) picks.add(p);
            }
        if (picks.isEmpty()) throw new AssertionError("no Upfall Chandelier is planned within 3 cells of " + at[0] + "," + at[1]);
        picks.sort(java.util.Comparator.comparingDouble(p -> Math.hypot(p[0] + 8 - at[0], p[1] + 8 - at[1])));
        int floor = (int) io.github.rowena151.endoverhaul.config.InvertedShelfConfig.shape().floor() - 2;
        StringBuilder seen = new StringBuilder();
        for (int i = 0; i < Math.min(3, picks.size()); i++) {
            int[] p = picks.get(i);
            ChunkAccess ch = end.getChunk(p[0] >> 4, p[1] >> 4, ChunkStatus.FULL, true);
            int columns = 0, blocks = 0, clusters = 0;
            for (int bx = 0; bx < 16; bx++)
                for (int bz = 0; bz < 16; bz++) {
                    boolean prism = false;
                    int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, Heightmap.Types.WORLD_SURFACE, bx, bz);
                    for (int y = floor; y < top; y++) {
                        var st = ch.getBlockState(new BlockPos(p[0] + bx, y, p[1] + bz));
                        if (st.is(io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CRYSTAL.get())) {
                            blocks++;
                            prism = true;
                        } else if (st.is(io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CLUSTER.get())) clusters++;
                    }
                    if (prism) columns++;
                }
            seen.append(" [").append(p[0]).append(',').append(p[1]).append(": ").append(columns).append(" prisms, ").append(blocks).append(" blocks]");
            if (columns < io.github.rowena151.endoverhaul.config.InvertedShelfConfig.chandelierPrismsMin()) diag(end, l, p);
            if (columns >= io.github.rowena151.endoverhaul.config.InvertedShelfConfig.chandelierPrismsMin()) {
                EndOverhaul.LOGGER.info("SMOKE Upfall Chandelier at {} {}: {} prism columns, {} crystal blocks, {} clusters ({} planned within 3 cells)",
                        p[0] + 7, p[1] + 7, columns, blocks, clusters, picks.size());
                return;
            }
        }
        throw new AssertionError("no Upfall Chandelier at the nearest planned spots to " + at[0] + "," + at[1] + ":" + seen);
    }
}
