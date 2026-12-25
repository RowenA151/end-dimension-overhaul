package io.github.rowena151.endoverhaul.family;

import java.util.EnumSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;

/** For one that finds its way by its navigation: to its mate, to food in a hand, or after a grown one ({@link Family#toward}). */
public class FamilyGoal extends Goal {
    private final PathfinderMob mob;
    private final double speed;
    private int again;

    public FamilyGoal(PathfinderMob mob, double speed) {
        this.mob = mob;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** Asked each time: goals are made before the creature has its family. */
    private Entity toward() {
        Family f = Family.of(mob);
        return f == null ? null : f.toward();
    }

    /** Courting, it waits for its mate where it stands rather than wander off. */
    private boolean courting() {
        Family f = Family.of(mob);
        return f != null && f.mate() != null;
    }

    @Override
    public boolean canUse() {
        return toward() != null || courting();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        again = 0;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        Entity to = toward();
        if (to == null) {
            mob.getNavigation().stop();
            to = Family.of(mob).mate();
            if (to != null) mob.getLookControl().setLookAt(to, 30, 40);
            return;
        }
        mob.getLookControl().setLookAt(to, 30, 40);
        if (--again > 0) return;
        again = adjustedTickDelay(10);
        mob.getNavigation().moveTo(to, speed);
    }
}
