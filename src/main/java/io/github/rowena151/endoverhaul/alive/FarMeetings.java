package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.endfolk.EndermanArts;
import io.github.rowena151.endoverhaul.endfolk.EndermanCompany;
import io.github.rowena151.endoverhaul.endfolk.EndermanPose;
import io.github.rowena151.endoverhaul.endfolk.Gestures;
import io.github.rowena151.endoverhaul.alive.Encounters.Meet;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;

/**
 * Meetings of those that don't live together (Rowen 2026-12-23: "creatures that aren't going to interact every day", on the
 * edges of biomes "or only when taken away into a pretty new area"). The table is {@link Encounters#rows}.
 */
final class FarMeetings {
    private FarMeetings() {}

    /** The moth goes to the top of {@code o}'s head, {@code low} blocks under where its box ends and {@code ahead} before its middle, and folds its wings there; true once it sits. */
    static boolean perch(ChorusMoth moth, LivingEntity o, double low, double ahead) {
        Vec3 way = Vec3.directionFromRotation(0, o.yBodyRot).scale(ahead), at = new Vec3(o.getX() + way.x, o.getBoundingBox().maxY - low, o.getZ() + way.z);
        if (!moth.resting()) {
            moth.getMoveControl().setWantedPosition(at.x, at.y, at.z, 1.0);
            if (at.distanceToSqr(moth.position()) > 0.3) return false;
            moth.setResting(true);
        }
        moth.setPos(at);
        moth.setYRot(o.yBodyRot); // it looks the way they look
        moth.yBodyRot = moth.yHeadRot = o.yBodyRot;
        moth.setDeltaMovement(Vec3.ZERO);
        return true;
    }

    /** A Tear Frog snaps twice at a moth that dances round it, and misses; then the moth comes down on the frog's own head, where no tongue reaches. */
    static boolean snap(Meet g, PathfinderMob me, LivingEntity o, int t) {
        ChorusMoth moth = (ChorusMoth) me;
        TearFrog frog = (TearFrog) o;
        g.hold(o, 20);
        if (t < 130) {
            double a = me.getId() * 1.7 + t * 0.07;
            Vec3 nose = Vec3.directionFromRotation(0, o.yBodyRot).scale(1.4);
            if (t % 50 > 24) me.getMoveControl().setWantedPosition(o.getX() + nose.x, o.getY() + 0.7, o.getZ() + nose.z, 1.2); // right before its nose
            else me.getMoveControl().setWantedPosition(o.getX() + Math.cos(a) * 1.5, o.getY() + 1 + 0.3 * Mth.sin(t * 0.09F), o.getZ() + Math.sin(a) * 1.5, 1.2);
            if ((t == 50 || t == 100) && (frog.getPose() == Pose.STANDING || frog.getPose() == Pose.CROAKING)) {
                frog.setPose(Pose.USING_TONGUE);
                frog.playSound(SoundEvents.FROG_TONGUE, 1.0F, 1.1F);
                moth.takeFright(o.position());
            }
            if ((t == 62 || t == 112) && frog.getPose() == Pose.USING_TONGUE) {
                frog.setPose(Pose.STANDING);
                Antics.play(o, "miss_shake", 28); // there is nothing on it
            }
            return true;
        }
        if (g.there == 0 && !perch(moth, o, 0, 0)) return t < 300;
        int n = ++g.there;
        if (n < 140) {
            if (n == 6 || n == 80) Antics.play(o, "moth_hold", 56); // it can feel that
            if (n == 24) Antics.play(moth, "land_unfurl", 72);
            return perch(moth, o, 0, 0);
        }
        if (n == 140) {
            frog.croak();
            frog.chorus().swell();
            moth.takeFright(o.position().add(me.getLookAngle().scale(-1)));
        }
        return n < 170;
    }

    /** How far a Stilled's bowed head is below the top of its box. */
    static final double STOOP = 0.33;

    /** A moth settles on a freed Stilled, and the one that was kept still for so long keeps still for it. */
    static boolean settle(Meet g, PathfinderMob me, LivingEntity o, int t) {
        ChorusMoth moth = (ChorusMoth) me;
        g.hold(o, 20);
        if (g.there == 0 && !perch(moth, o, STOOP, 0.2)) return t < 300;
        int n = ++g.there;
        if (n == 20 || n == 200) Antics.play(moth, "land_unfurl", 72);
        if (n == 40) Antics.play(o, "free_moth_wonder", 92);
        if (n < 300) return perch(moth, o, STOOP, 0.2);
        if (n == 300) moth.takeFright(o.position().add(o.getLookAngle().scale(-1)));
        if (n >= 312 && g.times == 0 && Encounters.answer(o, "greet", me)) g.times = n; // as soon as its hands are free
        return g.times == 0 ? n < 400 : n < g.times + 18;
    }

    /** An Enderman with empty hands and nothing on its mind. */
    static boolean gentle(LivingEntity e) {
        return e instanceof EnderMan man && EndermanArts.ours(man) && man.getTarget() == null && !man.isCreepy() && man.getCarriedBlock() == null && EndermanCompany.doing(man) == null;
    }

    /** Whether {@code o} stands or floats where {@code me}, on its feet, gets its hands on it, and is nobody's just now. */
    static boolean inReach(LivingEntity me, LivingEntity o) {
        return Math.abs(o.getY() - me.getY()) < (o instanceof Scutter ? 0.6 : 1) && !o.isPassenger() && !o.isVehicle() && !(o instanceof PathfinderMob m && (m.isLeashed() || Mind.tempted(m)));
    }

    /** Ticks an Enderman holds a Scutter, bending down for it and setting it down again included; ticks it strokes a Grazer. */
    static final int LIFT = 150, STROKE = 110;

    /** An Enderman picks a Scutter up like a block. It rolls up; it is looked at for a while, and set down where it was. */
    static boolean lift(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Scutter ball = (Scutter) o;
        if (!gentle(me) || Encounters.taken(o, me)) return false;
        g.hold(o, 20);
        if (g.there == 0) {
            if (!Encounters.reach(me, o, 0.35, 0.8, t)) return t < 200;
            Vec3 way = o.position().subtract(me.position()).multiply(1, 0, 1).normalize();
            me.setYRot(Mth.approachDegrees(me.getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, 12));
            if (Vec3.directionFromRotation(0, me.yBodyRot).dot(way) < 0.96) return t < 240; // it turns to it first
            // room for it all the way up, and ground under it in case it is dropped
            Vec3 out = before(me).subtract(o.position()).multiply(1, 0, 1);
            if (!inReach(me, o) || !o.onGround() || ball.curled() || !Encounters.ground(o, out) || !me.level().noCollision(o, o.getBoundingBox().expandTowards(out.x, 1.9, out.z).move(0, 0.01, 0))) return false;
            g.at = o.position();
            Gestures.play(me, Gestures.Gesture.CRADLE, LIFT);
        }
        int n = ++g.there;
        me.getNavigation().stop();
        me.getLookControl().setLookAt(o, 30, 40);
        if (n == 8) ball.curl(LIFT + 10);
        if (n == EndermanPose.GRIP || n == LIFT - EndermanPose.GRIP) o.playSound(io.github.rowena151.endoverhaul.registry.ModSounds.SCUTTER_STEP.get(), 0.8F, 0.9F);
        if (n == LIFT / 2) me.playSound(SoundEvents.ENDERMAN_AMBIENT, 0.6F, 0.8F);
        if (n >= EndermanPose.GRIP && n <= LIFT - EndermanPose.GRIP) {
            if (!ball.curled() || o.hurtTime > 0 || o.distanceToSqr(me) > 9) return false; // it was hit, or one of them is gone
            float up = EndermanPose.at(Gestures.Gesture.CRADLE, Math.min(n + SHOWN, LIFT - EndermanPose.GRIP), LIFT).hands()[1], low = EndermanPose.at(Gestures.Gesture.CRADLE, EndermanPose.GRIP, LIFT).hands()[1];
            double part = Mth.clamp((up - low) / 1.4, 0, 1);
            Vec3 before = before(me);
            o.setPos(Mth.lerp(part, g.at.x, before.x), Math.max(g.at.y, me.getY() + (up - low)), Mth.lerp(part, g.at.z, before.z));
            o.setDeltaMovement(Vec3.ZERO);
            o.resetFallDistance();
        }
        if (n == LIFT) g.times = 1; // all of it done
        if (n == LIFT + 28 && !ball.curled()) Antics.play(o, "look_shake", 48); // up at whoever that was, and it shakes itself out
        return n < LIFT + 78;
    }

    /** Ticks a client shows a creature's place late, but not a gesture. */
    private static final int SHOWN = 3;
    /** How far before its middle an Enderman holds a small creature: as far as its hands are out. */
    private static final double CARRY = 1.45;

    private static Vec3 before(LivingEntity me) {
        return me.position().add(Vec3.directionFromRotation(0, me.yBodyRot).scale(CARRY));
    }

    /** An Enderman bends down to a Grazer and strokes its back with both hands, and the Grazer likes it. */
    static boolean stroke(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (!gentle(me) || Encounters.taken(o, me)) return false;
        g.hold(o, 20);
        if (g.there == 0) {
            if (!Encounters.reach(me, o, 0.45, 0.8, t)) return t < 200;
            Vec3 way = o.position().subtract(me.position()).multiply(1, 0, 1).normalize();
            me.setYRot(Mth.approachDegrees(me.getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, 12));
            if (Vec3.directionFromRotation(0, me.yBodyRot).dot(way) < 0.9) return t < 240;
            if (!inReach(me, o)) return false;
            Gestures.play(me, Gestures.Gesture.STROKE, STROKE);
        }
        int n = ++g.there;
        me.getNavigation().stop();
        me.getLookControl().setLookAt(o, 30, 40);
        if (n == 20) me.playSound(SoundEvents.ENDERMAN_AMBIENT, 0.6F, 0.7F);
        if (n == 25) Antics.play(o, "hand_glad", 80);
        if (n == 80 && o instanceof io.github.rowena151.endoverhaul.entity.BreathGrazer b) b.breathe(16); // it sighs
        if (n == STROKE) g.times = 1;
        return n < STROKE;
    }

    /** A bee and a moth, one of the day and one of the night, go up round each other. */
    static boolean waltz(Meet g, PathfinderMob me, LivingEntity o, int t) {
        ChorusMoth moth = (ChorusMoth) o;
        if (moth.resting()) return false;
        g.hold(o, 20);
        if (t == 6 || t == 74 || t == 142) Antics.play(o, "air_waltz", 64);
        if (t == 212) Antics.play(o, "air_display", 48); // it takes its leave
        if (t == 0) g.at = me.position().add(o.position()).scale(0.5);
        double a = t * 0.09, r = 0.9 + 0.3 * Mth.sin(t * 0.04F), y = g.at.y + 0.3 + Math.min(1.6, t * 0.008);
        me.getMoveControl().setWantedPosition(g.at.x + Math.cos(a) * r, y + 0.25 * Mth.sin(t * 0.11F), g.at.z + Math.sin(a) * r, 1.0);
        if (t >= 212) moth.hangAt(moth.position(), 1, me.position());
        else moth.getMoveControl().setWantedPosition(g.at.x - Math.cos(a) * r, y - 0.25 * Mth.sin(t * 0.11F), g.at.z - Math.sin(a) * r, 1.2);
        me.getLookControl().setLookAt(o, 30, 30);
        return t < 260;
    }

    /** A dog has found a bone with somebody in it: it noses it, tugs at it, sits back and thinks; then the bone gets up and clacks at it. */
    static boolean fetch(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Wolf wolf = (Wolf) me;
        Knucklebone crab = (Knucklebone) o;
        if (crab.getTarget() != null) return false; // it is out, and angry
        if (g.there == 0) {
            if (o.distanceToSqr(me) < 9) crab.hide(60);
            if (!Encounters.reach(me, o, 0.3, 1.0, t)) return t < 300;
        }
        int n = g.there++;
        me.getLookControl().setLookAt(o, 30, 40);
        if (n < 150) me.getNavigation().stop();
        if (n < 100 && n % 20 == 0) crab.hide(60);
        if (n == 8 || n == 104) wolf.setIsInterested(true); // its head on one side
        if (n == 40 || n == 150) wolf.setIsInterested(false);
        Vec3 to = o.position().subtract(me.position()).multiply(1, 0, 1).normalize();
        int pull = (n - 48) % 16;
        if (n == 44) Antics.play(crab, "fetch_tug", 56);
        if (n >= 48 && n < 96 && pull < 6) { // three tugs, and it comes along a bit each time
            Vec3 back = to.scale(-0.07);
            if (Encounters.ground(o, back.scale(14)) && Encounters.ground(me, back.scale(14))) {
                o.move(MoverType.SELF, back); // shut in, it holds still against anything softer
                me.move(MoverType.SELF, back);
            }
            if (pull == 0) crab.playSound(io.github.rowena151.endoverhaul.registry.ModSounds.KNUCKLEBONE_CLACK.get(), 0.35F, 0.8F);
            if (n == 48) wolf.playSound(SoundEvents.WOLF_GROWL, 0.5F, 1.4F);
        }
        if (n < 150) return true;
        if (g.times == 0) {
            if (crab.shut()) return n < 260;
            g.times = n;
            crab.playSound(io.github.rowena151.endoverhaul.registry.ModSounds.KNUCKLEBONE_CLACK.get(), 1.0F, 1.0F);
            wolf.playSound(SoundEvents.WOLF_AMBIENT, 1.0F, 1.3F);
            if (me.onGround() && Encounters.ground(me, to.scale(-1))) me.setDeltaMovement(to.x * -0.35, 0.32, to.z * -0.35);
        }
        g.hold(o, 20);
        int since = n - g.times; // once round it for joy
        if (since == 2) Antics.play(crab, "fetch_free", 44);
        if (since > 15 && since % 8 == 0) {
            double a = Math.atan2(me.getZ() - o.getZ(), me.getX() - o.getX()) + 0.9;
            me.getNavigation().moveTo(o.getX() + Math.cos(a) * 2.6, o.getY(), o.getZ() + Math.sin(a) * 2.6, 1.3);
        }
        return since < 130;
    }

    /** How far she settles down over it: its legs are in her feathers, and it is rounder than its box. */
    static final double SUNK = 0.3;

    /** A hen finds something round and warm: up she gets, and sits on it until it unrolls. */
    static boolean brood(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Scutter ball = (Scutter) o;
        if (g.there == 0) {
            if (!ball.curled() && o.distanceToSqr(me) < 6) ball.curl(400);
            if (!Encounters.reach(me, o, 0.15, 1.0, t)) return t < 300;
            if (!ball.curled()) ball.curl(400);
        }
        int n = ++g.there;
        Vec3 way = Vec3.directionFromRotation(0, me.getYRot());
        if (n == 12) {
            me.getNavigation().stop();
            me.setDeltaMovement(o.position().subtract(me.position()).multiply(1, 0, 1).scale(0.12).add(0, 0.38, 0));
        }
        if (n < 22) return ball.curled();
        if (n < 340 && ball.curled()) {
            me.setPos(o.getX(), o.getBoundingBox().maxY - SUNK, o.getZ()); // right over its middle, where neither pushes the other
            if (n % 70 == 10) me.setYRot(me.getYRot() + 40); // shuffles round on it
            me.setDeltaMovement(Vec3.ZERO);
            me.fallDistance = 0;
            if (n % 90 == 40) me.playSound(SoundEvents.CHICKEN_AMBIENT, 0.6F, 0.85F);
            return true;
        }
        if (g.times++ == 0) { // it stirs under her
            ball.curl(0);
            me.setDeltaMovement(way.x * 0.22, 0.4, way.z * 0.22);
            me.playSound(SoundEvents.CHICKEN_AMBIENT, 1.0F, 1.3F);
        }
        if (g.times == 16) Antics.play(o, "look_shake", 48); // rid of her
        me.getLookControl().setLookAt(o, 30, 40);
        return g.times < 66;
    }

    /** An Armadillo and a Scutter, each of which rolls up when it isn't sure: both do, both peep out, and both do it again. */
    static boolean mirror(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Armadillo dillo = (Armadillo) me;
        Scutter scutter = (Scutter) o;
        g.hold(o, 20);
        dillo.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET); // its brain has other plans
        if (g.there == 0 && !Encounters.reach(me, o, 0.9, 1.0, t)) return t < 300;
        int n = g.there++;
        me.getLookControl().setLookAt(o, 30, 40);
        if (n == 10 || n == 170) {
            dillo.getBrain().setMemoryWithExpiry(MemoryModuleType.DANGER_DETECTED_RECENTLY, true, 80);
            scutter.curl(n == 10 ? 90 : 70);
        }
        if (n == 114 && !scutter.curled()) Antics.play(o, "rear_notice", 52); // up to look over at the other ball
        if (n == 310) Antics.play(o, "bow_greet", 56);
        return n < 368;
    }

    /** A cat has found something that is warm and gives light: it lies down by the lamp and purrs. */
    static boolean hearth(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Cat cat = (Cat) me;
        if (g.there == 0) {
            if (!Encounters.reach(me, o, 0.7, 0.8, t)) return t < 300;
        }
        int n = g.there++;
        if (n < 135) g.hold(o, 10);
        if (o.distanceToSqr(me) > 9) return false; // its light goes on
        if (n == 30) Antics.play(o, "hearth_warm", 100);
        if (n == 34) o.playSound(ModSounds.WICK_FREE.get(), 0.4F, 1.1F);
        if (n < 25) return true;
        cat.setLying(true);
        if (n % 60 == 30) cat.playSound(SoundEvents.CAT_PURR, 0.6F, 1.0F);
        return n < 900;
    }

    /** An Iron Golem, made to stand guard, holds out a flower to one that was. */
    static boolean flower(Meet g, PathfinderMob me, LivingEntity o, int t) {
        IronGolem golem = (IronGolem) me;
        if (g.there == 0 && !Encounters.reach(me, o, 1.6, 0.7, t)) return t < 300;
        int n = g.there++;
        g.hold(o, 20);
        me.getLookControl().setLookAt(o, 20, 40);
        if (n == 8) golem.offerFlower(true);
        if (n == 40) {
            Encounters.answer(o, "greet", me); // it turns to it
            Antics.play(o, "flower_take", 106);
        }
        if (n == 42) o.playSound(ModSounds.STILLED_STEP.get(), 0.7F, 0.9F);
        if (n == 108) o.playSound(ModSounds.STILLED_FREE.get(), 0.7F, 0.9F);
        if (n == 170) golem.offerFlower(false);
        return n < 180;
    }

    /** A First and what the dragons made of its own: each shows the other what is left of the halo, then the First stoops, and is answered. */
    static boolean kin(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (g.there == 0 && !Encounters.reach(me, o, 2.4, 0.9, t)) return t < 300;
        int n = g.there++;
        g.hold(o, 20);
        me.getNavigation().stop();
        me.getLookControl().setLookAt(o, 20, 40);
        if (n < 50 && me.distanceToSqr(o) < 4.4) me.getMoveControl().strafe(-1, 0); // its arms need the room
        if (n >= 5 && n < 50 && g.times == 0 && Encounters.answer(o, "greet", me)) g.times = 1; // it knows what comes to it
        if (n == 55) Antics.play(me, "kin_halo", 84);
        if (n == 66) Antics.play(o, "free_kin", 84);
        if (n == 155) Antics.play(me, "stoop", 78);
        if (n == 170) Antics.play(o, "free_kin_answer", 76);
        return n < 252;
    }

    /** Under a Puffwisp everything weighs less: a Scutter hops, the Puffwisp puffs, and up it goes and comes down slowly. */
    static boolean bob(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 20);
        double dx = o.getX() - me.getX(), dz = o.getZ() - me.getZ();
        if (g.there == 0) {
            if (dx * dx + dz * dz > 1.2) {
                if (t % 10 == 0) me.getNavigation().moveTo(o.getX(), me.getY(), o.getZ(), 1.0);
                else if (me.getNavigation().isDone() && dx * dx + dz * dz < 9) me.getMoveControl().setWantedPosition(o.getX(), me.getY(), o.getZ(), 1.0); // a path ends a block short
                return t < 300;
            }
            me.getNavigation().stop();
        }
        me.resetFallDistance();
        if (g.there < 26 && !me.onGround()) return t < 700; // still on its way down
        int n = ++g.there;
        me.getLookControl().setLookAt(o, 30, 60);
        if (n == 7) { // it has come to a stand: both gather themselves for it
            Antics.play(me, "lift_play", 60);
            Antics.play(o, "lift_tend", 36);
        }
        if (n == 26) {
            ((Puffwisp) o).pulse();
            me.setDeltaMovement(0, 0.6, 0); // it jumped just as the lift came
            me.hasImpulse = true;
            me.resetFallDistance();
        }
        if (n >= 70) {
            g.there = 0;
            g.times++;
        }
        return g.times < 5 && t < 700;
    }

    /** It lies down to sleep in the lee of something very big that has been told to wait. */
    static boolean lean(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (!Encounters.reach(me, o, 0.25, 0.8, t)) return t < 300;
        if (g.there == 4) Antics.play(me, "lean_rub", 52);
        if (g.there == 22) Antics.play(o, Mth.wrapDegrees((float) (Mth.atan2(me.getZ() - o.getZ(), me.getX() - o.getX()) * Mth.RAD_TO_DEG) - 90 - o.yBodyRot) < 0 ? "kneel_heed_left" : "kneel_heed_right", 88);
        if (g.there++ < 58) return true;
        if (Minds.of(me) instanceof Mind m) m.settleHere();
        return false;
    }

    /** Ticks into a round of {@link #whack} at which the calf gives up on the hole. */
    private static final int WHACK_OUT = 98;

    /** A young Vaulter springs at a Shardmole, which is gone into the ground, and comes up somewhere else. */
    static boolean whack(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Shardmole mole = (Shardmole) o;
        if (g.there == 0) {
            if (mole.burrowed() || !Encounters.reach(me, o, 1.5, 1.2, t)) return t < 400;
            if (!mole.canDig()) return false;
            g.there = -10; // it comes to a stand first
        }
        int n = g.there++;
        if (g.there == 0) g.there = 1;
        g.hold(o, 10);
        if (n == 23) g.at = mole.position();
        boolean gone = n >= 23 && n < WHACK_OUT; // it keeps to the hole, whatever is going on behind it
        Vec3 eye = gone ? g.at : o.getEyePosition(), to = (gone ? g.at : o.position()).subtract(me.position()).multiply(1, 0, 1);
        me.getLookControl().setLookAt(eye.x, eye.y, eye.z, 40, 60);
        if (to.lengthSqr() > 0.04 && (n < 23 || n >= WHACK_OUT)) {
            me.setYRot(Mth.approachDegrees(me.getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90, 14));
            me.yBodyRot = me.getYRot();
        }
        to = to.normalize();
        if (n == -1) Antics.play(me, "pounce_play", 52); // down on its front, tail up
        if (n == 22 && me.onGround()) me.setDeltaMovement(to.x * 0.3, 0.36, to.z * 0.3);
        if (n == 24) mole.setBurrowed(true);
        if (n == 53) Antics.play(me, "hole_sniff", 44);
        if (n == 52) tunnel(mole);
        if (n == 66 && mole.burrowed()) mole.setBurrowed(false);
        if (n == 76) Antics.play(mole, "behind_peek", 48); // up behind it, to see it dig
        if (n == WHACK_OUT + 6) Antics.play(me, "startle_up", 38);
        if (n >= 142) {
            g.there = 0;
            g.times++;
        }
        return g.times < 3 && t < 740;
    }

    /** Dug in, it goes a few blocks through the ground to where it can come up. */
    private static void tunnel(Shardmole mole) {
        if (!mole.burrowed() || mole.isLeashed()) return;
        for (int i = 0; i < 12; i++) {
            double a = mole.getRandom().nextDouble() * Math.PI * 2, r = 2 + mole.getRandom().nextDouble() * 1.5;
            BlockPos p = BlockPos.containing(mole.getX() + Math.cos(a) * r, mole.getY(), mole.getZ() + Math.sin(a) * r);
            var below = mole.level().getBlockState(p.below());
            if (!below.isSolidRender(mole.level(), p.below()) || below.getDestroySpeed(mole.level(), p.below()) < 0 || !mole.level().getBlockState(p).isAir()) continue;
            if (!mole.level().isUnobstructed(mole, net.minecraft.world.phys.shapes.Shapes.create(mole.getBoundingBox().move(Vec3.atBottomCenterOf(p).subtract(mole.position()))))) continue;
            // not under a fence or a wall: somebody may keep it in there
            if (mole.level().clip(new ClipContext(mole.position().add(0, 0.3, 0), Vec3.atBottomCenterOf(p).add(0, 0.3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mole)).getType() != HitResult.Type.MISS) continue;
            mole.setPos(Vec3.atBottomCenterOf(p));
            return;
        }
    }

    /** A Tear Frog and a frog from here croak at each other, turn and turn about. */
    static boolean duet(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Frog other = (Frog) o;
        if (((TearFrog) me).chorus().hushed()) { // somebody walked up: both fall silent
            quiet(me);
            quiet(other);
            return false;
        }
        me.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        g.hold(o, 20);
        if (g.there == 0 && !Encounters.reach(me, o, 1.6, 1.6, t)) {
            quiet(me); // one that croaks stands still: they come together first
            quiet(other);
            return t < 300;
        }
        int n = g.there++, beat = n % 90;
        me.getLookControl().setLookAt(o, 30, 40);
        // a frog's brain croaks as it likes, over the other, and stops when it likes: here each keeps to its turn
        if (beat < 6 || beat >= 45) quiet(me);
        if (beat < 45) quiet(other);
        if (beat == 0) Antics.play(me, "duet_call", 45);
        if (beat == 6) ((TearFrog) me).croak();
        if (beat >= 6 && beat < 45) ((TearFrog) me).chorus().swell();
        if (beat == 46) Antics.play(me, "duet_listen", 40);
        if (beat == 45) other.playSound(SoundEvents.FROG_AMBIENT, 1.0F, 1.0F);
        if (beat >= 45 && beat < 80 && other.getPose() == Pose.STANDING) other.setPose(Pose.CROAKING);
        if (beat == 80) quiet(other);
        return n < 350;
    }

    private static void quiet(LivingEntity frog) {
        if (frog.getPose() == Pose.CROAKING) frog.setPose(Pose.STANDING);
    }

    /** A Tear Frog hops up on a Knucklebone's bone and is carried about on it; it croaks from up there, and hops off again. */
    static boolean ferry(Meet g, PathfinderMob me, LivingEntity o, int t) {
        TearFrog frog = (TearFrog) me;
        Knucklebone crab = (Knucklebone) o;
        if (frog.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) frog.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET); // its brain walks it about besides
        if (crab.shut() || crab.getTarget() != null || crab.moving() || crab.company().busy() || crab.isLeashed()) return false;
        if (g.there == 0) {
            // somebody rides it already, or is on the way up
            if (!o.level().getEntitiesOfClass(TearFrog.class, o.getBoundingBox().inflate(1.5, 1.5, 1.5), f -> f != me && (f.getPose() == Pose.LONG_JUMPING || f.getY() > o.getY() + 0.5)).isEmpty()) return false;
            g.hold(o, 20);
            quiet(me); // one that croaks stands still
            // a path can end over a block short, and a swimmer's body takes no step without one: it leaps from there
            if (!Encounters.reach(me, o, 1.5, 1.6, t)) return t < 300;
            if (Math.abs(o.getY() - me.getY()) > 1) return false; // out of a hop's reach
            g.at = me.position();
            g.there = 1;
            me.setPose(Pose.LONG_JUMPING);
            return true;
        }
        int n = ++g.there;
        if (n < 12) { // up it goes
            double u = n / 12.0;
            Vec3 top = new Vec3(o.getX(), o.getBoundingBox().maxY, o.getZ());
            if (!put(me, g.at.lerp(top, u).add(0, 2.4 * u * (1 - u), 0))) return false;
            g.hold(o, 5);
            return true;
        }
        if (n == 12 && me.getPose() == Pose.LONG_JUMPING) me.setPose(Pose.STANDING);
        if (n < 260) {
            if (!put(me, new Vec3(o.getX(), o.getBoundingBox().maxY - 0.06, o.getZ()))) return false; // under a low roof it slips off
            me.resetFallDistance();
            me.setYRot(o.yBodyRot);
            me.yBodyRot = me.yHeadRot = o.yBodyRot;
            if (n == 13) { // it feels that
                Antics.play(me, "ferry_perch", 42);
                Antics.play(o, "ferry_feel", 60);
            }
            if (n == 78 || n == 162) Antics.play(me, "ferry_ride", 80);
            if (n == 250) crab.getNavigation().stop();
            if (n < 76 || n >= 250) g.hold(o, 5);
            else if (n % 50 == 26 || n % 10 == 6 && crab.getNavigation().isDone()) { // and off with it, till it finds a way
                Vec3 on = net.minecraft.world.entity.ai.util.LandRandomPos.getPos(crab, 7, 2);
                if (on != null) crab.getNavigation().moveTo(on.x, on.y, on.z, 0.9);
            }
            if (frog.getPose() == Pose.CROAKING) quiet(frog); // up there it holds itself as somebody carried does
            if ((n == 110 || n == 200) && !frog.chorus().hushed()) frog.croak();
            return true;
        }
        if (n == 260) {
            Vec3 way = Vec3.directionFromRotation(0, o.yBodyRot).yRot(1.6F);
            if (!Encounters.ground(o, way)) way = way.reverse();
            if (!Encounters.ground(o, way)) return false; // the void on both sides: it slides down where it is
            me.setDeltaMovement(way.scale(0.22).add(0, 0.36, 0));
            me.hasImpulse = true;
        }
        g.hold(o, 5);
        if (n == 262) Antics.play(o, "ferry_off", 46);
        return n < 306;
    }

    /** Moves {@code me} to {@code at}, unless there is a block in the way. */
    private static boolean put(PathfinderMob me, Vec3 at) {
        if (!me.level().noCollision(me, me.getBoundingBox().move(at.subtract(me.position())).deflate(1.0E-3))) return false;
        me.setPos(at);
        me.setDeltaMovement(Vec3.ZERO);
        return true;
    }

    /** The blind one listens for the one that can see: that walks a few steps ahead, waits, and is found by its footfalls, three times over. */
    static boolean lead(Meet g, PathfinderMob me, LivingEntity o, int t) {
        // a noise is worth more to it than a guide; and the guide may have a player's eyes to answer
        if (!((io.github.rowena151.endoverhaul.peeled.Peeled) me).calm() || !((io.github.rowena151.endoverhaul.peeled.Peeled) o).calm()) return false;
        PathfinderMob guide = (PathfinderMob) o;
        if (g.there == 0) { // a leg begins with the two of them together
            g.hold(o, 20);
            if (!Encounters.reach(me, o, 0.8, 0.7, t)) {
                // it has stopped ahead, and holds out a hand for the other to come to
                if (g.times > 0 && o.distanceTo(me) > 2.5 && (g.at = g.at.add(1, 0, 0)).x == 14) Antics.play(o, "lead_wait", 50);
                return t < 1400;
            }
            g.at = Vec3.ZERO;
            if (g.times == 3) g.times = 10;
            else Antics.play(o, "lead_show", 44);
        }
        int n = ++g.there;
        if (g.times == 10) { // together, a while
            g.hold(o, 20);
            me.getLookControl().setLookAt(o, 10, 40);
            if (n == 8) Antics.play(o, "lead_met", 78);
            if (n == 14) Antics.play(me, "lead_met", 78);
            return n < 98;
        }
        if (n < 40) {
            g.hold(o, 5);
            return true;
        }
        if (n < 100) {
            me.getNavigation().stop();
            if (n == 50) {
                Vec3 on = net.minecraft.world.entity.ai.util.LandRandomPos.getPosAway(guide, 8, 2, me.position());
                if (on != null) guide.getNavigation().moveTo(on.x, on.y, on.z, 0.7);
            }
            if (n == 62) Antics.play(me, "lead_hear", 36); // it hears where that went
            return true;
        }
        g.there = 0;
        g.times++;
        return true;
    }

    /** What is coming apart stands before a light it remembers: that goes round its head, stands in its two hands a while, and is let go. */
    static boolean reach(Meet g, PathfinderMob me, LivingEntity o, int t) {
        var mote = (io.github.rowena151.endoverhaul.mote.VoidMote) o;
        if (g.there == 0) {
            mote.drawTo(new Vec3(o.getX(), me.getEyeY(), o.getZ())); // it has seen it too: it hangs there and sinks to its height
            if (!Encounters.reach(me, o, 1.6, 0.6, t)) return t < 300; // a path to what hangs over its head ends a block short
            Encounters.answer(me, "perk", o);
        }
        int n = ++g.there;
        me.getNavigation().stop();
        me.getLookControl().setLookAt(o, 8, 40);
        Vec3 ahead = Vec3.directionFromRotation(0, me.yBodyRot);
        if (n < 350) {
            double a = Math.atan2(o.getZ() - me.getZ(), o.getX() - me.getX()) + 0.8; // always a little ahead of it, as fast as it can go
            mote.drawTo(new Vec3(me.getX() + Math.cos(a) * 0.9, me.getEyeY() + 0.15 * Mth.sin(n * 0.06F), me.getZ() + Math.sin(a) * 0.9));
        } else if (n < 452) mote.drawTo(new Vec3(me.getX() + ahead.x * 1.15, me.getEyeY() - 0.65, me.getZ() + ahead.z * 1.15));
        else mote.drawTo(new Vec3(me.getX() + ahead.x * 1.1, me.getEyeY() + 1.6, me.getZ() + ahead.z * 1.1));
        if (n == 350) Antics.play(me, "reach_cup", 96);
        if (n == 447) Antics.play(me, "reach_let", 76);
        return n < 528;
    }
}
