package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.alive.Encounters.Meet;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

/** What small creatures do with others of their own kind ({@link Encounters#rows}). Clips: scripts/models/small_pastimes.py. */
final class SmallMeetings {
    private SmallMeetings() {}

    /** Whether the two could be at one now. */
    static boolean pair(PathfinderMob a, LivingEntity b) {
        return a != b && !a.isBaby() && !b.isBaby() && b.getPose() != Mind.DOZING && a.onGround() && b.onGround() && Math.abs(b.getY() - a.getY()) < 0.6
                && !(a instanceof Scutter s && s.curled()) && !(b instanceof Scutter o && o.curled());
    }

    /** Two Scutters cross feelers; one goes all the way round the other with its own on that one's back; and they cross them again. */
    static boolean fence(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 10);
        if (g.there == 0 && !Encounters.reach(me, o, 0.42, 0.8, t)) return t < 300;
        int n = g.there++;
        if (n == 0) g.at = me.position().subtract(o.position()).multiply(1, 0, 1);
        me.getLookControl().setLookAt(o, 30, 40);
        if (n < 8 || n >= 68 && n < 200) me.getNavigation().stop();
        if (n < 74 || n >= 196) face(me, o);
        if (n == 8 || n == 206) {
            Antics.play(me, "feeler_fence", 60);
            Antics.play(o, "feeler_fence", 60);
        }
        if (n == 45 || n == 243) me.playSound(ModSounds.SCUTTER_STEP.get(), 0.4F, 1.5F);
        if (n == 74 || n == 134) Antics.play(me, "trail_feel", 60);
        if (n >= 74 && n < 196) { // round it, side on
            double a = Math.atan2(g.at.z, g.at.x) + (n - 74) / 120.0 * Math.PI * 2, r = Math.max(0.95, g.at.horizontalDistance());
            Vec3 way = new Vec3(o.getX() + Math.cos(a) * r - me.getX(), 0, o.getZ() + Math.sin(a) * r - me.getZ());
            Vec3 foot = way.normalize().scale(0.6).add(me.getX(), me.getY() - 0.4, me.getZ());
            var under = net.minecraft.core.BlockPos.containing(foot);
            if (!me.level().getBlockState(under).isFaceSturdy(me.level(), under, net.minecraft.core.Direction.UP)) return false; // a brink is in the way
            double go = Math.min(0.09, way.length() * 0.5);
            way = way.normalize();
            if (me.onGround()) me.setDeltaMovement(way.x * go, me.getDeltaMovement().y, way.z * go);
            float yaw = (float) ((a + Math.PI / 2 + 0.5) * Mth.RAD_TO_DEG) - 90; // along the ring, its head in
            me.setYRot(Mth.approachDegrees(me.getYRot(), yaw, 14));
            me.yBodyRot = me.getYRot();
        }
        return n < 270;
    }

    /** One walks up over another, since that is the highest thing about, and has a look round from there; the other has had enough of it. */
    static boolean clamber(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 10);
        if (g.there == 0) {
            if (!Encounters.reach(me, o, 0.3, 0.8, t)) return t < 300;
            g.at = o.position();
        }
        int n = g.there++;
        me.getLookControl().setLookAt(o, 30, 40);
        Vec3 top = new Vec3(g.at.x, o.getBoundingBox().maxY, g.at.z);
        if (n < 92) { // it stays put under the other's feet
            if (o.position().subtract(g.at).horizontalDistance() > 0.3) return false;
            o.setPos(g.at.x, o.getY(), g.at.z);
            o.setDeltaMovement(0, o.getDeltaMovement().y, 0);
        }
        if (n < 10) face(me, o);
        else if (n < 92) { // up its side, and there it sits
            double over = 1.0 / Math.max(1, 28 - n), up = 1.0 / Math.max(1, 20 - n);
            Vec3 at = new Vec3(Mth.lerp(over, me.getX(), top.x), Mth.lerp(up, me.getY(), top.y), Mth.lerp(over, me.getZ(), top.z));
            if (!me.level().noCollision(me, me.getBoundingBox().move(at.subtract(me.position())).deflate(1.0E-3))) return false;
            me.setPos(at);
            me.setDeltaMovement(Vec3.ZERO);
            me.resetFallDistance();
            if (n % 6 == 0 && n < 28) me.playSound(ModSounds.SCUTTER_STEP.get(), 0.4F, 1.4F);
            if (n == 28) Antics.play(me, "perch_sway", 60);
            if (n == 64) Antics.play(o, "look_shake", 48);
        } else if (n == 92) {
            Vec3 way = Vec3.directionFromRotation(0, me.yBodyRot); // over the far side
            if (!Encounters.ground(o, way)) way = way.reverse();
            if (!Encounters.ground(o, way)) return false;
            me.setDeltaMovement(way.x * 0.17, 0.2, way.z * 0.17);
            me.hasImpulse = true;
        } else if (g.times == 0 && n > 94 && me.onGround()) {
            g.times = n;
            me.playSound(ModSounds.SCUTTER_STEP.get(), 0.9F, 0.8F);
            crumbs(me, 7);
            Antics.play(me, "look_shake", 48);
        }
        return n < 100 || n < 160 && (g.times == 0 || n < g.times + 50);
    }

    /** Two Shardmoles have both found this place: snout to snout they push, first one and then the other, and neither has it. */
    static boolean tussle(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 10);
        if (g.there == 0 && !Encounters.reach(me, o, 0.62, 0.8, t)) return t < 300;
        me.getNavigation().stop();
        int n = g.there++;
        face(me, o);
        if (n < 12) face(o, me);
        if (n == 12) {
            Antics.play(me, "tussle_shove", 128);
            Antics.play(o, "tussle_yield", 128);
        }
        int k = n - 12;
        if (k == 16 || k == 44) (k == 16 ? me : o).playSound(ModSounds.SHARDMOLE_AMBIENT.get(), 0.5F, 0.8F);
        if (k > 14 && k < 58 && k % 9 == 0 || k > 74 && k < 92 && k % 5 == 0) {
            me.playSound(ModSounds.SHARDMOLE_STEP.get(), 0.5F, 1.1F);
            crumbs(k % 2 == 0 ? me : o, 4);
        }
        if (k == 97) { // both sit down
            crumbs(me, 6);
            crumbs(o, 6);
            o.playSound(ModSounds.SHARDMOLE_STEP.get(), 0.9F, 0.8F);
        }
        return k < 134;
    }

    /** Two moths go up round each other, closer and quicker, till there is no room between them, and fall apart. */
    static boolean spiral(Meet g, PathfinderMob me, LivingEntity o, int t) {
        ChorusMoth one = (ChorusMoth) me, two = (ChorusMoth) o;
        if (one.resting() || two.resting()) return false;
        g.hold(o, 20);
        if (g.there == 0) { // to one place first
            if (t == 0) g.at = me.position().add(o.position()).scale(0.5);
            Vec3 off = me.position().subtract(o.position()).multiply(1, 0, 1);
            off = off.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : off.normalize();
            boolean a = one.hangAt(g.at.add(off), 1.4, g.at), b = two.hangAt(g.at.subtract(off), 1.4, g.at);
            if (!a || !b) return t < 160;
            g.there = 1;
            g.times = (int) (Math.atan2(off.z, off.x) * 1000);
        }
        int n = g.there++;
        if (n == 2 || n == 86) {
            Antics.play(me, "air_spiral", 84);
            Antics.play(o, "air_spiral", 84);
        }
        if (n < 150) {
            double u = n / 150.0, a = g.times / 1000.0 + 0.085 * n + 0.00035 * n * n, r = 1.0 - 0.5 * u, y = g.at.y + 2.6 * u;
            round(one, new Vec3(g.at.x + Math.cos(a) * r, y + 0.12, g.at.z + Math.sin(a) * r), a);
            round(two, new Vec3(g.at.x - Math.cos(a) * r, y - 0.12, g.at.z - Math.sin(a) * r), a + Math.PI);
            return true;
        }
        Vec3 off = me.position().subtract(o.position()).multiply(1, 0, 1).normalize();
        if (n == 150) {
            Antics.play(me, "air_plunge", 68);
            Antics.play(o, "air_stagger", 40);
        }
        // one lets itself fall, the other is blown off to its side
        one.getMoveControl().setWantedPosition(me.getX(), me.getY(), me.getZ(), 0);
        if (n > 168 && n < 186) one.setDeltaMovement(0, me.getY() > g.at.y ? -0.16 : 0, 0);
        else one.setDeltaMovement(one.getDeltaMovement().scale(0.8));
        two.getMoveControl().setWantedPosition(o.getX() - off.x, g.at.y + 1.8, o.getZ() - off.z, 1);
        return n < 214;
    }

    /** A moth on a ring: drawn to its place on it, its nose along it. */
    private static void round(ChorusMoth m, Vec3 at, double a) {
        Vec3 v = at.subtract(m.position()).scale(0.4);
        m.getMoveControl().setWantedPosition(m.getX(), m.getY(), m.getZ(), 0);
        m.setDeltaMovement(v.length() > 0.35 ? v.normalize().scale(0.35) : v);
        m.setYRot(Mth.approachDegrees(m.getYRot(), (float) ((a + Math.PI / 2) * Mth.RAD_TO_DEG) - 90, 25));
        m.yBodyRot = m.yHeadRot = m.getYRot();
    }

    private static void face(LivingEntity me, LivingEntity to) {
        float yaw = (float) (Mth.atan2(to.getZ() - me.getZ(), to.getX() - me.getX()) * Mth.RAD_TO_DEG) - 90;
        me.setYRot(Mth.approachDegrees(me.getYRot(), yaw, 10));
        me.yBodyRot = me.getYRot();
    }

    private static void crumbs(LivingEntity e, int n) {
        if (e.level() instanceof ServerLevel l) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, e.getBlockStateOn()), e.getX(), e.getY() + 0.1, e.getZ(), n, 0.25, 0.04, 0.25, 0.05);
    }
}
