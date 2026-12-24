package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.TerrainShapeConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.terrain.Ribbons;
import io.github.rowena151.endoverhaul.terrain.TallTerrain;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The smoke test's V1-J checks: Ribbons stand where the maths says, with their biome; lifted islands and keels are real rock. */
public final class VerticalTerrainSmoke {
    private VerticalTerrainSmoke() {}

    /** A column with a ribbon on it (x, z, crown y), walking from the spawn cluster toward its neighbours; null if none. */
    public static int[] ribbonSpot(ClusterLattice l) {
        Ribbons r = Ribbons.of(l.seed(), TerrainShapeConfig.ribbons());
        int e = l.settings().endScale();
        Cluster c0 = l.cluster(0, 0);
        Ribbons.Column col = new Ribbons.Column();
        int[][] next = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, -1}};
        for (int[] n : next) {
            Cluster c1 = l.cluster(n[0], n[1]);
            for (int k = 0; k <= 300; k++) {
                double t = k / 300.0;
                for (int side = -4; side <= 4; side++) {
                    int x = (int) ((c0.centerX() + (c1.centerX() - c0.centerX()) * t) * e) + side * 900 * n[1];
                    int z = (int) ((c0.centerZ() + (c1.centerZ() - c0.centerZ()) * t) * e) + side * 900 * n[0];
                    double past = EndZones.pastAnyEdge(l, x / (double) e, z / (double) e);
                    if (r.region(x, z, past) < 1) continue;
                    // the region's heart is here: look round it for a wide stretch of strip
                    for (int dx = -300; dx <= 300; dx += 3)
                        for (int dz = -300; dz <= 300; dz += 3) {
                            int px = x + dx, pz = z + dz;
                            // as world gen makes it: thinned round structures (wells, outposts, ...) and in the Ribbon biome (not a well's Margin)
                            TallTerrainDensity.ribbonColumn(l, px, pz, col);
                            if (col.layers == 1 && col.inside[0] >= 4 && col.top[0] - col.bottom[0] >= 6 && ClusterIslandsDensity.height(l, px, pz) < -20
                                    // the biome source asks the zone at the quart's centre, not the block: a spot by a zone's edge can be another biome
                                    && io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, (px & ~3) + 2, (pz & ~3) + 2) == EndZones.Zone.RIBBON
                                    && io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, px, pz) == EndZones.Zone.RIBBON)
                                return new int[] {px, pz, (int) Math.floor(col.top[0] - 1)};
                        }
                }
            }
        }
        return null;
    }

    static void ribbonsStand(ServerLevel end, ClusterLattice l) {
        int[] at = ribbonSpot(l);
        if (at == null) throw new AssertionError("no Ribbon region found round the spawn cluster");
        ChunkAccess chunk = end.getChunk(at[0] >> 4, at[1] >> 4, ChunkStatus.FULL, true);
        BlockPos p = new BlockPos(at[0], at[2], at[1]);
        int top = -999;
        // A Rough Wastes shear (RoughWastesFeature) may lift a ribbon's column after the noise: by as much as the shears
        // seeded round it say (pure RoughShapes maths), not more.
        int lift = io.github.rowena151.endoverhaul.worldgen.RoughWastesFeature.shearRiseBound(l, at[0], at[1]), most = at[2] + 3 + lift;
        // from just over the strip: a wind fin may stand on it, and its eye leaves air between
        for (int y = most; y > io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL; y--)
            if (chunk.getBlockState(p.atY(y)).is(Blocks.END_STONE)) { // over any chorus growing on it
                top = y;
                break;
            }
        // the quart's own stored biome: Level.getBiome jitters to a neighbouring quart (the zoomer's fuzz), so by a zone's edge
        // it can read the next biome over (Dec 21, seed 123456789: chorus_grove beside a Ribbon quart)
        String biome = end.getNoiseBiome(p.getX() >> 2, p.getY() >> 2, p.getZ() >> 2).unwrapKey().map(k -> k.location().toString()).orElse("?");
        EndOverhaul.LOGGER.info("SMOKE Ribbon at {} {}: predicted crown {}, top block {} ({}), biome {}", at[0], at[1], at[2], top,
                top > -999 ? chunk.getBlockState(p.atY(top)) : "-", biome);
        // a fin is thin: where rock runs on over the strip here and all round, the strip is buried or lies too high
        boolean buried = chunk.getBlockState(p.atY(most + 1)).is(Blocks.END_STONE);
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) buried &= end.getBlockState(p.atY(most + 1).relative(d, 6)).is(Blocks.END_STONE);
        // and its middle lies where it was planned, so it wasn't lifted whole
        boolean lifted = lift == 0 && chunk.getBlockState(p.atY(at[2] - 2)).isAir();
        if (top < at[2] - 3 || buried || lifted) {
            StringBuilder col = new StringBuilder();
            int hi = Math.max(top, at[2]) + 2, lo = Math.max(end.getMinBuildHeight(), Math.min(top == -999 ? at[2] : top, at[2]) - 6);
            for (int y = hi; y >= lo; y--) col.append(' ').append(y).append('=').append(chunk.getBlockState(p.atY(y)).getBlock().getDescriptionId());
            col.append("; tall_terrain density");
            for (int y = hi; y >= lo; y--)
                col.append(' ').append(y).append('=').append(String.format("%.2f", TallTerrainDensity.INSTANCE.compute(new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(at[0], y, at[1]))));
            Ribbons.Column rc = new Ribbons.Column();
            TallTerrainDensity.ribbonColumn(l, at[0], at[1], rc);
            col.append("; ribbon layers ").append(rc.layers);
            for (int k = 0; k < rc.layers; k++) col.append(String.format(" [%.1f..%.1f]", rc.bottom[k], rc.top[k]));
            col.append("; island height ").append(String.format("%.1f", ClusterIslandsDensity.height(l, at[0], at[1])));
            throw new AssertionError("ribbon at " + at[0] + "," + at[1] + ": top " + top + ", expected about " + at[2] + " (up to " + lift + " more where a shear lifts it)" + (buried ? ", buried" : lifted ? ", lifted whole" : "") + "; column" + col);
        }
        if (!chunk.getBlockState(p.atY(top)).is(Blocks.END_STONE)) throw new AssertionError("ribbon top is " + chunk.getBlockState(p.atY(top)));
        if (!biome.equals("endoverhaul:ribbons")) throw new AssertionError("ribbon biome is " + biome);
        // a ribbon is a strip, not a slab: open air a ribbon's width either way across it somewhere
        int air = 0;
        for (int[] d : new int[][] {{24, 0}, {-24, 0}, {0, 24}, {0, -24}})
            if (end.getChunk((at[0] + d[0]) >> 4, (at[1] + d[1]) >> 4, ChunkStatus.FULL, true).getBlockState(new BlockPos(at[0] + d[0], top, at[1] + d[1])).isAir()) air++;
        if (air == 0) throw new AssertionError("no air 24 blocks either side of the ribbon at " + at[0] + "," + at[1]);
    }

    /** A lifted island column (x, z, predicted top) out from the spawn cluster; null if none. */
    public static int[] liftedSpot(ClusterLattice l) {
        return liftedSpot(l, 14);
    }

    /** As {@link #liftedSpot(ClusterLattice)}, rising at least {@code minRise} over the vanilla top. */
    public static int[] liftedSpot(ClusterLattice l, double minRise) {
        TallTerrain.Settings ts = TerrainShapeConfig.tallTerrain();
        int e = l.settings().endScale();
        Cluster c0 = l.cluster(0, 0);
        TallTerrain.Column col = new TallTerrain.Column();
        // rings of points 96 blocks apart out from the spawn Eyrie: the nearest lifted island that rises enough
        for (int ring = 1; ring <= 160; ring++) {
            int n = (int) Math.ceil(ring * 2 * Math.PI);
            for (int a = 0; a < n; a++) {
                double ang = a * Math.PI * 2 / n;
                int x = (int) (c0.centerX() * e + Math.cos(ang) * ring * 96), z = (int) (c0.centerZ() * e + Math.sin(ang) * ring * 96);
                if (ClusterIslandsDensity.height(l, x, z) < ts.cliffF() + 8) continue; // well in from the cliff's foot
                TallTerrainDensity.column(l, ts, x, z, col);
                if (col.rise < minRise || col.tiered) continue;
                // a broad top, not a peak: the noise's 8-block cells smooth a peaked lift several blocks under its maths
                // (Dec 21: tops 4-5 under the prediction on two seeds), so the spot's neighbours must agree with it
                double c = col.top1;
                // the check calls a top lifted once it clears the vanilla top of an 80-tall island by 10 and allows the
                // cells' smoothing 5 under the maths, so a spot must be predicted past both (Dec 21, seed 1: predicted 75, stood 71)
                if (c < TallTerrain.vanillaTop(80) + 15) continue;
                boolean flat = true;
                for (int[] d : new int[][] {{4, 0}, {-4, 0}, {0, 4}, {0, -4}, {8, 0}, {-8, 0}, {0, 8}, {0, -8}, {6, 6}, {-6, 6}, {6, -6}, {-6, -6}}) {
                    TallTerrainDensity.column(l, ts, x + d[0], z + d[1], col);
                    flat &= !col.tiered && Math.abs(col.top1 - c) <= 2;
                }
                if (flat) return new int[] {x, z, (int) Math.floor(c)};
            }
        }
        return null;
    }

    static void liftedIslandsStand(ServerLevel end, ClusterLattice l) {
        int[] at = liftedSpot(l);
        if (at == null) throw new AssertionError("no lifted island found round the spawn cluster");
        // The lift is read as the median ground top over the 9x9 columns round the spot: what stands on or pocks
        // the top in one column (a rough spire, a tear pool, a seam mouth: since biomes follow noise any of them can
        // sit on a lifted island) moves a single column, not the island.
        int[] tops = new int[81];
        int n = 0, centre = -999, any = -999;
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++) {
                int x = at[0] + dx, z = at[1] + dz;
                ChunkAccess chunk = end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
                int top = -999;
                for (int y = 127; y > io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL; y--) {
                    var st = chunk.getBlockState(new BlockPos(x, y, z));
                    if (dx == 0 && dz == 0 && any == -999 && !st.isAir()) any = y;
                    // the ground, not what grows or stands on it (a Grove's chorus tree can tower over the lift; which tree
                    // stands where shifts whenever a biome gains a feature, so the check reads the rock)
                    if (ground(st)) {
                        top = y;
                        break;
                    }
                }
                if (dx == 0 && dz == 0) centre = top;
                tops[n++] = top;
            }
        java.util.Arrays.sort(tops, 0, n);
        int top = tops[n / 2];
        EndOverhaul.LOGGER.info("SMOKE lifted island at {} {}: predicted top {}, median ground top {} round it (this column {}, highest block {})", at[0], at[1], at[2], top,
                centre, any);
        // features (a tree, a crater) may sit on or pock the top; the lift itself must be there
        // (over a noise cell 8 high the lift's edge, one block soft, comes out up to 3 lower; and the top block lies under its height)
        if (top < at[2] - 5 || top > at[2] + 12) throw new AssertionError("lifted island at " + at[0] + "," + at[1] + ": median top " + top + " (this column " + centre
                + "), expected about " + at[2] + "; tops round it " + java.util.Arrays.toString(java.util.Arrays.copyOf(tops, n)));
        if (top < TallTerrain.vanillaTop(80) + 10) throw new AssertionError("island at " + at[0] + "," + at[1] + " not lifted: top " + top + " (predicted " + at[2] + ")");
    }

    /** Whether a block is island ground (End Stone, Void Slate, the Grove's soils, Breath Moss, scorched stone). */
    static boolean ground(net.minecraft.world.level.block.state.BlockState st) {
        return st.is(Blocks.END_STONE) || st.is(io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get())
                || st.is(io.github.rowena151.endoverhaul.registry.ModGround.CHORUS_LOAM.get()) || st.is(io.github.rowena151.endoverhaul.registry.ModGround.PEBBLED_LOAM.get())
                || st.is(io.github.rowena151.endoverhaul.registry.ModGround.CRUSTED_END_STONE.get()) || st.is(io.github.rowena151.endoverhaul.registry.ModGround.SCORCHED_END_STONE.get())
                || st.is(io.github.rowena151.endoverhaul.registry.ModBloom.BREATH_MOSS.get());
    }
}
