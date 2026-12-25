package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.alive.Encounters.Meet;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

/** What two Vaulters, and two Breath Grazers, do together: rows of {@link Encounters}; the clips are in scripts/models/mount_pastimes.py. Void Drifters: {@link Pod}. */
final class MountMeetings {
    private MountMeetings() {}

    static boolean match(PathfinderMob a, LivingEntity b) {
        return a != b && a.isBaby() == b.isBaby() && free(b) && a.onGround() && b.onGround() && Math.abs(b.getY() - a.getY()) < 0.6;
    }

    static boolean lesson(PathfinderMob a, LivingEntity b) {
        return a != b && !a.isBaby() && b.isBaby() && free(b) && a.onGround() && b.onGround() && Math.abs(b.getY() - a.getY()) < 1.2;
    }

    static boolean brows(PathfinderMob a, LivingEntity b) {
        return a != b && !a.isBaby() && !b.isBaby() && free(b) && calm((BreathGrazer) a) && calm((BreathGrazer) b) && Math.abs(b.getY() - a.getY()) < 3;
    }

    private static boolean calm(BreathGrazer g) {
        return g.motion() == BreathGrazer.MOTION_NONE && !g.isFeeding();
    }

    private static boolean free(LivingEntity b) {
        return b.getPose() != Mind.DOZING && !b.isVehicle() && !b.isPassenger() && b.hurtTime == 0 && !(b instanceof PathfinderMob m && (m.isLeashed() || m.getTarget() != null))
                && !(b instanceof net.minecraft.world.entity.TamableAnimal t && t.isOrderedToSit()) && !(Minds.of(b) instanceof Mind m && !m.free());
    }

    private static float toward(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
    }

    private static void face(LivingEntity me, float yaw, float by) {
        me.setYRot(Mth.approachDegrees(me.getYRot(), yaw, by));
        me.yBodyRot = me.yHeadRot = me.getYRot();
    }

    private static boolean ground(LivingEntity me, Vec3 at) {
        BlockPos p = BlockPos.containing(at.x, at.y - 0.1, at.z);
        return me.level().getBlockState(p).isFaceSturdy(me.level(), p, Direction.UP) && me.level().noBlockCollision(me, me.getBoundingBox().move(at.subtract(me.position())).move(0, 0.05, 0));
    }

    private static void step(LivingEntity me, Vec3 way, double by) {
        if (Math.abs(by) < 0.004 || !me.onGround() || !ground(me, me.position().add(way.scale(by * 4)))) return;
        me.setDeltaMovement(way.x * by, me.getDeltaMovement().y, way.z * by);
    }

    private static void dust(LivingEntity me, int n) {
        if (me.level() instanceof ServerLevel sl && !me.getBlockStateOn().isAir())
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, me.getBlockStateOn()), me.getX(), me.getY() + 0.1, me.getZ(), n, me.getBbWidth() * 0.45, 0.05, me.getBbWidth() * 0.45, 0.08);
    }

    /** From middle to middle, grown: lying nose to nose, and breast to breast. */
    private static final double APART = 4.7, CLOSE = 3.25;
    /** Ticks into the clips: they come together, and one gives. */
    private static final int CLINCH = 22, GIVE = 78;

    /** Two Vaulters rear up against each other and push, till one has to give. */
    static boolean wrestle(Meet g, PathfinderMob me, LivingEntity o, int t) {
        double k = me.isBaby() ? 0.5 : 1;
        g.hold(o, 5);
        if (g.there == 0 && !Encounters.reach(me, o, APART * k - me.getBbWidth(), 0.8, t)) return t < 300;
        me.getNavigation().stop();
        Vec3 way = o.position().subtract(me.position()).multiply(1, 0, 1);
        double d = way.length();
        way = way.normalize();
        int n = ++g.there;
        if (d > 7 * k || Math.abs(o.getY() - me.getY()) > 0.8) return false;
        face(me, toward(way), 9);
        face(o, toward(way.scale(-1)), 9);
        int c = n - 24; // they have turned to each other
        if (c == 0) {
            Antics.play(me, "wrestle_play", 118);
            Antics.play(o, "wrestled_play", 118);
        }
        double want = k * (c < 8 ? APART : c < CLINCH ? Mth.lerp((c - 8) / (double) (CLINCH - 8), APART, CLOSE) : c < GIVE ? CLOSE : Mth.lerp(Math.min(1, (c - GIVE) / 18.0), CLOSE, APART));
        double off = Mth.clamp((d - want) * 0.4, -0.12, 0.12);
        step(me, way, off * (c < GIVE ? 1 : 0.5));
        step(o, way, -off * (c < GIVE ? 1 : 1.5)); // the one that gives goes back
        if (c == CLINCH || c == GIVE + 2) {
            dust(me, 10);
            dust(o, c == CLINCH ? 10 : 22);
            o.playSound(ModSounds.VAULTER_LAND.get(), 0.6F, me.isBaby() ? 1.5F : 1.0F);
        }
        if (c > CLINCH && c < GIVE && c % 13 == 0) {
            dust(c % 2 == 0 ? me : o, 5);
            me.playSound(ModSounds.VAULTER_STEP.get(), 0.4F, 1.1F);
        }
        return c < 120;
    }

    /** A grown Vaulter shows a calf how it is done: up into the hoop, and off the ground. The calf tries it. */
    static boolean hoops(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 5);
        if (g.there == 0 && !Encounters.reach(me, o, 1.5, 0.8, t)) return t < 300;
        me.getNavigation().stop();
        int n = ++g.there;
        Vec3 way = o.position().subtract(me.position()).multiply(1, 0, 1).normalize();
        // side on: so it can be seen
        face(me, toward(way) + 70, 8);
        face(o, toward(way.scale(-1)) + (n > 84 ? 50 : 0), 7);
        if (n == 18) Antics.play(me, "arch_glad", 58);
        int c = n - 18;
        if (c >= 1 && c <= 11) ((Vaulter) me).showNubs(1 + c * 6 / 11);
        if (c >= 16 && c <= 23) ((Vaulter) me).showNubs(c - 16);
        if (c == 12 || c == 24) {
            dust(me, 8);
            me.playSound(ModSounds.VAULTER_LAND.get(), 0.4F, 1.2F);
        }
        c = n - 92;
        if (c == 0) Antics.play(o, "hoop_play", 116);
        if (c == 38) { // on its side
            dust(o, 6);
            o.playSound(ModSounds.VAULTER_LAND.get(), 0.3F, 1.7F);
        }
        if (c > 58 && c < 74) ((Vaulter) o).showNubs((c - 58) / 2);
        if (c == 74 && o.onGround()) {
            o.setDeltaMovement(0, 0.2, 0);
            o.hasImpulse = true;
            o.playSound(ModSounds.VAULTER_LEAP.get(), 0.4F, 1.7F);
        }
        if (c == 82) dust(o, 6);
        if (c == 92) Antics.play(me, "proud_shake", 50);
        return c < 144;
    }

    private static final double RING = 1.75, BROW = 2.95;
    private static final int ROUND = 110;

    /** Two Breath Grazers go once round each other, and lay their brows together. */
    static boolean brows(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 5);
        if (g.there == 0) {
            Vec3 to = o.position().subtract(me.position());
            if (to.horizontalDistance() > 3.6 || Math.abs(to.y) > 0.6) {
                me.getNavigation().stop();
                ((BreathGrazer) me).glide(o.position().subtract(to.multiply(1, 0, 1).normalize().scale(3)), 0.14);
                return t < 300;
            }
            g.at = me.position().add(o.position()).scale(0.5);
            for (int i = 0; i < 8; i++) if (!me.level().noBlockCollision(me, me.getBoundingBox().move(g.at.add(2 * Math.cos(i * Math.PI / 4), 0, 2 * Math.sin(i * Math.PI / 4)).subtract(me.position())))) return false;
        }
        me.getNavigation().stop();
        int n = ++g.there;
        BreathGrazer a = (BreathGrazer) me, b = (BreathGrazer) o;
        Vec3 off = a.position().subtract(b.position()).multiply(1, 0, 1).scale(0.5);
        if (off.length() > 4 || off.lengthSqr() < 0.01) return false;
        if (n < ROUND) {
            double go = Math.min(1, n / 20.0) * Math.min(1, (ROUND - n) / 20.0);
            float at = toward(off) + (float) (4.4 * go);
            double r = Mth.lerp(0.08, off.length(), RING);
            for (BreathGrazer m : new BreathGrazer[] {a, b}) {
                Vec3 to = g.at.add(Vec3.directionFromRotation(0, m == a ? at : at + 180).scale(r));
                m.fly(steady(to.subtract(m.position()), 0.16));
                face(m, (m == a ? at : at + 180) + (n < ROUND - 24 ? 90 : 180), 8);
            }
            return true;
        }
        int c = n - ROUND;
        Vec3 way = off.normalize();
        if (c == 6) {
            Antics.play(a, "brow_rub", 124);
            Antics.play(b, "brow_rub", 124);
        }
        double r = c < 118 ? Mth.lerp(0.2, off.length(), BROW / 2) : off.length() + 0.02;
        a.fly(steady(g.at.add(way.scale(r)).subtract(a.position()), 0.1));
        b.fly(steady(g.at.subtract(way.scale(r)).subtract(b.position()), 0.1));
        face(a, toward(way.scale(-1)), 8);
        face(b, toward(way), 8);
        if (c == 20) a.playSound(ModSounds.BREATH_GRAZER_CALL.get(), 0.35F, 0.8F);
        if (c == 80) b.breathe(10); // they breathe out together
        if (c == 84) a.breathe(10);
        return c < 132;
    }

    private static Vec3 steady(Vec3 way, double most) {
        double d = way.length();
        return d > most ? way.scale(most / d) : way;
    }
}
