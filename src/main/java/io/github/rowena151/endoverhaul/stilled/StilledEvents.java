package io.github.rowena151.endoverhaul.stilled;

import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.config.StilledConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * What goes on round the Stilled. City blocks a player (never a machine) breaks near one of the Stilled: the nearest one remembers it, and comes to put it back. And
 * what a monster blows up near a free one somebody led there: it gathers the pieces, so nothing drops, and builds it up again.
 * And who blinks before the eyes of one in irons.
 */
public final class StilledEvents {
    private StilledEvents() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, StilledEvents::onTeleport);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, StilledEvents::onBreak); // last: a break another mod stops never counts
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, StilledEvents::onBlast); // last here too: what another mod keeps whole is not in the list
    }

    /** Who last set out to blink, and in which tick of the server. */
    private static int blinker = -1, blinked = -1;

    /** Whoever blinks, or goes with a pearl, is seen to by those in irons that stand near: once they are really gone. */
    private static void onTeleport(EntityTeleportEvent e) {
        int r = StilledConfig.blinkSeenRange();
        if (r <= 0 || !(e instanceof EntityTeleportEvent.EnderEntity || e instanceof EntityTeleportEvent.EnderPearl) || !(e.getEntity() instanceof LivingEntity who)
                || !(who.level() instanceof ServerLevel sl)) return;
        if (who instanceof Shulker) return; // it sits on, somewhere else: not what they once did
        int now = sl.getServer().getTickCount();
        if (who.getId() == blinker && now == blinked) return; // one that is shot at tries many spots in one tick
        blinker = who.getId();
        blinked = now;
        List<Stilled> near = sl.getEntitiesOfClass(Stilled.class, who.getBoundingBox().inflate(r), s -> s.mayTryToBlink() && s.hasLineOfSight(who));
        if (near.isEmpty()) return;
        Vec3 from = who.position();
        sl.getServer().tell(new TickTask(now, () -> {
            if (who.position().distanceToSqr(from) > 4) near.forEach(s -> s.sawBlink(who.level() == s.level() && s.hasLineOfSight(who) ? who : null));
        }));
    }

    private static void onBreak(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel sl) || e.getPlayer().getAbilities().instabuild || e.getPlayer() instanceof FakePlayer) return;
        remember(sl, e.getPos(), e.getState());
    }

    /** Has the nearest held Stilled whose place this is remember {@code state}, broken at {@code at}. */
    public static boolean remember(ServerLevel level, BlockPos at, BlockState state) {
        int r = StilledConfig.mendRadius();
        if (r <= 0 || !state.is(Stilled.MENDS)) return false;
        Stilled near = null;
        double best = Double.MAX_VALUE;
        for (Stilled s : level.getEntitiesOfClass(Stilled.class, new AABB(at).inflate(r + StilledConfig.homeRadius()), Stilled::mayRemember)) {
            if (!s.keeps(at)) continue;
            double d = s.distanceToSqr(at.getCenter());
            if (d < best) {
                best = d;
                near = s;
            }
        }
        if (near == null) return false;
        near.remember(at, state);
        return true;
    }

    private static void onBlast(ExplosionEvent.Detonate e) {
        Explosion x = e.getExplosion();
        int r = MobUsesConfig.blastMends();
        if (r <= 0 || !(e.getLevel() instanceof ServerLevel sl) || e.getAffectedBlocks().isEmpty() || !(x.getIndirectSourceEntity() instanceof Mob)
                || x.getBlockInteraction() != Explosion.BlockInteraction.DESTROY && x.getBlockInteraction() != Explosion.BlockInteraction.DESTROY_WITH_DECAY) return;
        List<Stilled> near = sl.getEntitiesOfClass(Stilled.class, new AABB(BlockPos.containing(x.center())).inflate(r + StilledConfig.homeRadius() + 16), s -> s.isAlive() && s.isFree() && EventHooks.canEntityGrief(sl, s));
        if (near.isEmpty()) return;
        Map<BlockPos, Taken> taken = new LinkedHashMap<>();
        Map<Stilled, Integer> each = new HashMap<>();
        List<BlockPos> blown = new ArrayList<>(e.getAffectedBlocks());
        blown.sort(Comparator.comparingInt(BlockPos::getY));
        for (BlockPos p : blown) {
            BlockState state = sl.getBlockState(p);
            if (!buildsBack(sl, p, state)) continue;
            Stilled best = null;
            for (Stilled s : near) if (s.rebuilds(p, each.getOrDefault(s, 0)) && (best == null || s.home().distSqr(p) < best.home().distSqr(p))) best = s;
            if (best == null) continue;
            each.merge(best, 1, Integer::sum);
            taken.put(p.immutable(), new Taken(state, best));
        }
        e.getAffectedBlocks().removeAll(taken.keySet());
        // They go once the blast is over: until then they still shelter whoever stands behind them.
        if (!taken.isEmpty()) sl.getServer().tell(new TickTask(sl.getServer().getTickCount(), () -> take(sl, taken)));
    }

    /** A block of a blast, and who gathers it. */
    private record Taken(BlockState state, Stilled by) {}

    private static void take(ServerLevel level, Map<BlockPos, Taken> taken) {
        taken.entrySet().removeIf(t -> !level.isLoaded(t.getKey()) || level.getBlockState(t.getKey()) != t.getValue().state());
        // All of them at once and only then a word to what stands round them, or one would drop as the next goes from under it.
        BlockState air = Blocks.AIR.defaultBlockState();
        taken.forEach((p, t) -> {
            if (t.by().isAlive() && !t.by().isRemoved()) t.by().gather(p, t.state());
            else Block.dropResources(t.state(), level, p); // the blast was the end of it
            level.setBlock(p, air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        });
        for (BlockPos p : taken.keySet()) {
            level.blockUpdated(p, Blocks.AIR);
            air.updateNeighbourShapes(level, p, Block.UPDATE_ALL);
        }
    }

    /** Plain building blocks and ground: nothing that holds things, burns off, is one half of a pair, or needs something to stand or hang on (it could not stand high over the world). */
    private static boolean buildsBack(ServerLevel level, BlockPos p, BlockState s) {
        return !s.isAir() && s.getFluidState().isEmpty() && !s.hasBlockEntity() && s.blocksMotion() && s.getDestroySpeed(level, p) >= 0 && !s.is(Stilled.LEAVES)
                && s.canSurvive(level, p.atY(level.getMaxBuildHeight() + 8))
                && !s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && !s.hasProperty(BlockStateProperties.BED_PART) && !s.hasProperty(BlockStateProperties.EXTENDED);
    }
}
