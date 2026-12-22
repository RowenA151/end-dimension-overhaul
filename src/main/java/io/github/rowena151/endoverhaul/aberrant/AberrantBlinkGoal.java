package io.github.rowena151.endoverhaul.aberrant;

import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.config.AberrantConfig;
import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * The Aberrant's two moves on a hunted player (audit 2 ticket E): the shriek when it is due and a player it would
 * darken is close, else the telegraphed blink-strike when the player is in range and in sight. While a move plays out
 * (marking, dazed, wailing) this goal holds the Aberrant still, so its tells are honest: it never moves mid-wind-up.
 * The moves themselves run in {@link Aberrant}, so tests and commands can start them without this goal.
 */
public class AberrantBlinkGoal extends Goal {
    private final Aberrant a;

    public AberrantBlinkGoal(Aberrant a) {
        this.a = a;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (a.mood() != Aberrant.NONE) return true;
        LivingEntity t = a.getTarget();
        if (!a.huntable(t)) return false;
        if (AberrantConfig.shriek() && t instanceof net.minecraft.world.entity.player.Player && a.shriekReady() && !a.shriekVictims().isEmpty()) {
            a.beginShriek();
            return true;
        }
        if (!AberrantConfig.blinkStrike() || !a.blinkReady() || !a.onGround()) return false;
        if (!AberrantRules.inBlinkRange(a.distanceTo(t), AberrantConfig.blinkMinRange(), AberrantConfig.blinkMaxRange())) return false;
        if (!a.getSensing().hasLineOfSight(t)) return false;
        if (!AttackTurns.claim(a, t, AberrantConfig.blinkWindup())) return false;
        if (a.beginBlink(t)) return true;
        AttackTurns.release(a, t);
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return a.mood() != Aberrant.NONE;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        a.getNavigation().stop();
    }
}
