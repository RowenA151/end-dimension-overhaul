package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.alive.Encounters.Meet;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.hollow.Hollow;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

/**
 * What the First do with each other at their wells, and those that came of them: the Peeled, the Hollow, the eyes that watch
 * them all, and the Keeper at its door ({@link Encounters}). Clips: {@code scripts/models/first_pastimes.py}.
 */
final class FirstMeetings {
    private FirstMeetings() {}

    static boolean idle(PathfinderMob a, LivingEntity b) {
        return a != b && ((TheFirst) a).idle() && ((TheFirst) b).idle() && !((TheFirst) b).isAggressive() && !((TheFirst) b).pilgrim() && b.onGround() && Math.abs(b.getY() - a.getY()) < 0.6;
    }

    static boolean calm(PathfinderMob a, LivingEntity b) {
        return a != b && ((Manners.Mannered) a).calm() && ((Manners.Mannered) b).calm() && Math.abs(b.getY() - a.getY()) < 1.2;
    }

    /** Not one of its own crew: that one has just got out of it in a fight, and runs. */
    static boolean bare(PathfinderMob a, LivingEntity b) {
        return ((ThresholdKeeper) a).calm() && !(b instanceof io.github.rowena151.endoverhaul.shellless.ShelllessShulker s && s.ofCrew()) && !b.isPassenger() && b.onGround() && Math.abs(b.getY() - a.getY()) < 1.2;
    }

    static boolean leisure(PathfinderMob a, LivingEntity b) {
        return a != b && ((Onlooker) a).atLeisure() && ((Onlooker) b).atLeisure() && ((Onlooker) a).lookTarget() == ((Onlooker) b).lookTarget();
    }

    /** Walks up to {@code o} and stands before it, the two of them face to face: the ticks since then, 0 on the way, -1 if nothing comes of it. */
    private static int before(Meet g, PathfinderMob me, LivingEntity o, double near, int t) {
        g.hold(o, 20);
        if (g.there == 0 && !Encounters.reach(me, o, near, 0.6, t)) return t < 300 ? 0 : -1;
        me.getNavigation().stop();
        if (g.there < STOOD && me.onGround()) {
            // a First's stride carries it on: it stops short, or takes the step back
            Vec3 way = o.position().subtract(me.position()).multiply(1, 0, 1);
            if (way.length() < near + (me.getBbWidth() + o.getBbWidth()) / 2 && !Encounters.ground(me, way.normalize().scale(-0.6))) way = Vec3.ZERO; // a brink at its back
            double off = way == Vec3.ZERO ? 0 : way.length() - near - (me.getBbWidth() + o.getBbWidth()) / 2;
            me.setDeltaMovement(way.normalize().scale(Math.abs(off) < 0.05 ? 0 : Mth.clamp(off * 0.4, -0.1, 0.1)).add(0, me.getDeltaMovement().y, 0));
        }
        face(me, o);
        if (o instanceof PathfinderMob m && m.getNavigation().isDone()) face(m, me);
        return ++g.there;
    }

    private static void face(PathfinderMob me, LivingEntity o) {
        me.getLookControl().setLookAt(o, 10, 40);
        float yaw = (float) (Mth.atan2(o.getZ() - me.getZ(), o.getX() - me.getX()) * Mth.RAD_TO_DEG) - 90;
        if (Math.abs(Mth.wrapDegrees(yaw - me.getYRot())) < 4) return;
        me.setYRot(Mth.approachDegrees(me.getYRot(), yaw, 9));
        me.yBodyRot = me.getYRot();
    }

    /** Ticks two stand before each other before anything is done: a turn to face has to be over. */
    private static final int STOOD = 14;

    /** One sets the other's robe to rights. */
    static boolean robe(Meet g, PathfinderMob me, LivingEntity o, int t) {
        int n = before(g, me, o, 0.85, t);
        if (n == STOOD) {
            Antics.play(me, "kin_robe", 126);
            Antics.play(o, "kin_robed", 126);
        }
        if (n == STOOD + 112) o.playSound(ModSounds.THE_FIRST_ANSWER.get(), 0.5F, 0.9F);
        return n >= 0 && n < STOOD + 130;
    }

    /** One hands the other a light. */
    static boolean handOver(Meet g, PathfinderMob me, LivingEntity o, int t) {
        int n = before(g, me, o, 1.55, t);
        if (n == STOOD) {
            Antics.play(me, "hand_give", 118);
            Antics.play(o, "hand_take", 118);
        }
        int c = n - STOOD;
        if (c > 14 && c < 104 && c % 4 == 0) {
            // in its palms, across, and in the other's
            Vec3 ahead = o.position().subtract(me.position()).multiply(1, 0, 1).normalize();
            double u = Mth.clamp((c - 32) / 18.0, 0, 1), v = Mth.clamp((c - 66) / 20.0, 0, 1), far = me.distanceTo(o);
            Vec3 at = me.position().add(ahead.scale(0.5 + u * (far * 0.5 - 0.5) + v * (far * 0.5 - 0.5))).add(0, 2.05, 0);
            spark(me, ModWeather.VOID_SPARK.get(), at, 1, 0.03);
        }
        if (c == 70) o.playSound(ModSounds.THE_FIRST_AMBIENT.get(), 0.5F, 1.1F);
        return n >= 0 && n < STOOD + 124;
    }

    /** One shows the other something on the ground, and that one gets down to it. */
    static boolean mark(Meet g, PathfinderMob me, LivingEntity o, int t) {
        int n = before(g, me, o, 1.5, t);
        if (n == STOOD) {
            Antics.play(me, "mark_show", 112);
            Antics.play(o, "mark_look", 118);
        }
        int c = n - STOOD;
        if (c > 22 && c < 58 && c % 6 == 0 || c > 64 && c < 92 && c % 7 == 0) {
            Vec3 at = me.position().lerp(o.position(), 0.5);
            if (!me.getBlockStateOn().isAir()) spark(me, new BlockParticleOption(ParticleTypes.BLOCK, me.getBlockStateOn()), at.add(0, 0.05, 0), 2, 0.12);
        }
        if (c == 88) me.playSound(ModSounds.THE_FIRST_ANSWER.get(), 0.4F, 0.95F);
        return n >= 0 && n < STOOD + 122;
    }

    /** One Peeled lifts an arm, and so does the other, a beat behind. */
    static boolean echo(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (!((Peeled) o).calm()) return false;
        int n = before(g, me, o, 1.6, t);
        if (n == STOOD) {
            Antics.play(me, "echo_lead", 120);
            Antics.play(o, "echo_follow", 128);
        }
        if (n == STOOD + 74) me.playSound(ModSounds.PEELED_AMBIENT.get(), 0.6F, 0.8F);
        if (n == STOOD + 84) o.playSound(ModSounds.PEELED_AMBIENT.get(), 0.6F, 0.8F);
        return n >= 0 && n < STOOD + 134;
    }

    /** Somebody small and bare before the Keeper: it opens its visor, and those inside knock. */
    static boolean crew(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (!((ThresholdKeeper) me).calm()) return false;
        int n = before(g, me, o, 0.7, t), c = n - STOOD;
        if (c == 0) Antics.play(me, "kin_visor", 132);
        if (c == 4 || c == 14 || c == 22) me.playSound(ModSounds.THRESHOLD_KEEPER_CRACK.get(), 0.3F, 0.7F);
        if (c == 31) me.playSound(ModSounds.THRESHOLD_KEEPER_EYE_OPENS.get(), 0.6F, 1);
        if (c == 60 || c == 68) me.playSound(ModSounds.THRESHOLD_KEEPER_KNOCK.get(), 0.5F, 1.25F);
        if (c == 78) Encounters.answer(o, "greet", me);
        if (c == 101) me.playSound(ModSounds.THRESHOLD_KEEPER_KNOCK.get(), 0.8F, 0.9F);
        return n >= 0 && c < 136;
    }

    /** A Hollow asks the eye that shadows it whether its hand is there: the eye comes down, and its look goes where the hand goes. */
    static boolean ask(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Hollow h = (Hollow) me;
        Onlooker eye = (Onlooker) o;
        if (!h.calm() || !eye.atLeisure()) return false;
        if (t == 0) g.at = me.position();
        Vec3 way = eye.position().subtract(g.at).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize();
        h.work(eye.getEyePosition(), g.at, true);
        int m = eye.regard(h.position().add(0, 3.1, 0), g.at.add(way.scale(3.1)).add(0, 2.1, 0), t > 220);
        if (m == 0) return true;
        int n = ++g.there;
        if (n == 10) {
            Antics.play(me, "eye_ask", 126);
            Antics.play(o, "eye_follow", 126);
            me.playSound(ModSounds.HOLLOW_AMBIENT.get(), 0.7F, 1.05F);
        }
        if (n == 106) o.playSound(ModOnlookers.AMBIENT.get(), 0.5F, 0.8F);
        return n < 140;
    }

    /** Two eyes, pupil to pupil: whatever the one does, the other does. */
    static boolean match(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Onlooker a = (Onlooker) me, b = (Onlooker) o;
        if (!a.atLeisure() || !b.atLeisure()) return false;
        if (t == 0) g.at = b.position();
        Vec3 way = a.position().subtract(g.at).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize();
        b.regard(a.getEyePosition(), g.at, true);
        if (a.regard(b.getEyePosition(), g.at.add(way.scale(2.9)), t > 200) == 0) return true;
        int n = ++g.there;
        if (n == 12) {
            Antics.play(me, "match_lead", 116);
            Antics.play(o, "match_answer", 124);
        }
        if (n == 24) me.playSound(ModOnlookers.AMBIENT.get(), 0.5F, 1.1F);
        if (n == 36) o.playSound(ModOnlookers.AMBIENT.get(), 0.5F, 1.1F);
        return n < 140;
    }

    private static void spark(PathfinderMob me, ParticleOptions what, Vec3 at, int n, double wide) {
        if (me.level() instanceof ServerLevel level) level.sendParticles(what, at.x, at.y, at.z, n, wide, wide * 0.3, wide, 0);
    }
}
