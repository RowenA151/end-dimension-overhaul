package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.command.LocateUndercrofts;
import io.github.rowena151.endoverhaul.config.UndercroftConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.structure.CityUndercroft;
import io.github.rowena151.endoverhaul.structure.CityUndercroftPiece;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The small dungeons under End Cities, in real terrain: about as many as asked for, no two alike, and one of each city state and chamber built whole. */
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
        List<CityUndercroft> all = LocateUndercrofts.near(end, new BlockPos(c.centerX() * e, 64, c.centerZ() * e), CITIES);
        // and halfway to the next domain, where the cities have decayed
        Cluster next = l.cluster(2, 2);
        List<CityUndercroft> far = LocateUndercrofts.near(end, new BlockPos((c.centerX() + next.centerX()) / 2 * e, 64, (c.centerZ() + next.centerZ()) / 2 * e), CITIES);
        Map<String, CityUndercroft> kinds = new TreeMap<>(), states = new TreeMap<>();
        int two = 0;
        List<CityUndercroft> both = new ArrayList<>(all);
        both.addAll(far);
        for (CityUndercroft u : both) {
            states.putIfAbsent(u.state().name(), u);
            kinds.putIfAbsent(u.chamber().chamber().name(), u);
            if (u.rooms().stream().filter(r -> r.chamber() != null).count() > 1) two++;
        }
        EndOverhaul.LOGGER.info("SMOKE undercrofts: {} under {} cities of a domain, {} under as many outside, states {}, {} with two chambers, chambers {}, {} ms", all.size(), CITIES, far.size(), states.keySet(), two, kinds.keySet(), (System.nanoTime() - t0) / 1_000_000);
        require(all.size() >= CITIES * UndercroftConfig.chance() * 0.2, "only " + all.size() + " of " + CITIES + " End Cities have an undercroft");
        require(all.size() < CITIES * 0.8, all.size() + " of " + CITIES + " End Cities have an undercroft: they should be a sometimes thing");
        require(kinds.size() > 1 || all.size() < 4, "all " + both.size() + " undercrofts lead to a " + kinds.keySet());
        var some = new java.util.LinkedHashSet<>(states.values());
        some.addAll(kinds.values());
        List<String> bad = new ArrayList<>();
        for (CityUndercroft u : Boolean.getBoolean("endoverhaul.allUndercrofts") ? both : some) {
            String wrong = wrong(end, u);
            if (wrong != null) bad.add(wrong);
            EndOverhaul.LOGGER.info("SMOKE {} undercroft at {}: {}: {}", u.state(), u.head().toShortString(), u.rooms().stream().map(r -> r.chamber() == null ? r.kind().name() : r.chamber().name()).toList(), wrong == null ? "whole" : wrong);
        }
        require(bad.isEmpty(), bad.size() + " undercrofts are not whole: " + bad);
    }

    private static String wrong(ServerLevel end, CityUndercroft u) {
        BlockPos head = u.head();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) end.getChunk((head.getX() >> 4) + x, (head.getZ() >> 4) + z);
        // down the stair, through every doorway, to every vault and core
        String wrong = TrialHallsSmoke.wrong(end, u.state() + " undercroft", CityUndercroftPiece.GROUND, false, u.rooms(), head);
        if (wrong != null) return wrong;
        String at = u.state() + " undercroft at " + head.toShortString();
        var core = (TrialCoreBlockEntity) end.getBlockEntity(u.core());
        for (double r = 0.05; r < 1; r += 0.3) {
            var t = core.pickTheme(end, r);
            if (t == null || !t.biomes().contains(CityUndercroftPiece.GROUND)) return "the " + at + " picks " + (t == null ? "no theme" : t.id());
        }
        // nothing reaches in from outside: every room's walls, floor and ceiling hold, but for its doorways
        for (CityUndercroftPiece room : u.rooms()) {
            if (room.kind() == TrialHalls.Kind.STAIR) continue;
            var b = room.inside();
            int holes = 0;
            for (BlockPos p : BlockPos.betweenClosed(b.minX() - 1, b.minY() - 1, b.minZ() - 1, b.maxX() + 1, b.maxY() + 1, b.maxZ() + 1))
                if (!b.isInside(p) && !u.open(p) && !end.getBlockState(p).isSolid()) {
                    // a niche or a broken pane has its back wall behind it
                    BlockPos behind = p.offset(Integer.signum(p.getX() - Mth.clamp(p.getX(), b.minX(), b.maxX())), Integer.signum(p.getY() - Mth.clamp(p.getY(), b.minY(), b.maxY())),
                            Integer.signum(p.getZ() - Mth.clamp(p.getZ(), b.minZ(), b.maxZ())));
                    if (!end.getBlockState(behind).isSolid() && !(u.state() == CityState.DECAYING && room.chamber() != null && p.getY() > b.maxY() && pocket(end, b, p))) holes++;
                }
            if (holes > 0) return at + ": " + holes + " holes round its " + (room.chamber() == null ? room.kind() : room.chamber());
        }
        // The city keeps its altar: the stair winds round it.
        var post = end.getBlockState(u.post());
        if (!post.is(ModEnchanting.VOID_ALTAR.get()) && !post.is(Blocks.END_ROD)) return "on the stair's post of the " + at + " stands " + post;
        // A creature finds its way up the stair.
        var walker = EntityType.ZOMBIE.create(end);
        BlockPos foot = u.foot();
        walker.moveTo(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5);
        walker.setOnGround(true);
        walker.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(128); // the stair winds farther than a zombie looks
        var path = walker.getNavigation().createPath(head, 0);
        walker.discard();
        // The search may run out of steps just as it finds the head: a path that ends there has reached it all the same.
        return path != null && (path.canReach() || path.getEndNode() != null && path.getEndNode().asBlockPos().equals(head)) ? null : "no way up the stair of the " + at + " from " + foot + " to " + head + ": " + (path == null ? null : path.getEndNode());
    }

    /** Where a dead city's roof has come down there is a hollow over the room: closed on every side, a few blocks high. */
    private static boolean pocket(ServerLevel end, BoundingBox room, BlockPos from) {
        Set<BlockPos> seen = new HashSet<>(Set.of(from));
        Deque<BlockPos> open = new ArrayDeque<>(seen);
        while (!open.isEmpty()) {
            BlockPos p = open.poll();
            if (p.getY() > room.maxY() + 3 || seen.size() > 40) return false;
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (!room.isInside(q) && !end.getBlockState(q).isSolid() && seen.add(q)) open.add(q);
            }
        }
        return true;
    }
}
