package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.alive.Encounters.Meet;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.brewer.BrewNoises;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.Ingestor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;

/** What Brewers and Ingestors do about each other ({@link Encounters}). Clips: {@code scripts/models/brew_pastimes.py}. */
final class BrewMeetings {
    private BrewMeetings() {}

    private static boolean loose(LivingEntity e) {
        return e instanceof EndBrewer b && b.state() == EndBrewer.IDLE && !b.overfull() && !b.isCalled() && b.change() == EndBrewer.STEADY && !b.isLeashed() && !b.isPassenger();
    }

    static boolean pair(PathfinderMob a, LivingEntity b) {
        return a != b && loose(a) && loose(b) && !a.isBaby() && Math.abs(a.getY() - b.getY()) < 1.2;
    }

    /** The big one has nothing to pour. */
    static boolean under(PathfinderMob a, LivingEntity b) {
        return loose(a) && b instanceof Ingestor i && i.change() == EndBrewer.STEADY && i.pourTo() == null && Math.abs(a.getY() - b.getY()) < 1.5;
    }

    /** One waddles over and tips its bowl to let the other look in; and then it wants to see what that one has. Nobody has anything. */
    static boolean bowls(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (!loose(me) || !loose(o)) return false; // somebody gave one of them something
        if (g.there == 0) {
            if (Encounters.reach(me, o, 0.35, 0.8, t)) g.there = t;
            else return t < 260;
        }
        int n = t - g.there;
        g.hold(o, 20);
        face(me, o, 10);
        if (n > 4) face((Mob) o, me, 10);
        if (n == 10) Antics.play(me, "bowl_show", 66);
        if (n == 24) Antics.play(o, "bowl_look", 64);
        if (n == 100) Antics.play(o, "bowl_show", 66);
        if (n == 114) Antics.play(me, "bowl_look", 64);
        BrewNoises.tick(me, "bowl_show", n - 10);
        BrewNoises.tick((Mob) o, "bowl_look", n - 24);
        BrewNoises.tick((Mob) o, "bowl_show", n - 100);
        BrewNoises.tick(me, "bowl_look", n - 114);
        return n < 186;
    }

    /** A small one goes up to a big one, which brings its front down over it, breathes on it and goes up again; and it makes itself as big as it can. */
    static boolean bend(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (!under(me, o)) return false;
        if (g.there == 0) {
            if (me.distanceToSqr(o) < 64) g.hold(o, 20);
            if (Encounters.reach(me, o, 0.55, 0.8, t)) g.there = t;
            else return t < 300;
        }
        int n = t - g.there;
        g.hold(o, 20);
        face(me, o, 8);
        face((Mob) o, me, 3);
        if (n == 30) Antics.play(o, "bend_over", 88);
        if (n == 114) Antics.play(me, "big_stare", 80);
        if (n == 194) Antics.play(o, "lean_look", 76);
        BrewNoises.tick((Mob) o, "bend_over", n - 30);
        BrewNoises.tick(me, "big_stare", n - 114);
        if (n >= 81 && n < 88 && me.level() instanceof ServerLevel level) { // its breath
            var way = me.getEyePosition().subtract(o.getEyePosition()).normalize();
            level.sendParticles(ParticleTypes.CLOUD, me.getX() - way.x * 0.5, me.getEyeY() + 0.3, me.getZ() - way.z * 0.5, 0, way.x * 0.12, -0.05, way.z * 0.12, 1);
        }
        return n < 272;
    }

    private static void face(Mob me, LivingEntity o, float most) {
        me.getLookControl().setLookAt(o, 30, 40);
        float yaw = (float) (net.minecraft.util.Mth.atan2(o.getZ() - me.getZ(), o.getX() - me.getX()) * net.minecraft.util.Mth.RAD_TO_DEG) - 90;
        me.setYRot(net.minecraft.util.Mth.approachDegrees(me.yBodyRot, yaw, most));
        me.yBodyRot = me.getYRot();
    }
}
