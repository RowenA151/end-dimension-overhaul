package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.player.Player;

/**
 * One Tear Frog's voice in its pool's chorus (server only, never saved): when one croaks the rest answer in turn, and all
 * fall silent, the wild ones making for the pool, when somebody walks up without sneaking.
 */
public final class FrogChorus {
    static final int CROAK_TICKS = 40;
    private final TearFrog self;
    private int answerIn, croaking, hushed, rested;
    private boolean toPool;

    public FrogChorus(TearFrog self) {
        this.self = self;
    }

    public boolean hushed() {
        return hushed > 0;
    }

    /** Whether it is about to answer another. */
    public boolean answering() {
        return answerIn > 0;
    }

    /** It has croaked of its own accord: its sac fills, and the frogs round it answer, the nearest first. */
    public void lead() {
        swell();
        int r = MobLifeConfig.frogAnswerRange();
        if (r <= 0 || !MobLifeConfig.enabled()) return;
        for (TearFrog f : self.level().getEntitiesOfClass(TearFrog.class, self.getBoundingBox().inflate(r, r / 2.0, r), f -> f != self && f.isAlive()))
            f.chorus().asked((int) (f.distanceTo(self) * 2));
    }

    private void asked(int delay) {
        if (answerIn > 0 || rested > 0 || hushed > 0) return;
        answerIn = 14 + delay + self.getRandom().nextInt(24);
        rested = 200;
    }

    /** Its sac fills. */
    void swell() {
        if (self.getPose() != Pose.STANDING) return;
        self.setPose(Pose.CROAKING);
        croaking = CROAK_TICKS;
    }

    public void tick() {
        if (toPool) makeForPool();
        if (rested > 0) rested--;
        if (hushed > 0) hushed--;
        if (croaking > 0 && --croaking == 0 && self.getPose() == Pose.CROAKING) self.setPose(Pose.STANDING);
        if (answerIn > 0 && --answerIn == 0 && hushed == 0) {
            self.croak();
            swell();
        }
        if (MobLifeConfig.enabled() && (self.tickCount + self.getId()) % 10 == 0) listen();
    }

    private void listen() {
        int r = MobLifeConfig.frogHushRange();
        if (r <= 0) return;
        Player p = self.level().getNearestPlayer(self.getX(), self.getY(), self.getZ(), r, e -> e instanceof Player q && !q.isSpectator() && !q.isDiscrete()
                && q.getKnownMovement().horizontalDistanceSqr() > 1.0E-3 && !self.isFood(q.getMainHandItem()) && !self.isFood(q.getOffhandItem()));
        if (p != null) hush();
    }

    /** Somebody is near: not a sound for a while, and a wild frog on the bank goes for the pool. Public for tests. */
    public void hush() {
        boolean fresh = hushed == 0;
        hushed = MobLifeConfig.frogHushTicks();
        answerIn = 0;
        if (croaking > 0) croaking = 1;
        if (fresh) self.triggerAnim(io.github.rowena151.endoverhaul.anim.Anims.MOOD, "perk");
        if (!fresh || self.isPersistenceRequired() || self.hasCustomName() || self.isLeashed() || self.inTears()) return;
        toPool = true;
        makeForPool();
    }

    /** Once it is out of any meeting, whose end would stop it on its way. */
    private void makeForPool() {
        if (Encounters.busy(self)) return;
        toPool = false;
        BlockPos.findClosestMatch(self.blockPosition(), 7, 3, b -> io.github.rowena151.endoverhaul.entity.VoidDrifter.isTears(self.level().getFluidState(b)))
                .ifPresent(b -> self.getBrain().setMemoryWithExpiry(MemoryModuleType.WALK_TARGET, new WalkTarget(b, 1.6F, 0), 80));
    }
}
