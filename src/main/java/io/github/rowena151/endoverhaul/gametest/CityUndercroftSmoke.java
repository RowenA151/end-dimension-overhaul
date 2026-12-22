package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.command.LocateUndercrofts;
import io.github.rowena151.endoverhaul.config.UndercroftConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.structure.CityUndercroftPiece;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The trial halls under End Cities, in real terrain: about as many as asked for, and one of each city state built whole. */
final class CityUndercroftSmoke {
    private CityUndercroftSmoke() {}

    private static final int CITIES = 24;

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    static void check(ServerLevel end, ClusterLattice l) {
        if (UndercroftConfig.chance() <= 0) return;
        Cluster c = l.cluster(1, 1);
        int e = l.settings().endScale();
        long t0 = System.nanoTime();
        List<CityUndercroftPiece> all = LocateUndercrofts.near(end, new BlockPos(c.centerX() * e, 64, c.centerZ() * e), CITIES);
        EndOverhaul.LOGGER.info("SMOKE undercrofts: {} under {} cities, {} ms", all.size(), CITIES, (System.nanoTime() - t0) / 1_000_000);
        require(all.size() >= CITIES * UndercroftConfig.chance() * 0.2, "only " + all.size() + " of " + CITIES + " End Cities have an undercroft");
        require(all.size() < CITIES * 0.8, all.size() + " of " + CITIES + " End Cities have an undercroft: they should be a sometimes thing");
        Map<CityState, CityUndercroftPiece> one = new EnumMap<>(CityState.class);
        for (CityUndercroftPiece u : all) one.putIfAbsent(u.endoverhaul$cityState(), u);
        (Boolean.getBoolean("endoverhaul.allUndercrofts") ? all : one.values()).forEach(u -> whole(end, u));
    }

    private static void whole(ServerLevel end, CityUndercroftPiece u) {
        var box = u.getBoundingBox();
        String at = u.endoverhaul$cityState() + " undercroft at " + u.core();
        // Its neighbours too: what they grow must not reach in.
        for (int cx = (box.minX() >> 4) - 1; cx <= (box.maxX() >> 4) + 1; cx++)
            for (int cz = (box.minZ() >> 4) - 1; cz <= (box.maxZ() >> 4) + 1; cz++) end.getChunk(cx, cz, ChunkStatus.FULL, true);
        require(end.getBlockEntity(u.core()) instanceof TrialCoreBlockEntity, "no Trial Core in the " + at);
        var core = (TrialCoreBlockEntity) end.getBlockEntity(u.core());
        require(CityUndercroftPiece.GROUND.equals(core.ground()) && !core.paysKeys(), "the core of the " + at + " has ground " + core.ground() + ", keys " + core.paysKeys());
        require(core.nearestVault(end) != null && core.nearestVault(end).getBlockPos().equals(u.vault()), "no Trial Vault on the dais of the " + at);
        for (double r = 0.05; r < 1; r += 0.3) {
            var t = core.pickTheme(end, r);
            require(t != null && t.biomes().contains(CityUndercroftPiece.GROUND), "the " + at + " picks " + (t == null ? "no theme" : t.id()));
        }
        // The ring its waves stand in is open, and the hall round it is closed.
        BlockPos c = u.core();
        int open = 0, ring = 0, holes = 0, reach = CityUndercroftPiece.REACH, wall = CityUndercroftPiece.HALF + 2;
        // The far end, behind the vault, lies two blocks farther off than the other walls.
        int ix = Integer.signum(u.vault().getX() - c.getX()), iz = Integer.signum(u.vault().getZ() - c.getZ());
        int x0 = -wall + Math.min(0, 2 * ix), x1 = wall + Math.max(0, 2 * ix), z0 = -wall + Math.min(0, 2 * iz), z1 = wall + Math.max(0, 2 * iz);
        for (int dx = x0; dx <= x1; dx++)
            for (int dz = z0; dz <= z1; dz++) {
                double d = Math.hypot(dx, dz);
                if (d >= 3 && d <= reach) {
                    ring++;
                    if (end.getBlockState(c.offset(dx, 0, dz)).isAir() && end.getBlockState(c.offset(dx, 1, dz)).isAir() && !end.getBlockState(c.offset(dx, -1, dz)).isAir()) open++;
                }
                if (end.getBlockState(c.offset(dx, -2, dz)).isAir()) holes++;
                if (dx == x0 || dx == x1 || dz == z0 || dz == z1)
                    for (int y = 0; y < 7; y++) if (end.getBlockState(c.offset(dx, y, dz)).isAir()) holes++;
            }
        require(open >= ring * 0.8, "only " + open + " of " + ring + " spots round the core are open in the " + at);
        require(holes <= 18, holes + " holes in the shell of the " + at); // the way in is fifteen
        // The city keeps its altar: the stair winds round it.
        var post = end.getBlockState(u.post());
        require(post.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ALTAR.get()) || post.is(net.minecraft.world.level.block.Blocks.END_ROD), "on the stair's post of the " + at + " stands " + post);
        // Up the stair on foot.
        var walker = EntityType.ZOMBIE.create(end);
        BlockPos foot = u.foot(), head = u.head();
        walker.moveTo(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5);
        walker.setOnGround(true);
        walker.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(128); // the stair winds farther than a zombie looks
        var path = walker.getNavigation().createPath(head, 0);
        require(path != null && path.canReach(), "no way up the stair of the " + at + " from " + foot + " to " + head + ": " + (path == null ? null : path.getEndNode()));
        walker.discard();
        EndOverhaul.LOGGER.info("SMOKE {}: base floor y {}, {} of {} spots open, {} holes, {} steps up, {} on the post", at, u.head().getY() - 1, open, ring, holes, path.getNodeCount(), post.getBlock());
    }
}
