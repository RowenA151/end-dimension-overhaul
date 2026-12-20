package io.github.rowena151.endoverhaul.ground;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModGround;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/** Dragon fire blackens End Stone (Claude's call, accepted 2026-12-16): where a dragon fireball lands, End Stone turns Scorched. */
public final class Scorching {
    private Scorching() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Scorching::onImpact);
    }

    private static void onImpact(ProjectileImpactEvent e) {
        if (!(e.getProjectile() instanceof DragonFireball ball) || !(ball.level() instanceof ServerLevel level)) return;
        if (!net.neoforged.neoforge.event.EventHooks.canEntityGrief(level, ball.getOwner())) return; // mobGriefing off: no marks
        scorch(level, e.getRayTraceResult().getLocation());
    }

    /**
     * Turns the open End Stone (air above it, so nothing rooted in it is uprooted) within {@code fireballScorchRadius} of
     * {@code at} to Scorched End Stone; returns how many.
     */
    public static int scorch(ServerLevel level, Vec3 at) {
        return scorch(level, at, EndOverhaulConfig.fireballScorchRadius());
    }

    /** As {@link #scorch(ServerLevel, Vec3)}, within {@code r} blocks (a Dragon Storm's lightning). */
    public static int scorch(ServerLevel level, Vec3 at, double r) {
        if (r <= 0) return 0;
        int n = 0, ri = (int) Math.ceil(r);
        BlockPos c = BlockPos.containing(at);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-ri, -ri, -ri), c.offset(ri, ri, ri))) {
            if (p.getCenter().distanceToSqr(at) > r * r || !level.getBlockState(p).is(Blocks.END_STONE)
                    || !level.getBlockState(p.above()).isAir()) continue;
            level.setBlockAndUpdate(p, ModGround.SCORCHED_END_STONE.get().defaultBlockState());
            n++;
        }
        return n;
    }
}
