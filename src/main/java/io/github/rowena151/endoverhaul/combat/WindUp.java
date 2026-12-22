package io.github.rowena151.endoverhaul.combat;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.WrappedGoal;

/** A goal that shows a warning before it strikes. */
public interface WindUp {
    /** Is it showing its warning, or striking, now? */
    boolean windingUp();

    /**
     * Is {@code m} in the middle of an attack? Then its flinch must not play: it would wipe the pose that warns you, and
     * the blow would come from nothing.
     */
    static boolean of(Mob m) {
        for (WrappedGoal g : m.goalSelector.getAvailableGoals())
            if (g.isRunning() && g.getGoal() instanceof WindUp w && w.windingUp()) return true;
        return false;
    }
}
