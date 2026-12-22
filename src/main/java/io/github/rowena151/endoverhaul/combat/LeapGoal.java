package io.github.rowena151.endoverhaul.combat;

import io.github.rowena151.endoverhaul.telegraph.Telegraph;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * A leap you can sidestep: it crouches, stops following its target a few ticks before the end (the spot it will come down
 * on lights up and fills until it lands), and springs there. Touching the target in the air is {@link #landed}; coming down without it is
 * {@link #missed}. It takes its turn like any other attack.
 */
public abstract class LeapGoal extends Goal implements WindUp {
    protected final Mob mob;
    private LivingEntity aim;
    private Vec3 spot = Vec3.ZERO;
    /** Counts the crouch down to 0, then the flight below it. */
    private int time;
    private boolean over = true, marked;

    protected LeapGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    /** May it leap at {@code t} now (range, sight, its cooldown)? */
    protected abstract boolean canLeap(@Nullable LivingEntity t);

    /** Has it lost {@code t} (gone, far off, safe)? Asked while it crouches and flies. */
    protected abstract boolean lost(LivingEntity t);

    protected abstract int windup();

    /** Ticks before the spring at which it stops following its target. */
    protected abstract int lock();

    /** Its wind-up begins: clip, sound, cooldown. */
    protected abstract void crouch();

    /** Broken off before it sprang: drop the crouch pose. */
    protected abstract void uncrouch();

    /** Up and away: clip and sound (its speed is set already). */
    protected abstract void sprung();

    /** Upward speed of the spring, blocks per tick. */
    protected abstract double lift();

    /** Radius of the disc that marks where it comes down. */
    protected double markRadius() {
        return 0.8;
    }

    /** Ticks from the spring to the blow, about. */
    protected int flight() {
        return 8;
    }

    /** Ticks in the air after which something holds it up there: longer where gravity is weak, as in a Drift field. */
    private int longest() {
        return (int) Math.clamp(3 * lift() / Math.max(0.001, mob.getGravity()), 40, 400);
    }

    /** Does touching its target in the air end the leap? If not it comes down first, and {@link #missed} is that landing. */
    protected boolean strikesInTheAir() {
        return true;
    }

    protected abstract void landed(LivingEntity t);

    protected abstract void missed();

    /** Its prey got away before it sprang. */
    protected abstract void gaveUp();

    @Override
    public boolean windingUp() {
        return !over;
    }

    @Override
    public boolean canUse() {
        LivingEntity t = mob.getTarget();
        return canLeap(t) && AttackTurns.claim(mob, t, windup() + flight());
    }

    @Override
    public boolean canContinueToUse() {
        return !over;
    }

    @Override
    public boolean isInterruptable() {
        return time > 0; // not in mid-air
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        aim = mob.getTarget();
        spot = aim.position();
        time = windup();
        over = false;
        marked = false;
        mob.getNavigation().stop();
        crouch();
    }

    @Override
    public void stop() {
        if (!over && marked && mob.level() instanceof ServerLevel sl) Telegraph.cancel(sl, mob);
        if (!over && time > 0) uncrouch();
        if (aim != null) AttackTurns.release(mob, aim);
        aim = null;
        over = true;
    }

    @Override
    public void tick() {
        if (over) return;
        if (time > 0) {
            if (lost(aim)) {
                over = true;
                if (marked && mob.level() instanceof ServerLevel sl) Telegraph.cancel(sl, mob);
                gaveUp();
                return;
            }
            if (time > lock()) spot = aim.position();
            if (!marked && time <= Math.max(1, lock()) && mob.level() instanceof ServerLevel sl) {
                marked = true;
                Telegraph.disc(sl, mob, spot, markRadius(), Telegraph.CYAN, time + flight());
            }
            mob.getLookControl().setLookAt(spot.x, spot.y + 0.5, spot.z, 60.0F, 30.0F);
        }
        if (--time > 0) return;
        if (time == 0) {
            mob.setDeltaMovement(ballistic(mob, spot, lift()));
            mob.hasImpulse = true;
            sprung();
            return;
        }
        if (strikesInTheAir() && !lost(aim) && mob.getBoundingBox().inflate(0.35).intersects(aim.getBoundingBox())) {
            over = true;
            landed(aim);
        } else if (time < -3 && (mob.onGround() || mob.isInWater()) || time < -longest()) {
            over = true;
            missed();
        }
    }

    /** The speed that brings {@code mob} down about at {@code spot}: up at {@code lift}, along at what covers the way. */
    public static Vec3 ballistic(Mob mob, Vec3 spot, double lift) {
        Vec3 way = spot.subtract(mob.position());
        double up = lift + Math.max(0, way.y) * 0.12;
        // How far 1 block/tick carries it before it falls back to the spot's height (vanilla's gravity and air drag).
        double y = 0, vy = up, reach = 0, vx = 1;
        for (int i = 0; i < 200 && (vy > 0 || y > way.y); i++) {
            y += vy;
            reach += vx;
            vy = (vy - mob.getGravity()) * 0.98;
            vx *= i == 0 ? 0.546 : 0.91; // it leaves the ground with the ground's drag, not the air's
        }
        return new Vec3(way.x / Math.max(1, reach), up, way.z / Math.max(1, reach));
    }
}
