package io.github.rowena151.endoverhaul.prey;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

/** Holds a creature still (no moving, looking or jumping) while {@code when} is true: a rolled-up Scutter, a dug-in Shardmole. */
public final class HoldStillGoal extends Goal {
    private final Mob mob;
    private final BooleanSupplier when;

    public HoldStillGoal(Mob mob, BooleanSupplier when) {
        this.mob = mob;
        this.when = when;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return when.getAsBoolean();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        mob.getNavigation().stop();
        mob.setDeltaMovement(mob.getDeltaMovement().multiply(0, 1, 0));
    }
}
