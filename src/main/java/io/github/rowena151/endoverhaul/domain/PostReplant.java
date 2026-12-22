package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.worldgen.ChainPostFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * A living domain's Chain Posts come back (docs/04, "free to fly in, until the dragon replants them"; docs/05, a
 * resummoned domain's posts hold). The dragon replants in person as it flies over a chunk that lost its post
 * ({@link io.github.rowena151.endoverhaul.dragon.ClusterDragon#replantBelow}); as a fallback the domain replants on a
 * timer too: every few minutes, around each player in a living domain whose dragon has not replanted within that
 * interval, one nearby chunk that has lost its post gets it back. A resummon replants every loaded chunk in view at once. Which chunks hold a post is the feature's own fixed per-chunk set
 * ({@link ChainPostFeature#holdsPost}), so replanting restores the domain rather than filling it.
 */
public final class PostReplant {
    private PostReplant() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (!(e.getLevel() instanceof ServerLevel end) || end.dimension() != Level.END) return;
            int every = EndOverhaulConfig.postReplantInterval();
            if (every <= 0 || end.getGameTime() % every != 0) return;
            for (ServerPlayer p : end.players()) if (!p.isSpectator()) tick(end, p.blockPosition());
        });
    }

    /** One replant near {@code near}: a random one of the loaded chunks around it that has lost its post. */
    public static BlockPos tick(ServerLevel end, BlockPos near) {
        var c = Domains.activeAt(end, near.getX(), near.getZ());
        if (c == null) return null;
        // the dragon's own replanting stands in for the timer while it keeps at it
        var dragon = io.github.rowena151.endoverhaul.dragon.ClusterFights.find(end, c.key());
        if (dragon != null && dragon.replantedWithin(EndOverhaulConfig.postReplantInterval())) return null;
        int r = EndOverhaulConfig.postReplantChunks();
        java.util.List<ChunkPos> missing = new java.util.ArrayList<>();
        for (int cx = (near.getX() >> 4) - r; cx <= (near.getX() >> 4) + r; cx++)
            for (int cz = (near.getZ() >> 4) - r; cz <= (near.getZ() >> 4) + r; cz++)
                if (lostPost(end, c, cx, cz)) missing.add(new ChunkPos(cx, cz));
        java.util.Collections.shuffle(missing, new java.util.Random(end.random.nextLong()));
        for (ChunkPos at : missing) {
            BlockPos placed = plant(end, at);
            if (placed != null) return placed;
        }
        return null;
    }

    /**
     * On a resummon: every loaded chunk of the domain within view of a player in it, or of the perch, that has lost
     * its post gets it back. Bounded by what can be loaded, never by the domain's size.
     */
    public static int burst(ServerLevel end, Cluster c, BlockPos perch) {
        // At least the replanting reach: chunks the arena and nearby tickets keep loaded count too.
        int view = Math.max(end.getServer().getPlayerList().getViewDistance() + 1, EndOverhaulConfig.postReplantChunks());

        java.util.Set<Long> seen = new java.util.HashSet<>();
        java.util.List<BlockPos> centres = new java.util.ArrayList<>();
        centres.add(perch);
        for (ServerPlayer p : end.players()) centres.add(p.blockPosition());
        int n = 0;
        for (BlockPos centre : centres)
            for (int cx = (centre.getX() >> 4) - view; cx <= (centre.getX() >> 4) + view; cx++)
                for (int cz = (centre.getZ() >> 4) - view; cz <= (centre.getZ() >> 4) + view; cz++) {
                    if (!seen.add(ChunkPos.asLong(cx, cz)) || !lostPost(end, c, cx, cz)) continue;
                    if (plant(end, new ChunkPos(cx, cz)) != null) n++;

                }
        return n;
    }

    /** A loaded chunk of domain {@code c} that should hold a post and has none. */
    public static boolean lostPost(ServerLevel end, Cluster c, int cx, int cz) {
        return lostPost(end, c.main(), cx, cz);
    }

    /** A loaded chunk of domain {@code d} (main or wild) that should hold a post and has none. */
    public static boolean lostPost(ServerLevel end, io.github.rowena151.endoverhaul.lattice.Domain d, int cx, int cz) {
        if (!end.hasChunk(cx, cz)) return false;
        ClusterLattice l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        if (!l.domainAt((cx * 16 + 8.0) / e, (cz * 16 + 8.0) / e).map(d::equals).orElse(false)) return false;
        if (!ChainPostFeature.holdsPost(end.getSeed(), l, cx, cz)) return false;
        return end.getPoiManager().getInChunk(h -> h.is(ModDomain.CHAIN_POST_POI), new ChunkPos(cx, cz), PoiManager.Occupancy.ANY).findAny().isEmpty();
    }

    /** Plants a post on bare End stone in the chunk, clear of anyone standing near; null if no spot was found. */
    public static BlockPos plant(ServerLevel end, ChunkPos chunk) {
        // A newly made chunk's own post is entered in the points of interest a little after the chunk is there, late on a busy
        // server: a dragon flying over it in between would plant a second (Dec 22, seed 1). So ask the blocks as well.
        for (var section : end.getChunk(chunk.x, chunk.z).getSections())
            if (!section.hasOnlyAir() && section.maybeHas(b -> b.is(ModDomain.CHAIN_POST.get())) && holds(section)) return null;
        // Every column, in a random order: a chunk at an island's edge may have only a few spots of ground.
        int start = end.random.nextInt(256), step = 1 + 2 * end.random.nextInt(128); // odd step: visits all 256
        for (int i = 0; i < 256; i++) {
            int k = (start + i * step) & 255;
            int x = chunk.getMinBlockX() + (k & 15), z = chunk.getMinBlockZ() + (k >> 4);
            int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, x, z);
            if (y <= end.getMinBuildHeight() + 1 || io.github.rowena151.endoverhaul.worldgen.EyrieGen.onWildNest(end.getSeed(), x, z, 0)) continue;
            BlockPos pos = new BlockPos(x, y, z);
            // Natural ground only: End stone under it and around it, so a post never lands on something built.
            if (!end.getBlockState(pos).isAir() || !natural(end, pos.below())) continue;
            if (end.getNearestPlayer(x + 0.5, y, z + 0.5, 4, false) != null) continue;
            if (!end.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(1)).isEmpty()) continue;
            end.setBlock(pos, ModDomain.CHAIN_POST.get().defaultBlockState(), Block.UPDATE_ALL);
            end.playSound(null, pos, ModSounds.CHAIN_ANCHOR_READY.get(), SoundSource.BLOCKS, 1.0F, 0.8F);
            return pos;
        }
        return null;
    }

    /** Whether a post really stands in the section (a palette keeps blocks that are gone). */
    private static boolean holds(net.minecraft.world.level.chunk.LevelChunkSection section) {
        for (int i = 0; i < 4096; i++) if (section.getBlockState(i & 15, i >> 8, i >> 4 & 15).is(ModDomain.CHAIN_POST.get())) return true;
        return false;
    }

    private static boolean natural(ServerLevel end, BlockPos ground) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos q = ground.offset(dx, 0, dz);
                if (!end.hasChunk(q.getX() >> 4, q.getZ() >> 4)) return false; // never load a neighbour to look
                var s = end.getBlockState(q);
                if (dx == 0 && dz == 0 ? !ModGround.postGround(s) : !(ModGround.postGround(s) || s.isAir())) return false;
            }
        return true;
    }
}
