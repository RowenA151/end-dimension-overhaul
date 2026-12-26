package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.alive.Moods.Minded;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import javax.annotation.Nullable;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** What a creature does with others: keeps with its herd, greets, plays, and comes to look at a player. */
final class Company {
    private Company() {}

    /** Free to be asked: awake, not already with somebody, nothing else on its mind. */
    static boolean open(@Nullable Mind o) {
        return o != null && o.friend == null && o.chase == null && o.free() && !o.dozing() && o.sound == null && (o.mob.onGround() || o.mob.isNoGravity());
    }

    /** Goes where the one its herd goes by goes, a little after it and a little to one side. */
    static final class Follow extends Minded {
        Follow(Mind mind) {
            super(mind, Flag.MOVE);
        }

        @Override
        public boolean canUse() {
            if (mind.herd.isEmpty() || !chance(30) || !mind.free()) return false;
            PathfinderMob lead = mind.leader();
            if (lead == null || lead == mob || lead.isLeashed() || lead.isVehicle()) return false;
            var target = lead.getNavigation().getTargetPos();
            boolean going = !lead.getNavigation().isDone() && target != null;
            double spread = MobLifeConfig.herdSpread();
            if (!going && lead.distanceToSqr(mob) < spread * spread) return false;
            Vec3 at = going ? Vec3.atBottomCenterOf(target) : lead.position();
            if (going && at.distanceToSqr(mob.position()) < 9) return false;
            double side = 2 + mind.ahead() + mob.getRandom().nextDouble() * 2, a = mob.getRandom().nextDouble() * Math.PI * 2;
            return mob.getNavigation().moveTo(at.x + Math.cos(a) * side, at.y, at.z + Math.sin(a) * side, mob.isBaby() ? 1.15 : 0.95);
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.getNavigation().isDone() && mind.free();
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }
    }

    /** Two of a kind walk up to each other, stand face to face, say something and part. */
    static final class Greet extends Minded {
        private int met;
        private boolean first;

        Greet(Mind mind) {
            super(mind, Flag.MOVE, Flag.LOOK);
        }

        @Override
        public boolean canUse() {
            if (mind.friend != null) { // asked by another
                if (mob.tickCount < mind.greetUntil && mind.friend.isAlive() && mind.free()) return true;
                mind.friend = null;
                return false;
            }
            if (!chance(MobLifeConfig.greetInterval()) || mob.tickCount < mind.greetReady || !open(mind)) return false;
            for (PathfinderMob m : mob.level().getEntitiesOfClass(PathfinderMob.class, mob.getBoundingBox().inflate(9, 4, 9), m -> m != mob && m.getType() == mob.getType())) {
                Mind o = Minds.of(m);
                if (o == null || m.tickCount < o.greetReady || !mob.hasLineOfSight(m) || !mind.meet(m)) continue;
                first = true;
                return true;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return mind.friend != null && mind.friend.isAlive() && met < MobLifeConfig.greetTicks() && mob.tickCount < mind.greetUntil && mind.free()
                    && Minds.of(mind.friend) instanceof Mind o && o.friend == mob;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            met = 0;
        }

        @Override
        public void tick() {
            PathfinderMob f = mind.friend;
            if (f == null) return;
            mob.getLookControl().setLookAt(f, 30, 30);
            double want = (mob.getBbWidth() + f.getBbWidth()) / 2 + 0.3 + mind.ahead() + (Minds.of(f) instanceof Mind o ? o.ahead() : 0);
            if (met == 0 && mob.distanceToSqr(f) > want * want) {
                if (mob.tickCount % 10 == 0 || mob.getNavigation().isDone()) mob.getNavigation().moveTo(f, 0.8);
                return;
            }
            mob.getNavigation().stop();
            met++;
            if (met == (first ? 8 : 26)) {
                mob.playAmbientSound();
                mind.show("greet");
                mind.alert(14);
            }
        }

        @Override
        public void stop() {
            mind.friend = null;
            first = false;
            mind.greetReady = mob.tickCount + MobLifeConfig.greetCooldown() / 2 + mob.getRandom().nextInt(MobLifeConfig.greetCooldown() + 1);
        }
    }

    /** One chase, shared by both in it. */
    static final class Chase {
        final PathfinderMob a, b;
        PathfinderMob runner;
        int ticks = MobLifeConfig.playTicks(), since;

        Chase(PathfinderMob a, PathfinderMob b) {
            this.a = a;
            this.b = b;
            runner = a;
        }

        PathfinderMob other(PathfinderMob m) {
            return m == a ? b : a;
        }
    }

    /** A young one runs, another runs after it, and when it is caught they change about. */
    static final class Play extends Minded {
        Play(Mind mind) {
            super(mind, Flag.MOVE, Flag.LOOK, Flag.JUMP);
        }

        @Override
        public boolean canUse() {
            if (mind.chase != null) {
                if (mind.free() && mind.chase.ticks > 0) return true;
                mind.chase = null;
                return false;
            }
            boolean grown = !mob.isBaby();
            if (grown && !mind.nature.has(Nature.Trait.FROLICS) || !chance(grown ? MobLifeConfig.playInterval() * 4 : MobLifeConfig.playInterval()) || !open(mind)) return false;
            PathfinderMob with = null;
            for (PathfinderMob m : mob.level().getEntitiesOfClass(PathfinderMob.class, mob.getBoundingBox().inflate(8, 3, 8), m -> m != mob && m.getType() == mob.getType()))
                if (open(Minds.of(m)) && (with == null || m.isBaby() && !with.isBaby())) with = m; // another young one if there is one
            return with != null && mind.romp(with);
        }

        @Override
        public boolean canContinueToUse() {
            Chase c = mind.chase;
            return c != null && c.ticks > 0 && mind.free() && c.other(mob).isAlive() && Minds.of(c.other(mob)) instanceof Mind o && o.chase == c;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Chase c = mind.chase;
            if (c == null) return;
            PathfinderMob other = c.other(mob);
            if (mob == c.a) {
                c.ticks--;
                c.since++;
                double touch = (mob.getBbWidth() + other.getBbWidth()) / 2 + 0.35;
                if (c.since > 20 && mob.distanceToSqr(other) < touch * touch || c.since > 90) {
                    if (c.runner.onGround()) c.runner.getJumpControl().jump(); // caught: a hop, and about they turn
                    if (Minds.of(c.other(c.runner)) instanceof Mind m) m.show("play");
                    c.runner = c.other(c.runner);
                    c.since = -30; // the next to run bows first, and the other waits for it
                }
            }
            if (c.since < 0) {
                mob.getNavigation().stop();
                mob.getLookControl().setLookAt(other, 30, 30);
            } else if (c.runner == mob) {
                if (!mob.getNavigation().isDone()) return;
                Vec3 to = DefaultRandomPos.getPosAway(mob, 7, 3, other.position());
                if (to != null) mob.getNavigation().moveTo(to.x, to.y, to.z, 1.4);
            } else {
                mob.getLookControl().setLookAt(other, 30, 30);
                if (mob.tickCount % 6 == 0) mob.getNavigation().moveTo(other, 1.45);
            }
        }

        @Override
        public void stop() {
            mind.chase = null;
            mob.getNavigation().stop();
        }
    }

    /** Comes over to a player who keeps still, a few steps at a time, has a good look, and shies if they make a sudden move. */
    static final class Inspect extends Minded {
        private static final double SUDDEN = 0.13 * 0.13;
        @Nullable private Player who;
        private int pause, looked, ticks;

        Inspect(Mind mind) {
            super(mind, Flag.MOVE, Flag.LOOK);
        }

        @Override
        public boolean canUse() {
            if (!chance(MobLifeConfig.curiousInterval()) || mob.tickCount < mind.curiousReady || !open(mind)) return false;
            double range = MobLifeConfig.curiousRange();
            who = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), range, e -> e.closerThan(mob, range) && !e.isSpectator() && !e.isPassenger()
                    && e.getKnownMovement().horizontalDistanceSqr() < 1.0E-4 && mob.hasLineOfSight(e));
            return who != null;
        }

        @Override
        public boolean canContinueToUse() {
            double r = MobLifeConfig.curiousRange() + 4;
            return who != null && who.isAlive() && !who.isSpectator() && looked < 100 && ticks < 500 && mind.free() && who.distanceToSqr(mob) < r * r;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            pause = 20;
            looked = ticks = 0;
            mind.perk(25);
        }

        @Override
        public void tick() {
            if (who == null) return;
            ticks++;
            double near = 1.7 + mob.getBbWidth() / 2 + mind.ahead(), d2 = who.distanceToSqr(mob);
            boolean sudden = who.swinging || !who.isDiscrete() && who.getKnownMovement().horizontalDistanceSqr() > SUDDEN;
            if (sudden && d2 < 36 && !mind.knows(who)) {
                mind.alarm(who.position(), 0);
                return;
            }
            // Its eyes go from your face to what you hold.
            boolean hands = looked > 25 && looked < 70 && !who.getMainHandItem().isEmpty();
            mob.getLookControl().setLookAt(who.getX(), hands ? who.getY(0.45) : who.getEyeY(), who.getZ(), 30, 40);
            if (d2 < near * near) {
                mob.getNavigation().stop();
                if (looked++ == 10) mob.playAmbientSound();
            } else if (pause > 0) {
                if (--pause == 0) mob.getNavigation().moveTo(who, 0.6);
            } else if (mob.getNavigation().isDone() || ticks % 45 == 0) { // a few steps, then it stops to make sure
                mob.getNavigation().stop();
                pause = 12 + mob.getRandom().nextInt(25);
                mind.perk(pause);
            }
        }

        @Override
        public void stop() {
            who = null;
            mob.getNavigation().stop();
            mind.curiousReady = mob.tickCount + MobLifeConfig.curiousCooldown();
        }
    }
}
