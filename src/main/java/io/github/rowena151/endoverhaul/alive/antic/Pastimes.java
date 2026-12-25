package io.github.rowena151.endoverhaul.alive.antic;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;

/**
 * What creatures do with themselves (Rowen 2026-12-25: "I want it to look like they're kind of just doing their own things a
 * lot of the time ... interacting with each other and the environment in cool ways where they're just messing around"). One
 * goal, before the strolls and after everything that matters: it picks something from the kind's rows ({@link Antics.Table#pastimes}),
 * walks to where that is done, and does it. Only while a player is near enough to see it. Meetings of two are {@code Encounters}.
 */
public final class Pastimes {
    private Pastimes() {}

    /** What {@code type} does with itself; empty for one that only has its idles. */
    public static List<Pastime> of(EntityType<?> type) {
        return Antics.pastimes(type);
    }

    /** What it is at now, walking there or doing it, or null. */
    @Nullable
    public static String at(Mob mob) {
        Potter p = goal(mob);
        return p == null || p.now == null ? null : p.now.clip();
    }

    /** What it is doing now, once it has got there; null on the way. */
    @Nullable
    public static String doing(Mob mob) {
        Potter p = goal(mob);
        return p == null || p.now == null || p.t < 0 ? null : p.now.clip();
    }

    /** Something matters more: it leaves off what it is at. */
    public static void leave(Mob mob) {
        Potter p = goal(mob);
        if (p != null) p.left = true;
    }

    /** It does {@code clip} at the next chance, as soon as it finds a place for it. Returns whether it has it. For tests and films. */
    public static boolean ask(Mob mob, String clip) {
        Potter g = goal(mob);
        if (g == null) return false;
        for (Pastime p : of(mob.getType())) if (p.clip().equals(clip)) {
            g.asked = p;
            g.askedUntil = mob.tickCount + 60;
            return true;
        }
        return false;
    }

    @Nullable
    private static Potter goal(Mob mob) {
        for (var g : mob.goalSelector.getAvailableGoals()) if (g.getGoal() instanceof Potter p) return p;
        return null;
    }

    static final class Potter extends Goal {
        /** Ticks it must have stood before its clip begins, as in {@link Antics}. */
        private static final int STOOD = 8;
        /** Longest walk to a place, ticks. */
        private static final int WALK = 200;

        private final Mob mob;
        private final boolean afloat;
        private final Map<Pastime, Integer> ready = new HashMap<>();
        @Nullable private Pastime asked, now;
        private Spot.Place at;
        private int t, walked, stood, askedUntil, next;
        private boolean left;

        Potter(Mob mob, boolean afloat) {
            this.mob = mob;
            this.afloat = afloat;
            next = mob.tickCount + 40 + mob.getRandom().nextInt(200);
            setFlags(afloat ? EnumSet.noneOf(Flag.class) : EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (asked != null) {
                Pastime want = asked;
                if (mob.tickCount > askedUntil) asked = null;
                if (!footing() || !Antics.free(mob) || !want.when().test(mob) || (at = want.spot().find(mob)) == null) return false;
                asked = null;
                now = want;
                return true;
            }
            double rate = MobLifeConfig.pastimeRate();
            if (rate <= 0 || mob.tickCount < next) return false;
            next = mob.tickCount + 30 + mob.getRandom().nextInt(20); // no chance now: a little later
            if (!footing() || !Antics.free(mob) || Antics.at(mob) != null || SideWatch.at(mob)
                    || !mob.level().hasNearbyAlivePlayer(mob.getX(), mob.getY(), mob.getZ(), MobLifeConfig.pastimeSight())) return false;
            boolean kept = mob instanceof TamableAnimal a && a.isTame();
            List<Pastime> can = new ArrayList<>();
            double all = 0;
            for (Pastime p : of(mob.getType())) if (mob.tickCount >= ready.getOrDefault(p, 0) && p.when().test(mob)) {
                can.add(p);
                all += p.weight();
            }
            // two looks for a place at most: the rest another time
            for (int i = 0; i < 2 && !can.isEmpty(); i++) {
                double roll = mob.getRandom().nextDouble() * all;
                Pastime p = can.getLast();
                for (Pastime q : can) if ((roll -= q.weight()) < 0) {
                    p = q;
                    break;
                }
                if (!copied(p) && (at = p.spot().find(mob)) != null && (!kept || at.stand().distanceToSqr(mob.position()) < 16)) {
                    now = p;
                    return true;
                }
                can.remove(p);
                all -= p.weight();
            }
            return false;
        }

        /** In the middle of a fall it finds no way anywhere. */
        private boolean footing() {
            return afloat || mob.onGround() || mob.isNoGravity();
        }

        /** One of its kind near it is at the very same: a herd that does one thing at once looks like a machine. */
        private boolean copied(Pastime p) {
            for (Mob m : mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(10), m -> m != mob && m.getType() == mob.getType())) if (p.clip().equals(at(m))) return true;
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return now != null && !left && t < now.ticks() && walked < WALK && Antics.free(mob) && (at.other() == null || at.other().isAlive() && at.other().distanceToSqr(mob) < 20 * 20);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            t = -1;
            left = false;
            walked = stood = 0;
            Antics.settle(mob, now.ticks() + 40);
        }

        @Override
        public void tick() {
            if (now == null) return;
            boolean flown = now.spot() instanceof Spot.Flown;
            if (t < 0 && flown && at.stand().distanceToSqr(mob.position()) > 0.5) {
                walked++;
                Vec3 to = at.stand().subtract(mob.position()).scale(0.12); // no path leads through the air to a brink
                mob.setDeltaMovement(mob.getDeltaMovement().lerp(to.length() > 0.11 ? to.normalize().scale(0.11) : to, 0.3));
                face(at);
                return;
            }
            if (t < 0 && !afloat && !flown) {
                if (!there()) {
                    walked++;
                    return;
                }
                face(at);
                if (++stood < STOOD) return;
            }
            if (t < 0) ((GeoEntity) mob).triggerAnim(Anims.MOOD, now.clip());
            else if (!afloat && !now.moves()) face(at);
            t++;
            if (now.act() != null) now.act().tick(mob, at, t);
        }

        /** Walks to its place; true once it stands on it. */
        private boolean there() {
            Entity o = at.other();
            if (o != null && walked % 10 == 0 && o.distanceToSqr(at.look()) > 1 && now.spot().find(mob) instanceof Spot.Place p) at = p; // it has moved on
            Vec3 way = at.stand().subtract(mob.position());
            double far = way.horizontalDistance();
            if (far < 0.18 || stood > 0 && far < 0.5 || far < 0.6 && walked > WALK - 40) {
                mob.getNavigation().stop();
                return true;
            }
            if (far > (mob.getNavigation().isDone() && walked > 10 ? 1.8 : 1.3) || Math.abs(way.y) > 0.6) {
                if (walked % 20 == 0) go(at.stand());
                // no way there
                if (walked > 10 && mob.getNavigation().isDone()) walked = WALK;
                return false;
            }
            Vec3 next = mob.position().add(way.x / far * Math.min(far, 0.6), 0, way.z / far * Math.min(far, 0.6));
            if (mob.onGround() && mob.level().noCollision(new net.minecraft.world.phys.AABB(next, next).inflate(0.05, 0, 0.05).expandTowards(0, -1.1, 0))) {
                walked = WALK; // a gap lies between
                return false;
            }
            // the last step: a path ends in the middle of a block, now and then one short of it
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(at.look().x, at.look().y, at.look().z, 20, 40);
            if (mob.onGround()) mob.setDeltaMovement(way.x / far * Math.min(0.09, far * 0.5), mob.getDeltaMovement().y, way.z / far * Math.min(0.09, far * 0.5));
            return false;
        }

        /** The game's own {@code moveTo} is content a block short, and leads a wide body by the corner of the cells it fills. */
        private void go(Vec3 to) {
            // one that hardly moves by itself (the Ingestor) would not cover two blocks before it is given up
            double speed = Math.max(0.8, 0.12 / Math.max(0.01, mob.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)));
            double corner = (int) (mob.getBbWidth() + 1) * 0.5 - 0.5;
            var path = mob.getNavigation().createPath(BlockPos.containing(to.x - corner, to.y, to.z - corner), 0);
            if (path == null || !path.canReach() || !mob.getNavigation().moveTo(path, speed)) mob.getNavigation().moveTo(to.x, to.y, to.z, speed);
        }

        private void face(Spot.Place at) {
            Vec3 look = at.other() == null ? at.look() : at.other().getBoundingBox().getCenter();
            mob.getLookControl().setLookAt(look.x, look.y, look.z, 20, 40);
            float yaw = (float) (Mth.atan2(look.z - mob.getZ(), look.x - mob.getX()) * Mth.RAD_TO_DEG) - 90;
            if (Math.abs(Mth.wrapDegrees(yaw - mob.getYRot())) < 8) return;
            mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw, 12));
            mob.yBodyRot = mob.getYRot();
        }

        @Override
        public void stop() {
            if (now != null) {
                if (t >= 0 && t < now.ticks() - 1) ((GeoEntity) mob).stopTriggeredAnim(Anims.MOOD, now.clip()); // something came up
                double r = Math.max(0.01, MobLifeConfig.pastimeRate());
                ready.put(now, mob.tickCount + (int) (MobLifeConfig.pastimeCooldown() * (0.6 + 0.8 * mob.getRandom().nextDouble()) / r));
                next = mob.tickCount + (int) (MobLifeConfig.pastimeGap() * (0.4 + 1.2 * mob.getRandom().nextDouble()) / r);
            }
            now = null;
            if (!afloat) mob.getNavigation().stop();
        }
    }
}
