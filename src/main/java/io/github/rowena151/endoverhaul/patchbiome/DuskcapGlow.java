package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import java.util.ArrayDeque;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Switches Duskcap caps between dim and glowing a whole cap at a time (docs/11, V1-I). World gen grows every cap dim
 * (it never reads live state); when a chunk holding caps loads in the End it is queued, and a tick later each cap in it
 * (each joined cluster of cap blocks, a giant's whole cap at once) takes the state the live life at the cluster's middle
 * asks for. Loaded chunks with caps are checked again every {@code mushroom.glowCheckInterval} ticks, so a forest fades
 * after its dragon is killed and wakes when one returns: one switch per cap, never block by block, so no patchwork of
 * half-lit caps and no drawn-out stream of light updates. At most {@code mushroom.glowChunksPerTick} chunks a tick.
 * Server thread only.
 */
public final class DuskcapGlow {
    private DuskcapGlow() {}

    /** Most cap blocks one cluster may hold (a giant's cap is a few hundred); past it the rest wait for the next check. */
    private static final int MAX_CLUSTER = 4096;

    /** Loaded End chunks that hold caps. */
    private static final Set<Long> TRACKED = ConcurrentHashMap.newKeySet();
    /** Chunks waiting for a check, in order. */
    private static final ConcurrentLinkedQueue<Long> PENDING = new ConcurrentLinkedQueue<>();
    private static final Set<Long> QUEUED = ConcurrentHashMap.newKeySet();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END && e.getChunk() instanceof LevelChunk c && holdsCaps(c))
                track(c.getPos());
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Unload e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END) TRACKED.remove(e.getChunk().getPos().toLong());
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END) tick(level);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            TRACKED.clear();
            PENDING.clear();
            QUEUED.clear();
        });
    }

    /** Track a chunk with caps in it and check it soon (a cap set down by hand, or a chunk loading). */
    public static void track(ChunkPos pos) {
        long k = pos.toLong();
        TRACKED.add(k);
        if (QUEUED.add(k)) PENDING.add(k);
    }

    private static boolean holdsCaps(LevelChunk c) {
        Block cap = ModPatchBiomes.DUSKCAP.get();
        for (LevelChunkSection s : c.getSections()) if (!s.hasOnlyAir() && s.maybeHas(st -> st.is(cap))) return true;
        return false;
    }

    private static void tick(ServerLevel level) {
        int every = EndOverhaulConfig.mushroomGlowCheckInterval();
        if (every > 0 && level.getGameTime() % every == 0)
            for (long k : TRACKED) if (QUEUED.add(k)) PENDING.add(k);
        int budget = EndOverhaulConfig.mushroomGlowChunksPerTick();
        for (int n = 0; n < budget; n++) {
            Long k = PENDING.poll();
            if (k == null) return;
            QUEUED.remove(k);
            int cx = ChunkPos.getX(k), cz = ChunkPos.getZ(k);
            if (!TRACKED.contains(k) || !level.hasChunk(cx, cz)) continue;
            LevelChunk c = level.getChunk(cx, cz);
            if (!holdsCaps(c)) {
                TRACKED.remove(k);
                continue;
            }
            settleChunk(level, c);
        }
    }

    /** Every cap cluster with a block in this chunk takes the state the live life asks for. */
    static void settleChunk(ServerLevel level, LevelChunk c) {
        Block cap = ModPatchBiomes.DUSKCAP.get();
        Set<BlockPos> seen = new java.util.HashSet<>();
        LevelChunkSection[] sections = c.getSections();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int si = 0; si < sections.length; si++) {
            LevelChunkSection s = sections[si];
            if (s.hasOnlyAir() || !s.maybeHas(st -> st.is(cap))) continue;
            int y0 = c.getSectionYFromSectionIndex(si) << 4;
            for (int y = 0; y < 16; y++)
                for (int z = 0; z < 16; z++)
                    for (int x = 0; x < 16; x++) {
                        if (!s.getBlockState(x, y, z).is(cap)) continue;
                        m.set(c.getPos().getMinBlockX() + x, y0 + y, c.getPos().getMinBlockZ() + z);
                        if (seen.contains(m)) continue;
                        seen.addAll(settle(level, m.immutable()));
                    }
        }
    }

    /**
     * The cap cluster (cap blocks joined face, edge or corner, in loaded chunks) holding {@code start} takes the state the
     * live life at its middle asks for, all at once. Returns the cluster's blocks. Public for game tests.
     */
    public static Set<BlockPos> settle(ServerLevel level, BlockPos start) {
        Block cap = ModPatchBiomes.DUSKCAP.get();
        Set<BlockPos> cluster = new java.util.HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(start);
        cluster.add(start);
        int minX = start.getX(), maxX = minX, minZ = start.getZ(), maxZ = minZ;
        while (!open.isEmpty() && cluster.size() < MAX_CLUSTER) {
            BlockPos p = open.poll();
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos q = p.offset(dx, dy, dz);
                        if (cluster.contains(q) || !level.isLoaded(q) || !level.getBlockState(q).is(cap)) continue;
                        cluster.add(q);
                        open.add(q);
                        minX = Math.min(minX, q.getX());
                        maxX = Math.max(maxX, q.getX());
                        minZ = Math.min(minZ, q.getZ());
                        maxZ = Math.max(maxZ, q.getZ());
                    }
        }
        boolean want = DuskcapBlock.glows(Domains.life(level, (minX + maxX + 1) / 2.0, (minZ + maxZ + 1) / 2.0));
        for (BlockPos q : cluster) {
            BlockState st = level.getBlockState(q);
            if (st.is(cap) && st.getValue(DuskcapBlock.LIT) != want) level.setBlock(q, st.setValue(DuskcapBlock.LIT, want), Block.UPDATE_CLIENTS);
        }
        return cluster;
    }
}
