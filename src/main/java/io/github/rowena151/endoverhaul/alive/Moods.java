package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** What a creature does about the world: turns to a sound, bolts, goes still under a dragon, sleeps. */
final class Moods {
    private Moods() {}

    abstract static class Minded extends Goal {
        final Mind mind;
        final PathfinderMob mob;

        Minded(Mind mind, Flag... flags) {
            this.mind = mind;
            mob = mind.mob;
            setFlags(flags.length == 0 ? EnumSet.noneOf(Flag.class) : EnumSet.of(flags[0], flags));
        }

        /** Rolls once in about {@code every} ticks (goals are asked every other tick); never for 0. */
        boolean chance(int every) {
            return every > 0 && mob.getRandom().nextInt(reducedTickDelay(every)) == 0;
        }
    }

    /** Stops, head up, and stares at where a sound came from. */
    static final class Listen extends Minded {
        Listen(Mind mind) {
            super(mind, Flag.MOVE, Flag.LOOK);
        }

        @Override
        public boolean canUse() {
            return mind.sound != null && mob.tickCount >= mind.soundFrom && mob.tickCount < mind.soundUntil && mind.free();
        }

        @Override
        public void start() {
            mob.getNavigation().stop();
            mind.perk(mind.soundUntil - mob.tickCount);
        }

        @Override
        public void tick() {
            mob.getLookControl().setLookAt(mind.sound.x, mind.sound.y, mind.sound.z, 30, 40);
        }

        @Override
        public void stop() {
            mind.sound = null;
        }
    }

    /** Runs from whatever set its herd off. */
    static final class Bolt extends Minded {
        private int ticks;

        Bolt(Mind mind) {
            super(mind, Flag.MOVE);
        }

        @Override
        public boolean canUse() {
            if (mind.danger == null || mob.tickCount < mind.boltAt) return false;
            if (mob.tickCount > mind.boltAt + 20 || mob.isLeashed() || !mind.nature.free().test(mob)) {
                mind.danger = null;
                return false;
            }
            return true;
        }

        @Override
        public void start() {
            ticks = MobLifeConfig.boltTicks();
            mind.alert(ticks + 20);
            if (mob instanceof Shardmole m && m.canDig()) { // it never outruns anything
                m.setBurrowed(true);
                ticks = 0;
            } else run();
        }

        private void run() {
            Vec3 to = DefaultRandomPos.getPosAway(mob, 14, 6, mind.danger);
            if (to != null) mob.getNavigation().moveTo(to.x, to.y, to.z, MobLifeConfig.boltSpeed());
        }

        @Override
        public void tick() {
            ticks--;
            if (mob.getNavigation().isDone() && ticks > 20) run();
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && !mob.getNavigation().isDone();
        }

        @Override
        public void stop() {
            mind.danger = null;
            mob.getNavigation().stop();
        }
    }

    /** A dragon goes over: it holds still and follows it with its eyes; a Scutter curls up, a Shardmole digs in. */
    static final class Hush extends Minded {
        private int ticks;
        private boolean cowers;

        Hush(Mind mind) {
            super(mind, Flag.MOVE, Flag.LOOK, Flag.JUMP);
        }

        @Override
        public boolean canUse() {
            if (mind.dread != null && !Minds.over(mob, mind.dread, MobLifeConfig.dreadRange())) mind.dread = null; // gone by before it could
            return mind.dread != null && (mob.onGround() || mob.isNoGravity());
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < MobLifeConfig.dreadTicks() && mind.dread != null && mind.danger == null && mob.hurtTime == 0
                    && Minds.over(mob, mind.dread, MobLifeConfig.dreadRange() + 8.0);
        }

        @Override
        public void start() {
            ticks = -mob.getRandom().nextInt(6);
            mob.getNavigation().stop();
            mind.alertUntil = mob.tickCount + MobLifeConfig.dreadTicks() + 10;
            mob.setPose(Mind.ALERT);
            mind.show("look_up");
            mind.peace = 0;
        }

        @Override
        public void tick() {
            Entity d = mind.dread;
            if (d == null) return;
            mob.getLookControl().setLookAt(d.getX(), d.getY(0.5), d.getZ(), 12, 70);
            boolean hide = ticks++ < 24 && ticks >= 24;
            if (ticks < 0 || !hide) return;
            if (mob instanceof Scutter s) s.curl(MobLifeConfig.dreadTicks());
            else if (mob instanceof Shardmole m && m.canDig()) m.setBurrowed(true);
            else {
                mind.show("cower");
                cowers = true;
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            // A curled Scutter's own holding still takes over from this goal: it stays rolled up unless the dragon has really gone.
            boolean gone = mind.dread == null || !Minds.over(mob, mind.dread, MobLifeConfig.dreadRange() + 8.0);
            mind.dread = null;
            mind.dreadReady = mob.tickCount + MobLifeConfig.dreadCooldown();
            mind.alertUntil = mob.tickCount + 20;
            if (cowers) mind.unshow("cower");
            cowers = false;
            if (gone && mob instanceof Scutter s && s.curled() && mob.hurtTime == 0) s.curl(30);
        }
    }

    /** Left in peace it settles, beside another that already sleeps if one is near, and sleeps. The one a herd of three or more goes by stays up. */
    static final class Doze extends Minded {
        private int ticks, walk;
        @Nullable private PathfinderMob beside;

        Doze(Mind mind) {
            super(mind, Flag.MOVE, Flag.LOOK, Flag.JUMP);
        }

        @Override
        public boolean canUse() {
            int after = MobLifeConfig.dozeAfter();
            if (after <= 0 || mind.peace < after || !mind.free() || !mob.onGround() && !mob.isNoGravity()) return false;
            if (mind.herd.size() >= 2 && mind.leader() == mob) return false;
            beside = null;
            for (PathfinderMob m : mind.herd) if (m.getPose() == Mind.DOZING && m.distanceToSqr(mob) < 100) beside = m;
            // One that lies down draws the rest.
            return mind.sleepy || chance(beside != null ? MobLifeConfig.dozeInterval() / 4 + 1 : MobLifeConfig.dozeInterval());
        }

        @Override
        public void start() {
            mind.sleepy = false;
            int most = MobLifeConfig.dozeTicks();
            ticks = most / 3 + mob.getRandom().nextInt(most * 2 / 3 + 1);
            walk = beside == null ? 0 : 100;
            if (beside != null) mob.getNavigation().moveTo(beside, 0.7);
            else lie();
        }

        private void lie() {
            walk = 0;
            mob.getNavigation().stop();
            mob.setPose(Mind.DOZING);
        }

        @Override
        public void tick() {
            if (walk > 0) {
                double near = (mob.getBbWidth() + beside.getBbWidth()) / 2 + 0.4 + mind.ahead() * 1.5;
                if ((walk -= 2) <= 0 || mob.getNavigation().isDone() || mob.distanceToSqr(beside) < near * near) lie();
                return;
            }
            ticks -= 2;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && mind.peace > 0 && mind.free() && (mind.sound == null || mob.tickCount < mind.soundFrom);
        }

        @Override
        public void stop() {
            if (mind.dozing()) {
                mob.setPose(Pose.STANDING);
                if (ticks <= 0) mind.show("wake"); // slept its fill: it takes its time
            }
            if (ticks > 0) {
                mind.perk(30); // woken: head up at once, and it turns to whoever it was
                var p = mind.intruder();
                if (p != null && mind.sound == null) mind.hear(p.getEyePosition());
            }
            mind.peace = 0;
            beside = null;
        }
    }
}
