package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.MarginConfig;
import io.github.rowena151.endoverhaul.config.StoneRoadConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.WellCauseways;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.worldgen.CausewayStones;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The paving of the First's causeways, span by span: no slab hangs alone in the air, and a sum of each span's own blocks goes to
 * the log. {@code -Dendoverhaul.backwards=true} makes the chunks in the opposite order: the sums of the two runs must agree, but for a cairn or another thing in the same blocks that happens to stand by the road.
 */
final class CausewaySmoke {
    private CausewaySmoke() {}

    static void check(ServerLevel end, ClusterLattice l) {
        WellCauseways cw = CausewayStones.of(l);
        if (cw == null) return;
        List<WellCauseways.Span> spans = new ArrayList<>();
        for (var well : EndLattice.wells(end.getSeed()).near(0, 0, 12000)) {
            if (spans.size() >= 30) break;
            for (var s : cw.spans(well.x() - 400, well.z() - 400, well.x() + 400, well.z() + 400, MarginConfig.causewayWaymarkEvery()))
                if (spans.size() < 30 && spans.stream().noneMatch(o -> o.stone().equals(s.stone()))) spans.add(s);
        }
        lay(end, spans);
    }

    /** The longest stretch of open void on a road from stone to stone, by the land as the noise has it. */
    /** The most the End's tall islands rise above the vanilla ground anywhere on the road's stones or between them. */
    private static double mostLift(ClusterLattice l, WellCauseways.Link road) {
        var ts = io.github.rowena151.endoverhaul.config.TerrainShapeConfig.tallTerrain();
        var col = new io.github.rowena151.endoverhaul.terrain.TallTerrain.Column();
        double most = 0, px = road.ax(), pz = road.az();
        for (var s : road.stones()) {
            if (s.pebble()) continue;
            for (int t = 0; t < 4; t++) {
                io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.column(l, ts, (int) (px + (s.x() - px) * t / 4), (int) (pz + (s.z() - pz) * t / 4), col);
                most = Math.max(most, col.rise);
            }
            px = s.x();
            pz = s.z();
        }
        return most;
    }

    private static int widestGap(ClusterLattice l, WellCauseways.Link road) {
        List<double[]> way = new ArrayList<>();
        way.add(new double[] {road.ax(), road.az()});
        for (var s : road.stones()) if (!s.pebble()) way.add(new double[] {s.x(), s.z()});
        way.add(new double[] {road.bx(), road.bz()});
        int most = 0, run = 0;
        for (int k = 1; k < way.size(); k++) {
            double[] a = way.get(k - 1), b = way.get(k);
            int n = (int) Math.ceil(Math.hypot(b[0] - a[0], b[1] - a[1]));
            for (int t = 0; t < n; t++) {
                boolean land = ClusterIslandsDensity.height(l, (int) (a[0] + (b[0] - a[0]) * t / n), (int) (a[1] + (b[1] - a[1]) * t / n)) > 0;
                most = Math.max(most, run = land ? 0 : run + 1);
            }
        }
        return most;
    }

    /** The stone roads from the arrival rooms to their dungeons: none has a gap too wide for a few pearls, and one is laid whole, with its stop halfway. */
    static void roads(ServerLevel end, ClusterLattice l, Cluster spawn) {
        var roads = CausewayStones.roads(l);
        if (roads == null) return;
        List<Integer> gaps = new ArrayList<>();
        int stopless = 0, all = 0;
        double cliff = 0;
        for (Cluster c : l.clustersAround(spawn.centerX(), spawn.centerZ(), 2))
            for (var r : roads.of(c.cell().i(), c.cell().j())) {
                all++;
                gaps.add(widestGap(l, r));
                cliff = Math.max(cliff, mostLift(l, r));
                if (java.util.Arrays.stream(r.stones()).noneMatch(s -> s.r() >= StoneRoadConfig.stopRadius())) stopless++;
            }
        gaps.sort(null);
        EndOverhaul.LOGGER.info("SMOKE stone roads: {} of them, {} with no stop, widest gaps {}", all, stopless, gaps);
        if (all == 0 || roads.of(spawn.cell().i(), spawn.cell().j()).length != spawn.satellites().size()) throw new IllegalStateException("a satellite of the spawn cluster has no road");
        if (gaps.get(gaps.size() / 2) > 40 || gaps.get(gaps.size() * 9 / 10) > 90) throw new IllegalStateException("gaps too wide on the stone roads: " + gaps);
        EndOverhaul.LOGGER.info("SMOKE stone roads: the land on them is lifted by {} blocks at most", cliff);
        if (cliff > 1) throw new IllegalStateException("a stone road runs into a lifted island " + cliff + " blocks high");
        if (stopless * 5 > all) throw new IllegalStateException(stopless + " of " + all + " roads have no stop");
        int stops = 0, whole = 0;
        for (var r : roads.of(spawn.cell().i(), spawn.cell().j())) {
            var spans = roads.spans((int) r.minX(), (int) r.minZ(), (int) r.maxX(), (int) r.maxZ(), MarginConfig.causewayWaymarkEvery());
            var on = java.util.Arrays.asList(r.stones());
            spans.removeIf(s -> !on.contains(s.stone()));
            int mid = -1;
            for (int k = 0; k < spans.size(); k++) if (spans.get(k).stop()) mid = k;
            if (mid < 0) continue;
            lay(end, spans.subList(Math.max(0, mid - 8), Math.min(spans.size(), mid + 8)));
            var stop = spans.get(mid).stone();
            BlockPos at = BlockPos.containing(stop.x(), 0, stop.z());
            int lamps = 0, urns = 0;
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-12, 40, -12), at.offset(12, 100, 12))) {
                if (end.getBlockState(p).is(ModTearPond.TEAL_FROGLIGHT.get())) lamps++;
                if (end.getBlockEntity(p) instanceof net.minecraft.world.RandomizableContainer c && c.getLootTable() != null) urns++;
            }
            EndOverhaul.LOGGER.info("SMOKE stone road stop at {}: {} lamps, {} urns", at, lamps, urns);
            stops++;
            if (lamps == 2 && urns >= 1) whole++;
            if (stops == 3) break;
        }
        if (whole * 2 < stops || stops == 0) throw new IllegalStateException("only " + whole + " of " + stops + " stone roads have their lamps and urn halfway");
    }

    private static void lay(ServerLevel end, List<WellCauseways.Span> spans) {
        Set<ChunkPos> chunks = new LinkedHashSet<>();
        for (var s : spans)
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) chunks.add(new ChunkPos(((int) Math.floor(s.stone().x()) >> 4) + i, ((int) Math.floor(s.stone().z()) >> 4) + j));
        List<ChunkPos> order = new ArrayList<>(chunks);
        if (Boolean.getBoolean("endoverhaul.backwards")) java.util.Collections.reverse(order);
        for (ChunkPos p : order) end.getChunk(p.x, p.z);
        List<String> alone = new ArrayList<>();
        StringBuilder sums = new StringBuilder();
        int blocks = 0;
        for (var s : spans) {
            BlockPos mid = BlockPos.containing(s.stone().x(), 0, s.stone().z());
            long sum = 0;
            int n = 0;
            for (BlockPos p : BlockPos.betweenClosed(mid.offset(-16, 30, -16), mid.offset(16, 110, 16))) {
                BlockState b = end.getBlockState(p);
                if (!laid(b)) continue;
                n++;
                sum += (p.asLong() * 31 + BuiltInRegistries.BLOCK.getKey(b.getBlock()).hashCode()) * 0x9E3779B97F4A7C15L;
                boolean held = false;
                for (Direction d : Direction.values()) held |= !end.getBlockState(p.relative(d)).isAir();
                if (!held) alone.add(b.getBlock() + " at " + p.toShortString());
            }
            blocks += n;
            sums.append(' ').append(mid.getX()).append(',').append(mid.getZ()).append('=').append(n).append(':').append(Long.toHexString(sum));
        }
        EndOverhaul.LOGGER.info("SMOKE causeway spans: {} blocks in {}:{}", blocks, spans.size(), sums);
        if (blocks == 0) throw new IllegalStateException("no paving on " + spans.size() + " spans");
        if (!alone.isEmpty()) throw new IllegalStateException(alone.size() + " blocks of the causeways hang alone: " + alone);
    }

    private static boolean laid(BlockState b) {
        return b.is(Blocks.END_STONE_BRICKS) || b.is(ModEndStone.CRACKED_END_STONE_BRICKS.get()) || b.is(ModEndStone.CHISELED_END_STONE_BRICKS.get()) || b.is(Blocks.END_STONE_BRICK_SLAB)
                || b.is(ModGround.VOID_SLATE_BRICKS.get()) || b.is(ModGround.VOID_SLATE_BRICK_SLAB.get()) || b.is(ModGround.VOID_SLATE_BRICK_STAIRS.get()) || b.is(Blocks.PURPUR_BLOCK) || b.is(Blocks.PURPUR_SLAB) || b.is(Blocks.PURPUR_PILLAR) || b.is(Blocks.PURPUR_STAIRS) || b.is(Blocks.END_STONE_BRICK_STAIRS) || b.is(Blocks.END_STONE_BRICK_WALL);
    }
}
