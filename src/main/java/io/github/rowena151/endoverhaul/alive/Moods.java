package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.levelgen.Heightmap;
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

    /** Something burst out beside it: down it goes, and then it looks up at what is standing there. */
    static final class Duck extends Minded {
        private int ticks;

        Duck(Mind mind) {
            super(mind, Flag.MOVE, Flag.LOOK, Flag.JUMP);
        }

        @Override
        public boolean canUse() {
            if (mind.burst != null && (mob.tickCount > mind.burstUntil || !mind.burst.isAlive())) mind.burst = null;
            return mind.burst != null && (mob.onGround() || mob.isNoGravity());
        }

        @Override
        public boolean canContinueToUse() {
            return mind.burst != null && mind.burst.isAlive() && ticks < MobLifeConfig.duckTicks() + 50 && mob.hurtTime == 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            mob.getNavigation().stop();
            mind.alert(MobLifeConfig.duckTicks() + 50);
            mind.show("cower");
        }

        @Override
        public void tick() {
            if (++ticks == MobLifeConfig.duckTicks()) mind.unshow("cower");
            if (ticks >= MobLifeConfig.duckTicks() - 6) mob.getLookControl().setLookAt(mind.burst, 12, 60);
        }

        @Override
        public void stop() {
            mind.burst = null;
            mind.unshow("cower");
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
        @Nullable private BlockPos nest, fire;

        Doze(Mind mind) {
            super(mind, Flag.MOVE, Flag.LOOK, Flag.JUMP);
        }

        @Override
        public boolean canUse() {
            int after = MobLifeConfig.dozeAfter();
            if (mind.here && mind.peace < after) mind.sleepy = mind.here = false; // woken before it lay down: the place is forgotten
            if (after <= 0 || mind.peace < after || !mind.free() || !mob.onGround() && !mob.isNoGravity()) return false;
            if (mind.herd.size() >= 2 && mind.leader() == mob && !(mind.sleepy && mind.here)) return false;
            beside = null;
            if (!mind.here) for (PathfinderMob m : mind.herd) if (m.getPose() == Mind.DOZING && m.distanceToSqr(mob) < 100) beside = m;
            // One that lies down draws the rest.
            if (!mind.sleepy && !chance(beside != null ? MobLifeConfig.dozeInterval() / 4 + 1 : MobLifeConfig.dozeInterval())) return false;
            if (mind.nature.has(Nature.Trait.GUARDS)) {
                var kin = mind.kin();
                if (!kin.isEmpty() && kin.stream().noneMatch(Doze::watches)) return false;
            }
            nest = fire = null;
            if (mind.nature.has(Nature.Trait.NESTS)) {
                nest = BlockPos.findClosestMatch(mob.blockPosition(), 10, 5,
                        p -> mob.level().getBlockState(p).is(io.github.rowena151.endoverhaul.registry.ModUnder.CHIME_NEST.get())).orElse(null);
                return nest != null;
            }
            return true;
        }

        private static boolean watches(PathfinderMob m) {
            return Minds.of(m) instanceof Mind o && !o.dozing() && !o.bedward;
        }

        private boolean home() {
            double dx = nest.getX() + 0.5 - mob.getX(), dz = nest.getZ() + 0.5 - mob.getZ();
            return dx * dx + dz * dz < 3.2 * 3.2; // as near as its width lets a path end
        }

        @Override
        public void start() {
            boolean here = mind.here;
            mind.sleepy = mind.here = false;
            mind.bedward = true; // so that no two of them leave the watch to each other
            int most = MobLifeConfig.dozeTicks();
            ticks = most / 3 + mob.getRandom().nextInt(most * 2 / 3 + 1);
            walk = beside == null ? 0 : 100;
            if (nest != null) {
                walk = 200;
                if (home()) lie();
                else mob.getNavigation().moveTo(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, 0.8);
            } else if (beside != null) mob.getNavigation().moveTo(beside, 0.7);
            else if (!here && (fire = campfire()) != null && !warm()) {
                walk = 120;
                mob.getNavigation().moveTo(mob.getNavigation().createPath(fire, 2), 0.7);
            } else lie();
        }

        /** A fire somebody keeps burning near it, or null. */
        @Nullable
        private BlockPos campfire() {
            int r = MobLifeConfig.campfireRange();
            return r <= 0 ? null : BlockPos.findClosestMatch(mob.blockPosition(), r, 3, p -> CampfireBlock.isLitCampfire(mob.level().getBlockState(p))).orElse(null);
        }

        private boolean warm() {
            return mob.position().subtract(Vec3.atBottomCenterOf(fire)).horizontalDistance() < 2.3 + mob.getBbWidth() / 2;
        }

        private void lie() {
            walk = 0;
            mob.getNavigation().stop();
            mob.setPose(Mind.DOZING);
        }

        @Override
        public void tick() {
            if (walk > 0 && nest != null) {
                if (home()) lie();
                else if ((walk -= 2) <= 0 || mob.getNavigation().isDone()) ticks = 0; // no way to it
                return;
            }
            if (walk > 0 && fire != null) {
                mob.getLookControl().setLookAt(Vec3.atCenterOf(fire));
                if (warm() || (walk -= 2) <= 0 || mob.getNavigation().isDone()) lie();
                return;
            }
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
            mind.bedward = false;
            beside = null;
            nest = fire = null;
        }
    }

    /** It has never seen water fall out of the air. It looks up at it, and then goes and finds a roof; one that is out in it again later goes back under. */
    static final class Rain extends Minded {
        private boolean seen;
        private int ticks;
        @Nullable private BlockPos roof;

        Rain(Mind mind) {
            super(mind, Flag.MOVE, Flag.LOOK);
        }

        @Override
        public boolean canUse() {
            if (!mob.level().isRaining()) seen = false;
            if (MobLifeConfig.rainLookTicks() <= 0 || !chance(seen ? 200 : 30) || !mind.free() || !mob.level().isRainingAt(mob.blockPosition().above())) return false;
            roof = roof();
            return !seen || roof != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mind.free() && (ticks <= MobLifeConfig.rainLookTicks() || roof != null && ticks < 400 && mob.position().subtract(Vec3.atBottomCenterOf(roof)).horizontalDistanceSqr() > 0.1);
        }

        @Nullable
        private BlockPos roof() {
            var level = mob.level();
            return BlockPos.findClosestMatch(mob.blockPosition(), 10, 3, p -> level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()) > p.getY() && level.isEmptyBlock(p) && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)).orElse(null);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            mob.getNavigation().stop();
            ticks = seen ? MobLifeConfig.rainLookTicks() - 1 : 0; // it knows rain by now
            if (seen) return;
            seen = true;
            mind.alert(MobLifeConfig.rainLookTicks());
            mind.show("look_up");
        }

        @Override
        public void tick() {
            if (++ticks < MobLifeConfig.rainLookTicks()) {
                Vec3 ahead = Vec3.directionFromRotation(0, mob.yBodyRot);
                mob.getLookControl().setLookAt(mob.getX() + ahead.x * 2, mob.getEyeY() + 6, mob.getZ() + ahead.z * 2, 12, 70);
                return;
            }
            if (roof == null) return;
            Vec3 to = Vec3.atBottomCenterOf(roof);
            var nav = mob.getNavigation();
            if ((ticks - MobLifeConfig.rainLookTicks()) % 20 == 0) {
                nav.moveTo(to.x, to.y, to.z, 1.15);
                // One behind a wall is none, or it stands at the wall in the wet; not for a climber, whose way is planned as if it couldn't.
                if (nav.getPath() != null && !nav.getPath().canReach() && !(nav instanceof net.minecraft.world.entity.ai.navigation.WallClimberNavigation)) {
                    nav.stop();
                    roof = null;
                }
            }
            else if (mob.getNavigation().isDone() && mob.position().distanceToSqr(to) < 4) mob.getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.0); // a path ends a block short, still in the wet
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }
    }

    /** Where there is a day it stops for the beginning of it, turned to where the sun comes up. */
    static final class Sunrise extends Minded {
        private static final int FROM = 23000, UNTIL = 24500, DAY = 24000;
        private long seen = -1;
        private int ticks;

        Sunrise(Mind mind) {
            super(mind, Flag.MOVE, Flag.LOOK);
        }

        private long day() {
            return (mob.level().getDayTime() + DAY - FROM) / DAY;
        }

        @Override
        public boolean canUse() {
            if (MobLifeConfig.sunriseTicks() <= 0 || !chance(60)) return false;
            var level = mob.level();
            return level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT) && level.dimensionType().hasSkyLight() && !level.dimensionType().hasFixedTime() && (level.getDayTime() + DAY - FROM) % DAY < UNTIL - FROM && day() != seen
                    && !level.isRaining() && mind.free() && level.canSeeSky(mob.blockPosition().above());
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < MobLifeConfig.sunriseTicks() && mind.free() && mind.sound == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            seen = day();
            ticks = 0;
            mob.getNavigation().stop();
            mind.perk(MobLifeConfig.sunriseTicks());
        }

        @Override
        public void tick() {
            ticks++;
            mob.getLookControl().setLookAt(mob.getX() + 20, mob.getEyeY() + 5, mob.getZ(), 6, 40);
            if (!mob.isNoGravity()) mob.setYRot(net.minecraft.util.Mth.approachDegrees(mob.getYRot(), -90, 5));
        }
    }
}
