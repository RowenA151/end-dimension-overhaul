package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.prey.EndPrey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;

/** A hunter with no player about picks out small prey near it; once it has caught some it leaves the rest be for a while. */
final class Stalk extends NearestAttackableTargetGoal<LivingEntity> {
    private final Mind mind;

    Stalk(Mind mind) {
        super(mind.mob, LivingEntity.class, 40, true, false, Stalk::wild);
        this.mind = mind;
    }

    /** Wild prey that can be caught now: nobody's own, and not one dug in. */
    static boolean wild(LivingEntity e) {
        return e.getType().is(Minds.CRAWLER_PREY) && !(e instanceof EndPrey p && !p.huntable())
                && !(e instanceof Mob m && (m.isPersistenceRequired() || m.requiresCustomPersistence() || m.hasCustomName() || m.isLeashed()));
    }

    @Override
    public boolean canUse() {
        return MobLifeConfig.stalkRange() > 0 && mob.level().getGameTime() >= mind.satedUntil && super.canUse();
    }

    @Override
    protected double getFollowDistance() {
        return MobLifeConfig.stalkRange();
    }

    /** It gives up as soon as it is fed, or its quarry digs in. */
    @Override
    public boolean canContinueToUse() {
        return super.canContinueToUse() && !(mob.getTarget() instanceof EndPrey p && !p.huntable());
    }
}
