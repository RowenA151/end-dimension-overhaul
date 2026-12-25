package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.HushedConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.terrain.DeepLayer;
import io.github.rowena151.endoverhaul.under.HushedShoals;
import io.github.rowena151.endoverhaul.under.SunkRing;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The smoke test's check of the Hushed Shoals (2026-12-22): the nearest shoal in one wears sculk, in its biome. */
public final class HushedShoalsSmoke {
    private HushedShoalsSmoke() {}

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    /** The shoal nearest the spawn Eyrie, at least {@code minRadius} wide, that lies wholly in the Hushed Shoals; null within 60 cells. */
    @Nullable
    public static DeepLayer.Slab nearest(ClusterLattice l, double minRadius) {
        DeepLayer layer = DeepLayerDensity.layer(l);
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale(), cell = layer.settings().cell(), ox = Math.floorDiv(c0.centerX() * e, cell), oz = Math.floorDiv(c0.centerZ() * e, cell);
        for (int r = 0; r < 60; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    DeepLayer.Slab s = layer.slab(ox + dx, oz + dz);
                    if (s == null || s.r() < minRadius) continue;
                    boolean in = hushed(l, (int) s.x(), (int) s.z());
                    for (int k = 0; k < 8 && in; k++) in = hushed(l, (int) (s.x() + Math.cos(k * Math.PI / 4) * s.r()), (int) (s.z() + Math.sin(k * Math.PI / 4) * s.r()));
                    if (in) return s;
                }
        return null;
    }

    /** Whether the biome at the shoals' height here is the Hushed Shoals: the Hanging Waters and the Bone Shoals go before it where they meet. */
    private static boolean hushed(ClusterLattice l, int x, int z) {
        return HushedShoals.in(l, x, z) && !io.github.rowena151.endoverhaul.worldgen.HangingWatersSource.wet(l, x, z) && !io.github.rowena151.endoverhaul.worldgen.DragonfallSource.in(l, x, z);
    }

    /** The sunk ring nearest the spawn Eyrie, or null within {@code reach} blocks. */
    @Nullable
    public static SunkRing.Site nearestRing(ClusterLattice l, int reach) {
        Cluster c0 = l.cluster(0, 0);
        int e = l.settings().endScale();
        return SunkRing.nearest(l, c0.centerX() * e, c0.centerZ() * e, reach);
    }

    /** A ring stands where the maths puts it, whole across its chunks: urns, catalyst, a level floor and fangs over it. */
    private static void ring(ServerLevel end, ClusterLattice l) {
        if (HushedConfig.ringChance() <= 0) return;
        SunkRing.Site s = nearestRing(l, 1500);
        require(s != null, "no sunk ring within 1500 blocks");
        int r = SunkRing.REACH, bricks = 0;
        for (int cx = (s.x() - r) >> 4; cx <= (s.x() + r) >> 4; cx++) for (int cz = (s.z() - r) >> 4; cz <= (s.z() + r) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        String where = " in the sunk ring at " + s.heart().toShortString();
        require(end.getBlockState(s.heart()).is(Blocks.SCULK_CATALYST), "no catalyst" + where);
        int urns = 0;
        for (BlockPos p : BlockPos.betweenClosed(s.heart().offset(-r, 0, -r), s.heart().offset(r, 7, r)))
            if (end.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.DecoratedPotBlockEntity u && u.getLootTable() != null) urns++;
        require(urns >= 3 && urns >= s.urns().size() - 1, "only " + urns + " urns with loot of " + s.urns().size() + where);
        for (BlockPos p : BlockPos.betweenClosed(s.heart().offset(-3, 0, -1), s.heart().offset(3, 0, 1)))
            require(end.getBlockState(p).isSolidRender(end, p), "a hole at " + p.toShortString() + where);
        for (BlockPos p : BlockPos.betweenClosed(s.heart().offset(-r, 3, -r), s.heart().offset(r, 14, r))) if (end.getBlockState(p).is(ModGround.VOID_SLATE_BRICKS.get())) bricks++;
        require(bricks > 60, "only " + bricks + " bricks" + where);
        // The Gathered is called here (boss/BossCalls): a shard hangs free at each of the seven places, and there is room for it to get up
        require(new java.util.HashSet<>(s.places()).size() == 7, "two of the seven share a place" + where);
        for (BlockPos p : s.places()) require(end.getBlockState(p).getCollisionShape(end, p).isEmpty(), "the place at " + p.toShortString() + " is inside " + end.getBlockState(p) + where);
        var room = io.github.rowena151.endoverhaul.registry.ModBosses.THE_GATHERED.get().getDimensions().makeBoundingBox(s.heart().above().getBottomCenter());
        require(end.noBlockCollision(null, room.deflate(0.05)), "no room for The Gathered" + where);
        int slabs = 0;
        StringBuilder gone = new StringBuilder();
        for (BlockPos p : s.trail()) {
            int before = slabs;
            end.getChunk(p.getX() >> 4, p.getZ() >> 4, ChunkStatus.FULL, true);
            for (int y = -3; y <= 3; y++) if (end.getBlockState(p.above(y)).is(Blocks.END_STONE_BRICK_SLAB)) slabs++;
            if (slabs == before) gone.append(' ').append(p.toShortString()).append(": ").append(java.util.stream.IntStream.rangeClosed(-3, 3).mapToObj(y -> end.getBlockState(p.above(y)).getBlock().getDescriptionId()).toList());
        }
        require(HushedConfig.ringTrail() < 10 || s.trail().size() >= 2, "no slabs lead away" + where);
        require(slabs * 3 >= s.trail().size() * 2, "only " + slabs + " slabs lead away, of " + s.trail().size() + where + ", instead" + gone);
        EndOverhaul.LOGGER.info("SMOKE {} slabs lead away from the sunk ring", slabs);
        EndOverhaul.LOGGER.info("SMOKE sunk ring at {} with {} bricks over its floor and {} urns", s.heart().toShortString(), bricks, urns);
    }

    public static void check(ServerLevel end, ClusterLattice l) {
        if (HushedConfig.share() <= 0) return;
        DeepLayer.Slab s = nearest(l, 12);
        require(s != null, "no shoal in the Hushed Shoals within 60 cells");
        int x = (int) s.x(), z = (int) s.z(), sculk = 0;
        for (int cx = (x - 10) >> 4; cx <= (x + 10) >> 4; cx++) for (int cz = (z - 10) >> 4; cz <= (z + 10) >> 4; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        for (BlockPos p : BlockPos.betweenClosed(x - 10, (int) s.top() - 24, z - 10, x + 10, (int) s.top() + 6, z + 10)) if (end.getBlockState(p).is(Blocks.SCULK)) sculk++;
        require(sculk > 60, "only " + sculk + " sculk on the hushed shoal at " + x + " " + z);
        require(end.getBiome(new BlockPos(x, (int) s.top(), z)).is(UnderBiomes.HUSHED_KEY), "the hushed shoal's biome is wrong");
        ring(end, l);
        EndOverhaul.LOGGER.info("SMOKE hushed shoal at {} {} with {} sculk", x, z, sculk);
    }
}
