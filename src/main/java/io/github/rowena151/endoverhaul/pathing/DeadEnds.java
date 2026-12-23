package io.github.rowena151.endoverhaul.pathing;

import io.github.rowena151.endoverhaul.config.DeadEndConfig;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Creatures of the End that can't walk to where they want to be remember it. The game's search goes through a thousand
 * blocks before it gives up, and an angry creature asks again every second or oftener: 80 Endermen round a player on a
 * pillar took half of the server's time with nothing but that. Now an answer of "no way" holds for a while
 * ({@link DeadEndConfig}), and only as long as it must still be true:
 * <ul>
 * <li>its foe stands on a {@link Perch}, which nothing can walk onto, and no block near it has changed, and it is still as near to them as it can come; or</li>
 * <li>it stands on the same block as when it asked, its foe too, and no block near either has changed (for a quarter of that time: a boat may move away, land may load).</li>
 * </ul>
 * It gets the way it was given before, as near as it can come, so it moves, throws, blinks and strikes as ever, and goes
 * up as soon as there is a way up. A way that does lead there is never remembered. Server thread only.
 */
public final class DeadEnds {
    private DeadEnds() {}

    /** Held by each creature's navigation ({@code PathNavigationDeadEndMixin}). */
    public interface Mind {
        @Nullable
        NoWay endoverhaul$noWay();

        void endoverhaul$noWay(@Nullable NoWay way);
    }

    /** The last search, which didn't get there. */
    public record NoWay(BlockPos from, BlockPos to, int accuracy, List<Node> nodes, Perch perch, long asked, long until, int change) {
        /** Is where it leads as near to {@code now} as it was to where its foe stood then? */
        private boolean asNear(BlockPos now) {
            BlockPos end = nodes.get(nodes.size() - 1).asBlockPos();
            return Math.sqrt(end.distSqr(now)) <= Math.sqrt(end.distSqr(to)) + Perch.SLACK;
        }

        private Path from(int node, BlockPos target) {
            return new Path(new ArrayList<>(nodes.subList(node, nodes.size())), target, false);
        }
    }

    private static final int CHANGES = 64, AROUND = 48, MOST_PERCHES = 128;
    /** Searches answered from memory so far, made short, and made in full, for the tests. */
    public static long remembered, shortened, searched;
    /** Test hook: every search is made in full. */
    public static boolean off;

    @Nullable private static ServerLevel of;
    private static final Long2ObjectOpenHashMap<Perch> PERCHES = new Long2ObjectOpenHashMap<>();
    private static final List<Perch> ALL = new ArrayList<>();
    /** The last blocks that changed to another, or their shape, the oldest overwritten first. */
    private static final long[] CHANGED = new long[CHANGES];
    private static int changes;

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> forget(null));
    }

    private static void forget(@Nullable ServerLevel now) {
        of = now;
        PERCHES.clear();
        ALL.clear();
        changes = 0;
    }

    /** One search of a creature that walks: {@code search}'s answer, or the one it was given before if that must still hold. */
    @Nullable
    public static Path find(Mind mind, Mob mob, Set<BlockPos> targets, int accuracy, Function<Set<BlockPos>, Path> search) {
        if (targets.size() != 1 || !(mob.level() instanceof ServerLevel level) || level.dimension() != Level.END || off || DeadEndConfig.searchAgain() == 0) return search.apply(targets);
        if (of != level) forget(level);
        long now = level.getGameTime();
        BlockPos to = targets.iterator().next();
        NoWay known = mind.endoverhaul$noWay();
        if (known != null && now >= known.asked && now < known.until) {
            int node = still(known, mob, to, accuracy);
            if (node >= 0) {
                remembered++;
                return known.from(node, to);
            }
        }
        Perch perch = perch(level, mob, to, now, false);
        boolean below = perch != null && perch.stands() && !perch.carries(mob);
        // others have found the places nearest to it: the way to the closest of those is a short search
        BlockPos foot = below && accuracy <= 1 ? perch.foot(mob.blockPosition(), to) : null;
        Path path = foot == null ? null : search.apply(Set.of(foot));
        if (path != null && path.canReach() && path.getNodeCount() > 0) {
            shortened++;
            path = new Path(nodes(path), to, false);
        } else {
            searched++;
            path = search.apply(targets);
        }
        if (path == null || path.canReach() || path.getNodeCount() == 0) {
            if (known != null && (to.equals(known.to) || known.perch != null && known.perch.holds(to))) mind.endoverhaul$noWay(null);
            return path;
        }
        // a stroll that came to nothing doesn't make it forget its foe
        LivingEntity foe = mob.getTarget();
        if (known != null && now < known.until && foe != null && foe.blockPosition().closerThan(known.to, 4) && !foe.blockPosition().closerThan(to, 4)) return path;
        if (perch == null) {
            perch = perch(level, mob, to, now, true);
            below = perch != null && perch.stands() && !perch.carries(mob);
        }
        if (below && foot == null) perch.addFoot(path.getEndNode().asBlockPos(), to);
        mind.endoverhaul$noWay(new NoWay(mob.blockPosition(), to.immutable(), accuracy, nodes(path), perch, now, now + DeadEndConfig.searchAgain(), changes));
        return path;
    }

    private static List<Node> nodes(Path path) {
        List<Node> nodes = new ArrayList<>(path.getNodeCount());
        for (int i = 0; i < path.getNodeCount(); i++) nodes.add(path.getNode(i));
        return nodes;
    }

    /** Where on its old way it stands if that is still as near as it can come, else -1. */
    private static int still(NoWay w, Mob mob, BlockPos to, int accuracy) {
        BlockPos at = mob.blockPosition();
        if (w.perch != null && w.perch.stands() && accuracy <= 1 && w.perch.holds(to) && !w.perch.carries(mob) && w.asNear(to)) {
            int best = -1;
            double least = 2.01; // the next block, diagonally at most: from further off there may be a wall between
            for (int i = 0; i < w.nodes.size(); i++) {
                Node n = w.nodes.get(i);
                double dx = n.x - at.getX(), dy = n.y - at.getY(), dz = n.z - at.getZ(), d = dx * dx + dy * dy + dz * dz;
                if (d <= least) { // the furthest along of the nearest
                    least = d;
                    best = i;
                }
            }
            if (best >= 0) return best;
        }
        return mob.level().getGameTime() < w.asked + DeadEndConfig.searchAgain() / 4 && accuracy <= w.accuracy && at.equals(w.from) && to.equals(w.to) && !changedSince(w.change, at, to) ? 0 : -1;
    }

    /** The perch {@code to} is on, or what is known of it: that it is none. Null if not known yet (unless {@code look}) or if it means nothing to {@code mob}. */
    @Nullable
    private static Perch perch(ServerLevel level, Mob mob, BlockPos to, long now, boolean look) {
        int most = DeadEndConfig.perchBlocks();
        if (most == 0 || mob.getBbWidth() >= 1 || mob.maxUpStep() > 1.125 || mob.getMaxFallDistance() > Perch.DROP) return null; // it may get where others can't
        Perch p = PERCHES.get(to.asLong());
        if (p != null && now >= p.made && now < p.made + DeadEndConfig.searchAgain()) return p;
        if (!look) return null;
        // nobody's memory of one reaches further back than twice as long as it is good for
        ALL.removeIf(old -> now >= old.made + 2L * DeadEndConfig.searchAgain() || now < old.made);
        if (ALL.size() >= MOST_PERCHES) {
            for (Perch old : ALL) old.shatter();
            ALL.clear();
        }
        PERCHES.clear();
        for (Perch old : ALL) list(old);
        p = Perch.round(level, to, most, now);
        ALL.add(p);
        list(p);
        return p;
    }

    private static void list(Perch p) {
        for (long at : p.blocks()) PERCHES.put(at, p);
    }

    /** A creature asked at most {@code ticks} ago for a way to {@code t}, who stood within three blocks of where they stand now, and there was none: the way it got, else null. */
    @Nullable
    public static Path lately(Mob mob, LivingEntity t, int ticks) {
        NoWay w = mob.getNavigation() instanceof Mind m ? m.endoverhaul$noWay() : null;
        if (w == null || of != mob.level() || !w.to.closerThan(t.blockPosition(), 3)) return null;
        long ago = mob.level().getGameTime() - w.asked;
        return ago >= 0 && ago < ticks ? w.from(0, w.to) : null;
    }

    /** A block has changed. Called for every one in the End, whatever changed it. */
    public static void changed(ServerLevel level, BlockPos pos, BlockState before, BlockState after) {
        if (of != level || before == after || before.getBlock() == after.getBlock() && before.getFluidState() == after.getFluidState()
                && before.getCollisionShape(level, pos) == after.getCollisionShape(level, pos)) return;
        CHANGED[changes++ & CHANGES - 1] = pos.asLong();
        for (int i = ALL.size() - 1; i >= 0; i--) if (ALL.get(i).changed(pos)) {
            ALL.remove(i).blocks().forEach(PERCHES::remove);
        }
    }

    /** Has a block near either of these changed since the {@code since}th change? */
    private static boolean changedSince(int since, BlockPos a, BlockPos b) {
        if (changes - since > CHANGES || changes < since) return true; // more than it can tell
        if (changes == since) return false;
        BoundingBox near = BoundingBox.fromCorners(a, b).inflatedBy(AROUND);
        for (int i = since; i < changes; i++) if (near.isInside(BlockPos.of(CHANGED[i & CHANGES - 1]))) return true;
        return false;
    }
}
