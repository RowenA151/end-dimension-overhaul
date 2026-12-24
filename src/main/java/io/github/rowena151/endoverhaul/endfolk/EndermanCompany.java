package io.github.rowena151.endoverhaul.endfolk;

import io.github.rowena151.endoverhaul.config.EndFolkConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.endfolk.Gestures.Gesture;
import io.github.rowena151.endoverhaul.enhance.Charging;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the End's Endermen do among themselves while nobody bothers them (2026-12-24; they stood idle for more than half
 * their time): one walks up to another and they bow in turn; one that carries a block hands it on; and now and then
 * those near each other all turn their faces to the nearest Eyrie, living or dead, and stand so for a while. A stare, a
 * blow or a foe ends it at once. {@link EndermanArts} says which Endermen are meant.
 */
public final class EndermanCompany {
    private EndermanCompany() {}

    public enum Act { BOW, PASS, GAZE }

    /** Blocks between two that have met, and at which they have parted; ticks one takes at most to walk over; ticks the bows and the hand-over last. */
    private static final double NEAR = 2.4, APART = 5;
    private static final int WALK = 240, BOWS = 78, PASSING = 54, PRIORITY = 6;

    /** Some of them at one thing. Who asks comes first. */
    private static final class Meeting {
        final Act act;
        final List<EnderMan> who;
        final long asked;
        /** What they gaze at. */
        @Nullable final Vec3 at;
        /** Game time since when they stand together, or -1. */
        long since = -1;
        boolean over;

        Meeting(Act act, List<EnderMan> who, long now, @Nullable Vec3 at) {
            this.act = act;
            this.who = who;
            this.asked = now;
            this.at = at;
        }
    }

    static void join(EnderMan man) {
        man.goalSelector.addGoal(PRIORITY, new CompanyGoal(man)); // before vanilla's stroll and looking about
    }

    @Nullable
    private static CompanyGoal goalOf(EnderMan man) {
        for (var g : man.goalSelector.getAvailableGoals()) if (g.getGoal() instanceof CompanyGoal c) return c;
        return null;
    }

    private static boolean calm(EnderMan man) {
        return man.isAlive() && man.getTarget() == null && man.hurtTime == 0 && !man.isCreepy() && !man.isNoAi() && !Charging.busy(man);
    }

    /** Nothing better to do. {@code rested}: only one that has had its rest since the last time. */
    private static boolean free(EnderMan man, boolean rested) {
        CompanyGoal g = goalOf(man);
        return g != null && g.meeting == null && (!rested || man.tickCount >= g.readyAt) && calm(man) && man.onGround() && !man.isVehicle() && EndermanArts.ours(man)
                && man.goalSelector.getAvailableGoals().stream().noneMatch(o -> o.isRunning() && o.getPriority() < PRIORITY);
    }

    /** What {@code man} is at with others, or null. */
    @Nullable
    public static Act doing(EnderMan man) {
        CompanyGoal g = goalOf(man);
        return g == null || g.meeting == null ? null : g.meeting.act;
    }

    /** From now on it seeks nobody by itself. For tests. */
    public static void keepsToItself(EnderMan man) {
        CompanyGoal g = goalOf(man);
        if (g != null) g.readyAt = Integer.MAX_VALUE;
    }

    /** {@code man} looks for company, for {@code act} or whatever suits (null). What they do, or null if nobody is near. Public for tests and films. */
    @Nullable
    public static Act gather(EnderMan man, @Nullable Act act) {
        double r = EndFolkConfig.companyRange();
        boolean rested = act == null;
        if (!free(man, rested)) return null;
        List<EnderMan> near = new ArrayList<>(man.level().getEntitiesOfClass(EnderMan.class, man.getBoundingBox().inflate(r, 4, r), o -> o != man && free(o, rested) && man.hasLineOfSight(o)));
        if (near.isEmpty()) return null;
        near.sort(Comparator.comparingDouble(man::distanceToSqr));
        EnderMan first = near.get(0);
        if (act == null) act = man.getRandom().nextFloat() < 0.3F ? Act.GAZE : passes(man, first) ? Act.PASS : Act.BOW;
        List<EnderMan> who = new ArrayList<>(List.of(man));
        who.addAll(act == Act.GAZE ? near.subList(0, Math.min(near.size(), Math.max(1, EndFolkConfig.companyGazers() - 1))) : List.of(first));
        Meeting m = new Meeting(act, who, man.level().getGameTime(), act == Act.GAZE ? eyrie(man) : null);
        if (act == Act.GAZE) m.since = m.asked;
        for (EnderMan w : who) goalOf(w).meeting = m;
        return act;
    }

    private static boolean passes(EnderMan a, EnderMan b) {
        return a.getCarriedBlock() != b.getCarriedBlock();
    }

    /** The sky over the nearest Eyrie, seen from {@code man}; somewhere ahead of it where there is none. */
    private static Vec3 eyrie(EnderMan man) {
        Vec3 eye = man.getEyePosition(), way = Vec3.directionFromRotation(0, man.getYRot());
        if (man.level() instanceof ServerLevel level && level.dimension() == Level.END) {
            var lattice = EndLattice.get(level.getServer());
            int e = lattice.settings().endScale();
            var d = Domains.nearestEdge(lattice, man.getX() / e, man.getZ() / e);
            Vec3 to = d == null ? Vec3.ZERO : new Vec3(d.centerX() * (double) e - eye.x, 0, d.centerZ() * (double) e - eye.z);
            if (to.lengthSqr() > 1) way = to.normalize();
        }
        return eye.add(way.scale(64)).add(0, 26, 0);
    }

    private static final class CompanyGoal extends Goal {
        private final EnderMan man;
        @Nullable private Meeting meeting;
        private int readyAt;

        CompanyGoal(EnderMan man) {
            this.man = man;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (meeting != null) {
                if (lasts()) return true;
                leave(); // something kept it from coming
                return false;
            }
            int every = EndFolkConfig.companyInterval();
            return every > 0 && man.getRandom().nextInt(reducedTickDelay(every)) == 0 && gather(man, null) != null;
        }

        private boolean lasts() {
            Meeting m = meeting;
            if (m == null || m.over || !calm(man)) return false;
            long now = man.level().getGameTime();
            if (m.act != Act.GAZE) { // both must still be there
                EnderMan other = m.who.get(m.who.get(0) == man ? 1 : 0);
                CompanyGoal its = goalOf(other);
                if (its == null || its.meeting != m || other.isRemoved() || !calm(other) || m.since >= 0 && man.distanceToSqr(other) > APART * APART) return false;
            }
            if (m.since < 0) return now - m.asked < WALK;
            return now - m.since < switch (m.act) {
                case BOW -> BOWS;
                case PASS -> PASSING;
                case GAZE -> EndFolkConfig.gazeTicks() + lag();
            };
        }

        /** They don't all look up, or away again, in the same tick. */
        private int lag() {
            return Math.floorMod(man.getId() * 31, 30);
        }

        @Override
        public boolean canContinueToUse() {
            return lasts();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            man.getNavigation().stop();
        }

        private void leave() {
            Meeting m = meeting;
            meeting = null;
            readyAt = Math.max(readyAt, man.tickCount + EndFolkConfig.companyRest());
            if (m == null) return;
            if (m.act != Act.GAZE) m.over = true; // two are needed
            else if (man.hurtTime > 0 || man.getTarget() != null) m.over = true; // the rest start too
        }

        @Override
        public void stop() {
            Meeting m = meeting;
            boolean cut = m != null && m.act != Act.GAZE && m.since >= 0 && man.level().getGameTime() - m.since < (m.act == Act.BOW ? BOWS : PASSING);
            leave();
            man.getNavigation().stop();
            if (cut && !EndermanArts.courteous(man)) Gestures.play(man, Gesture.NONE, 0);
        }

        @Override
        public void tick() {
            Meeting m = meeting;
            if (m == null || !lasts()) return; // the other may have gone since
            long now = man.level().getGameTime();
            boolean asks = m.who.get(0) == man;
            if (m.act == Act.GAZE) {
                if (now - m.since < lag()) return;
                man.getLookControl().setLookAt(m.at.x, m.at.y, m.at.z, 6, 40);
                if (asks && now - m.since == 50) man.playSound(SoundEvents.ENDERMAN_AMBIENT, 0.7F, 0.55F);
                return;
            }
            EnderMan other = m.who.get(asks ? 1 : 0);
            man.getLookControl().setLookAt(other, 20, 30);
            if (m.since < 0) {
                if (!asks) return;
                if (man.distanceToSqr(other) <= NEAR * NEAR) {
                    man.getNavigation().stop();
                    m.since = now;
                } else if (man.getNavigation().isDone() && !man.getNavigation().moveTo(other, 0.8)) m.over = true;
                return;
            }
            int t = (int) (now - m.since);
            if (m.act == Act.BOW) {
                if (t == (asks ? 6 : 26)) {
                    Gestures.play(man, Gesture.BOW, EndermanArts.BOW_TICKS);
                    man.playSound(SoundEvents.ENDERMAN_AMBIENT, 0.7F, asks ? 0.75F : 0.65F);
                }
                return;
            }
            if (t == 6) Gestures.play(man, Gesture.GIVE, 30);
            if (asks && t == 20) {
                BlockState mine = man.getCarriedBlock(), its = other.getCarriedBlock(), heard = mine != null ? mine : its;
                man.setCarriedBlock(its);
                other.setCarriedBlock(mine);
                if (heard != null) man.level().playSound(null, other.getX(), other.getEyeY() - 1, other.getZ(), heard.getSoundType(man.level(), other.blockPosition(), other).getHitSound(), SoundSource.HOSTILE, 0.7F, 0.8F);
            }
        }
    }
}
