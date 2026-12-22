package io.github.rowena151.endoverhaul.stilled;

import io.github.rowena151.endoverhaul.config.StilledConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockEvent;

/** City blocks a player (never a machine) breaks near one of the Stilled: the nearest one remembers it, and comes to put it back. */
public final class StilledEvents {
    private StilledEvents() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, StilledEvents::onBreak); // last: a break another mod stops never counts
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
}
