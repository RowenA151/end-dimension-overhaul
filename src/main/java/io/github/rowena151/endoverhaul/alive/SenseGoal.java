package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import java.util.EnumSet;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.phys.Vec3;

/** Always on, holding nothing: every half second a creature takes stock of its herd, the sky and how long it has had peace. */
final class SenseGoal extends Goal {
    private static final int EVERY = 10;
    private final Mind mind;
    private final PathfinderMob mob;
    private int next;

    SenseGoal(Mind mind) {
        this.mind = mind;
        mob = mind.mob;
        next = mob.getRandom().nextInt(EVERY);
        setFlags(EnumSet.noneOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public void tick() {
        int now = mob.tickCount;
        if (mob.getPose() == Mind.ALERT && now >= mind.alertUntil) mob.setPose(net.minecraft.world.entity.Pose.STANDING);
        if (mind.answerAt > 0 && now >= mind.answerAt) {
            mind.answerAt = 0;
            if (!mind.dozing()) mob.playAmbientSound();
        }
        if (mind.sound != null && now >= mind.soundUntil) mind.sound = null; // it had better things to do than look
        if (now < next) return;
        next = now + EVERY;
        if (mind.nature.has(Nature.Trait.HERD)) {
            mind.herdNow();
            if (!mind.herd.isEmpty() && fleeing()) {
                Vec3 v = mob.getDeltaMovement().multiply(1, 0, 1);
                if (v.lengthSqr() > 1.0E-4) mind.spread(mob.position().subtract(v.normalize().scale(4)));
            }
        }
        if (mind.nature.has(Nature.Trait.DREADS) && mind.dread == null && now >= mind.dreadReady && mind.free()) mind.dread = Minds.terrorOver(mob);
        mind.peace = mind.intruder() != null || mob.getTarget() != null || mob.isInWaterOrBubble() || mob.isLeashed() ? 0 : mind.peace + EVERY;
        call();
    }

    /** Whether one of its own goals has it running away. */
    private boolean fleeing() {
        for (var g : mob.goalSelector.getAvailableGoals())
            if (g.isRunning() && (g.getGoal() instanceof AvoidEntityGoal<?> || g.getGoal() instanceof PanicGoal)) return true;
        return false;
    }

    /** Now and then it calls, and the nearest that hears it lifts its head and answers. */
    private void call() {
        int every = MobLifeConfig.callInterval() / EVERY;
        if (every <= 0 || !mind.nature.has(Nature.Trait.CALLS) || mob.getRandom().nextInt(every) != 0 || mind.dozing() || !mind.free()) return;
        PathfinderMob other = mob.level().getNearestEntity(mob.level().getEntitiesOfClass(PathfinderMob.class, mob.getBoundingBox().inflate(MobLifeConfig.herdRange()),
                m -> m != mob && m.getType() == mob.getType()), net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().ignoreLineOfSight(), mob, mob.getX(), mob.getY(), mob.getZ());
        Mind o = Minds.of(other);
        if (o == null || o.dozing() || !o.free()) return;
        mob.playAmbientSound();
        mind.perk(20);
        if (o.hear(mob.getEyePosition())) o.answerAt = other.tickCount + 20 + mob.getRandom().nextInt(25);
    }
}
