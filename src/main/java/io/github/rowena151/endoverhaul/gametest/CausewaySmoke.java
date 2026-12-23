package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.MarginConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.WellCauseways;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.worldgen.CausewayStones;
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
                || b.is(Blocks.PURPUR_BLOCK) || b.is(Blocks.PURPUR_SLAB) || b.is(Blocks.PURPUR_PILLAR) || b.is(Blocks.PURPUR_STAIRS) || b.is(Blocks.END_STONE_BRICK_STAIRS) || b.is(Blocks.END_STONE_BRICK_WALL);
    }
}
