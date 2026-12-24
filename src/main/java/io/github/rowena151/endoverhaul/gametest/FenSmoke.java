package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.FenConfig;
import io.github.rowena151.endoverhaul.fen.FenFeature;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.terrain.BreathFen;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * The smoke test's Breath Fen check (docs/20): the nearest fen to the spawn Eyrie and the nearest alive one are logged;
 * the nearest dead one is generated and must be in the biome, hollowed, and floored grey (Ashen Moss, ash, bare stone,
 * no Breath Moss); the nearest alive one, if one lies within reach, floored with Breath Moss and no grey.
 */
public final class FenSmoke {
    private FenSmoke() {}

    /**
     * The nearest spot to the spawn Eyrie (rings every 64 End blocks) deep in a Fen patch on a big, thick island, whose
     * seeded life is at or above {@code aliveGenLife} ({@code alive}) or below it (not), or either ({@code null}); null if
     * none within {@code reach}. Pure world-gen maths; the tour uses it too.
     */
    public static int[] spot(ClusterLattice l, int reach, Boolean alive) {
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale();
        double x0 = c0.centerX() * e, z0 = c0.centerZ() * e;
        BreathFen.Settings s = FenConfig.shape();
        double[] rad = {0};
        for (int r = 0; r <= reach; r += 64) {
            int n = Math.max(1, (int) (2 * Math.PI * r / 48));
            for (int k = 0; k < n; k++) {
                double a = k * 2 * Math.PI / n;
                int x = (int) Math.round(x0 + Math.cos(a) * r), z = (int) Math.round(z0 + Math.sin(a) * r);
                if (EndBiomes.zone(l, x, z) != EndZones.Zone.FEN) continue;
                if (EndBiomes.fenDepth(l, x, z) < s.edgeRamp()) continue;
                rad[0] = 0;
                if (ClusterIslandsDensity.height(l, x, z, rad) < s.fullF() || rad[0] < s.fullRadius()) continue;
                // clear of structures, perches, paths and wells (the fen's ground keeps off them)
                if (io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.maskAt(l, io.github.rowena151.endoverhaul.config.TerrainShapeConfig.tallTerrain(), x, z) < 0.3)
                    continue;
                if (io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.roofsMouth(l, x, z, 4)) continue; // a cave biome's way in is its own biome
                if (alive != null && (EndBiomes.potential(l, x, z) >= FenConfig.aliveGenLife()) != alive) continue;
                return new int[] {x, z};
            }
        }
        return null;
    }

    static void check(ServerLevel end, ClusterLattice l) {
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale();
        double x0 = c0.centerX() * e, z0 = c0.centerZ() * e;
        int[] any = spot(l, 60000, null), dead = spot(l, 60000, false), alive = spot(l, 80000, true);
        EndOverhaul.LOGGER.info("SMOKE nearest Breath Fen: {}", describe(l, any, x0, z0));
        EndOverhaul.LOGGER.info("SMOKE nearest alive Breath Fen: {}", alive == null ? "none within 80000" : describe(l, alive, x0, z0)
                + ", live life " + String.format(java.util.Locale.ROOT, "%.2f", io.github.rowena151.endoverhaul.domain.Domains.life(end, alive[0], alive[1])));
        if (dead == null) throw new AssertionError("no dead Breath Fen on a big island within 60000 End blocks of the spawn Eyrie");
        int[] d = look(end, dead, "dead");
        // d: breathMoss, ashen, ash, endStone, wetTears, drySilt, wetSilt, hollowed
        if (d[1] + d[2] == 0) throw new AssertionError("the dead fen at " + dead[0] + "," + dead[1] + " has no Ashen Moss or ash");
        // a few blocks of moss come over the edge from a Grove beside it, with its trees and Breathblooms
        if (d[0] * 10 > d[1]) throw new AssertionError("the dead fen at " + dead[0] + "," + dead[1] + " has " + d[0] + " Breath Moss tops");
        if (d[4] > 0 || d[6] > 0) throw new AssertionError("the dead fen at " + dead[0] + "," + dead[1] + " has wet pools");
        if (d[7] == 0) throw new AssertionError("the dead fen at " + dead[0] + "," + dead[1] + " has no hollows");
        if (alive != null) {
            int[] a = look(end, alive, "alive");
            if (a[0] == 0) throw new AssertionError("the alive fen at " + alive[0] + "," + alive[1] + " has no Breath Moss");
            if (a[1] + a[2] + a[5] > 0) throw new AssertionError("the alive fen at " + alive[0] + "," + alive[1] + " has grey moss, ash or dry silt");
        }
        // The rework (change plan Dec 20): a Rookery Stack stands in a fen near the alive and dead spots.
        int holders = 0, stacks = 0;
        for (int[] at : new int[][] {alive, dead}) {
            if (at == null) continue;
            for (int i = -10; i <= 10; i++)
                for (int j = -10; j <= 10; j++) {
                    int cx = (at[0] >> 4) + i, cz = (at[1] >> 4) + j;
                    if (!io.github.rowena151.endoverhaul.fen.Rookery.holds(l, cx, cz)) continue;
                    holders++;
                    var ch = end.getChunk(cx, cz);
                    boolean found = false;
                    for (int x = 7; x <= 9 && !found; x++)
                        for (int z = 7; z <= 9 && !found; z++) {
                            int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.chunkHeight(ch, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
                            int stone = 0;
                            for (int y = top - 3; y > top - 40; y--) {
                                var st = ch.getBlockState(new net.minecraft.core.BlockPos((cx << 4) + x, y, (cz << 4) + z));
                                if (st.is(net.minecraft.world.level.block.Blocks.END_STONE) || st.is(io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE.get())) stone++;
                                else if (stone > 0) break;
                            }
                            boolean silt = false;
                            for (int y = top; y > top - 4; y--) silt |= ch.getBlockState(new net.minecraft.core.BlockPos((cx << 4) + x, y, (cz << 4) + z)).is(io.github.rowena151.endoverhaul.registry.ModFen.FEN_SILT.get());
                            if (silt && stone >= 14) {
                                found = true;
                                EndOverhaul.LOGGER.info("SMOKE Rookery Stack at {} {} (top y {})", (cx << 4) + x, (cz << 4) + z, top);
                            }
                        }
                    if (found) stacks++;
                }
        }
        EndOverhaul.LOGGER.info("SMOKE Rookery Stacks: {} built of {} Stack chunks near the fens looked at", stacks, holders);
        if (holders >= 2 && stacks == 0) throw new AssertionError("no Rookery Stack stood in any of " + holders + " Stack chunks near the fens");
        EndOverhaul.LOGGER.info("SMOKE Breath Fen world gen so far: {} chunks, {} hollowed columns, {} alive and {} dead moss columns, {} wet and {} dry pools, {} hummocks, {} fallen trunks",
                FenFeature.STATS.get(FenFeature.CHUNKS), FenFeature.STATS.get(FenFeature.HOLLOW_COLUMNS), FenFeature.STATS.get(FenFeature.MOSS_ALIVE),
                FenFeature.STATS.get(FenFeature.MOSS_DEAD), FenFeature.STATS.get(FenFeature.POOLS_ALIVE), FenFeature.STATS.get(FenFeature.POOLS_DEAD),
                FenFeature.STATS.get(FenFeature.HUMMOCKS), FenFeature.STATS.get(FenFeature.TRUNKS));
        if (FenFeature.STATS.get(FenFeature.CHUNKS) > 200 && FenFeature.STATS.get(FenFeature.HUMMOCKS) == 0) throw new AssertionError("no hummock in a fen of over 200 chunks");
    }

    /** Up to {@code most} old trunks lying across pools within 5 chunks of (x, z), a middle block of each; the tour looks at them. */
    public static java.util.List<BlockPos> trunks(ServerLevel end, int x, int z, int most) {
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        for (int i = -5; i <= 5; i++)
            for (int j = -5; j <= 5 && out.size() < most; j++) {
                ChunkAccess ch = end.getChunk((x >> 4) + i, (z >> 4) + j);
                for (int s = 0; s < ch.getSectionsCount(); s++) {
                    if (!ch.getSection(s).maybeHas(b -> b.is(io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_PITH.get()))) continue;
                    BlockPos found = null;
                    for (int k = 0; k < 4096 && found == null; k++) {
                        BlockState b = ch.getSection(s).getBlockState(k & 15, k >> 8, k >> 4 & 15);
                        if (!b.is(io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_PITH.get()) || b.getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS).isVertical()) continue;
                        BlockPos p = ch.getPos().getBlockAt(k & 15, ch.getMinBuildHeight() + s * 16 + (k >> 8), k >> 4 & 15);
                        if (!end.getFluidState(p.below()).isEmpty()) found = p;
                    }
                    if (found != null) out.add(found);
                }
            }
        return out;
    }

    private static String describe(ClusterLattice l, int[] at, double x0, double z0) {
        if (at == null) return "none within reach";
        return at[0] + " " + at[1] + " (" + (int) Math.hypot(at[0] - x0, at[1] - z0) + " End blocks from the spawn Eyrie, seeded life "
                + String.format(java.util.Locale.ROOT, "%.2f", EndBiomes.potential(l, at[0], at[1])) + ")";
    }

    /** Generates the 3x3 chunks round a spot and counts its tops; checks the biome. */
    private static int[] look(ServerLevel end, int[] at, String what) {
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) end.getChunk((at[0] >> 4) + i, (at[1] >> 4) + j, ChunkStatus.FULL, true);
        String biome = end.getBiome(new BlockPos(at[0], 64, at[1])).unwrapKey().map(k -> k.location().getPath()).orElse("?");
        if (!biome.equals("breath_fen")) throw new AssertionError("a Fen-zone spot at " + at[0] + "," + at[1] + " has biome " + biome);
        int[] n = new int[8];
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int x = at[0] - 20; x <= at[0] + 20; x++)
            for (int z = at[1] - 20; z <= at[1] + 20; z++) {
                // a cave biome's way in is not the fen's ground: its room's pool shows down the shaft
                if (io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.roofsMouth(io.github.rowena151.endoverhaul.lattice.EndLattice.activeOrNull(), x, z, 0)) continue;
                // the window can reach over the fen's edge, into a Grove's own moss
                if (EndBiomes.zone(io.github.rowena151.endoverhaul.lattice.EndLattice.activeOrNull(), x, z) != io.github.rowena151.endoverhaul.lattice.EndZones.Zone.FEN) continue;
                ChunkAccess ch = end.getChunk(x >> 4, z >> 4);
                // The column's real top, scanned down, then under a thin ash layer. (This once read the WORLD_SURFACE height and took
                // 1 off it, but getHeight is already the top block: every top was one too low, so an ash-covered column read as Ashen
                // Moss plus ash and a bare one as End Stone, and the log showed as many Ashen Moss as Fen Ash.)
                int top = Math.min(end.getMaxBuildHeight() - 1, 255);
                while (top > end.getMinBuildHeight() + 1 && ch.getBlockState(new BlockPos(x, top, z)).isAir()) top--;
                if (top <= end.getMinBuildHeight() + 1) continue;
                if (ch.getBlockState(new BlockPos(x, top, z)).is(ModFen.FEN_ASH.get())) {
                    n[2]++;
                    top--;
                }
                lo = Math.min(lo, top);
                hi = Math.max(hi, top);
                BlockState st = ch.getBlockState(new BlockPos(x, top, z));
                BlockState under = ch.getBlockState(new BlockPos(x, top - 1, z));
                // a pool on the fen's ground, not the void-tear sea round its island (the window can reach past the shore)
                if (st.getFluidState().getType().isSame(ModFluids.VOID_TEARS.get()) && top >= end.getChunkSource().getGenerator().getSeaLevel()) n[4]++;
                // a carpet or bud may sit over the moss
                if (st.is(ModBloom.BREATH_MOSS.get()) || under.is(ModBloom.BREATH_MOSS.get())) n[0]++;
                else if (st.is(ModFen.ASHEN_MOSS.get()) || under.is(ModFen.ASHEN_MOSS.get())) n[1]++;
                else if (st.is(Blocks.END_STONE)) n[3]++;
                for (int y = top; y > top - 4; y--) {
                    BlockState s = ch.getBlockState(new BlockPos(x, y, z));
                    if (s.is(ModFen.FEN_SILT.get())) {
                        n[s.getValue(io.github.rowena151.endoverhaul.fen.FenSiltBlock.DRY) ? 5 : 6]++;
                        break;
                    }
                }
            }
        n[7] = hi - lo >= 2 ? hi - lo : 0;
        EndOverhaul.LOGGER.info("SMOKE Breath Fen ({}) at {} {}: over 41x41 tops {} Breath Moss, {} Ashen Moss, {} Fen Ash, {} End Stone, {} tears; silt {} dry, {} wet; tops span y {}..{}",
                what, at[0], at[1], n[0], n[1], n[2], n[3], n[4], n[5], n[6], lo, hi);
        return n;
    }
}
