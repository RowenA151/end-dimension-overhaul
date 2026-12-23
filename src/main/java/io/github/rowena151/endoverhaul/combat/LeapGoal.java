package io.github.rowena151.endoverhaul.combat;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.Floored;
import io.github.rowena151.endoverhaul.fray.Strays;
import io.github.rowena151.endoverhaul.registry.ModPotions;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * A leap you can sidestep: it crouches, stops following its target a few ticks before the end (its feet dig in and throw
 * the ground out behind it), and springs there. Touching the target in the air is {@link #landed}; coming down without it is
 * {@link #missed}. Another kind of creature it flies into is landed on instead. It takes its turn like any other attack.
 * Weight keeps it on the ground.
 */
public abstract class LeapGoal extends Goal implements WindUp {
    protected final Mob mob;
    private LivingEntity aim;
    private Vec3 spot = Vec3.ZERO;
    /** Counts the crouch down to 0, then the flight below it. */
    private int time;
    private boolean over = true;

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

    /** Broken off before it sprang: drop the crouch pose, or the leap's if it is pushing off. */
    protected abstract void uncrouch();

    /** Its feet are about to push off ({@link Anims#SEEN_AFTER} ticks to go): the clip of its leap, so it is seen as it leaves the ground. */
    protected void pushOff() {}

    /** Up and away: its sound (its speed is set already). */
    protected abstract void sprung();

    /** Upward speed of the spring, blocks per tick. */
    protected abstract double lift();

    /** Each tick of its crouch, {@code left} ticks before the spring: what shows that it comes. {@code dir}: where it will go. */
    protected void brace(ServerLevel level, Vec3 dir, int left) {
        if (left < lock()) Effort.scuff(level, mob, dir, 4);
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

    /** Struck down in mid-leap: as one that missed, unless coming down is itself the blow. */
    protected void struckDown() {
        missed();
    }

    /** Its prey got away before it sprang. */
    protected abstract void gaveUp();

    @Override
    public boolean windingUp() {
        return !over;
    }

    @Override
    public boolean canUse() {
        LivingEntity t = mob.getTarget();
        return !mob.hasEffect(ModPotions.WEIGHT) && !Floored.helpless(mob) && canLeap(t) && AttackTurns.claim(mob, t, windup() + flight());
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
        mob.getNavigation().stop();
        crouch();
    }

    @Override
    public void stop() {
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
                gaveUp();
                return;
            }
            if (time > lock()) spot = aim.position();
            if (mob.level() instanceof ServerLevel sl) brace(sl, way(), time - 1);
            mob.getLookControl().setLookAt(spot.x, spot.y + 0.5, spot.z, 60.0F, 30.0F);
        }
        if (--time == Math.min(Anims.SEEN_AFTER, windup() - 1)) pushOff();
        if (time > 0) return;
        if (time == 0) {
            mob.setDeltaMovement(ballistic(mob, spot, lift()));
            mob.hasImpulse = true;
            if (mob.level() instanceof ServerLevel sl) Effort.thump(sl, mob, 14);
            sprung();
            return;
        }
        if (!strikesInTheAir() && mob.getDeltaMovement().y < -0.1 && mob.level() instanceof ServerLevel sl)
            Effort.wash(sl, mob.position(), mob.getBbWidth() * 1.3, 6); // the air it pushes down ahead of it
        if (strikesInTheAir() && !lost(aim) && mob.getBoundingBox().inflate(0.35).intersects(aim.getBoundingBox())) {
            over = true;
            landed(aim);
        } else if (strikesInTheAir() && time < -1 && Strays.touched(mob, aim, mob.getBoundingBox().inflate(0.15), mob.getDeltaMovement(), false) instanceof LivingEntity other) {
            over = true;
            landed(other);
        } else if (time < -3 && (mob.onGround() || mob.isInWater()) || time < -longest()) {
            over = true;
            if (mob.onGround() && mob.level() instanceof ServerLevel sl) Effort.thump(sl, mob, 10);
            missed();
        }
    }

    /** Struck out of the air: the leap ends there, as one that missed. Nothing happens to one still crouching. */
    public void knockedDown() {
        if (over || time > 0) return;
        over = true;
        struckDown();
    }

    private Vec3 way() {
        return spot.subtract(mob.position()).multiply(1, 0, 1).normalize();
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
