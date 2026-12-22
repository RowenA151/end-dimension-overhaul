package io.github.rowena151.endoverhaul.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What flies without gravity drops when it dies: its body falls to the floor while its death clip lays it over
 * (scripts/models/serpent_stage.py), lies there a moment, and only then goes. One for each creature; server only.
 */
public final class DyingFall {
    /** Ticks it lies where it came down, and the longest it may take to come down at all (over the void it never does). */
    private static final int LIES = 16, LONGEST = 60;
    private static final double PULL = 0.06, FASTEST = -1.2;
    private int landed = -1;
    private double from = Double.NaN;

    /** Each tick of its death: moves {@code e}, and says whether its body goes now. {@code clip}: its death clip's ticks. */
    public boolean tick(Mob e, int clip) {
        if (!e.isEffectiveAi()) return e.deathTime >= clip; // held still by NoAI: it cannot fall
        if (Double.isNaN(from)) from = e.getY();
        if (!e.onGround()) landed = -1; // off a ledge, or the floor went: it falls on
        else if (landed < 0) {
            landed = e.deathTime;
            if (e.level() instanceof ServerLevel level && from - e.getY() > 0.75) dust(level, e);
            from = e.getY();
        }
        Vec3 v = e.getDeltaMovement();
        // Always a little downward, on the floor too: that is what keeps it there.
        e.setDeltaMovement(v.x * 0.9, Math.max(FASTEST, v.y - PULL), v.z * 0.9);
        return landed >= 0 ? e.deathTime >= Math.max(clip, landed + LIES) : e.deathTime >= clip + LONGEST;
    }

    private static void dust(ServerLevel level, LivingEntity e) {
        BlockPos under = e.getOnPos();
        BlockState ground = level.getBlockState(under);
        if (ground.isAir()) return;
        double wide = e.getBbWidth() * 0.6;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), e.getX(), e.getY() + 0.1, e.getZ(), 30, wide, 0.05, wide, 0.12);
    }
}
