package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.alive.Encounters.Meet;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import io.github.rowena151.endoverhaul.waterkin.WaterKin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.phys.Vec3;

/** The games two of a kind have by the tears, in the water and in the sky. The table is {@link Encounters#rows}. */
final class WaterMeetings {
    private WaterMeetings() {}

    // ---------------------------------------------------------------- two Tear Frogs

    static boolean bothSit(PathfinderMob a, LivingEntity b) {
        return a != b && sits(a) && sits(b) && !Encounters.taken(b, a) && !Encounters.taken(a, a);
    }

    private static boolean sits(LivingEntity e) {
        return e instanceof TearFrog f && !f.isBaby() && !f.isInWater() && !f.inTears() && f.onGround() && (f.getPose() == Pose.STANDING || f.getPose() == Pose.CROAKING);
    }

    private static void still(TearFrog f) {
        f.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        f.getBrain().setMemory(MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS, 60);
        if (f.getPose() == Pose.CROAKING) f.setPose(Pose.STANDING);
    }

    private static void turn(Mob m, float yaw, float most) {
        m.setYRot(Mth.approachDegrees(m.getYRot(), yaw, most));
        m.yBodyRot = m.getYRot();
    }

    private static float yaw(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
    }

    /** Up on their hind legs, chest to chest: they heave at each other, twice to nothing, and at the third one of them goes over on its back. */
    static boolean wrestle(Meet g, PathfinderMob me, LivingEntity o, int t) {
        TearFrog a = (TearFrog) me, b = (TearFrog) o;
        g.hold(o, 20);
        still(a);
        still(b);
        if (g.there == 0 && !comes(a, o.position().add(me.position().subtract(o.position()).multiply(1, 0, 1).normalize().scale(CHEST)), t)) return t < 240;
        int n = g.there++;
        Vec3 way = o.position().subtract(me.position()).multiply(1, 0, 1).normalize();
        turn(a, yaw(way), 14);
        turn(b, yaw(way.scale(-1)), 14);
        if (n == 14) {
            Antics.play(me, "wrestle_shove", 88);
            Antics.play(o, "wrestle_flop", 98);
        }
        int c = n - 14;
        if (c == 6) me.playSound(ModSounds.TEAR_FROG_AMBIENT.get(), 0.7F, 1.3F);
        if (c == 14 || c == 30 || c == 49) me.playSound(ModSounds.TEAR_FROG_STEP.get(), 0.8F, 0.8F);
        if (c == 38) o.playSound(ModSounds.TEAR_FROG_AMBIENT.get(), 0.7F, 1.1F);
        // what is shoved gives ground, where there is some
        if ((c == 13 || c == 29) && Encounters.ground(o, way)) o.setDeltaMovement(way.scale(0.06));
        if (c == 49 && Encounters.ground(o, way)) o.setDeltaMovement(way.scale(0.14));
        if (c == 57) o.playSound(ModSounds.TEAR_CUBE_SQUISH.get(), 0.6F, 1.2F);
        if (c == 84) me.playSound(ModSounds.TEAR_FROG_AMBIENT.get(), 1.0F, 0.9F);
        return c < 104;
    }

    /** How far apart two frogs stand who have hold of each other, middle to middle. */
    private static final double CHEST = 0.74;

    /** It walks to {@code to}, the last block of it in a straight line; true once it is there. */
    private static boolean comes(TearFrog me, Vec3 to, int t) {
        Vec3 way = to.subtract(me.position());
        double far = way.horizontalDistance();
        if (far < 0.1) {
            me.getNavigation().stop();
            return true;
        }
        if (far > 1.6) {
            if (t % 10 == 0) me.getNavigation().moveTo(to.x, to.y, to.z, 1.6);
            if (far > 3 || !me.getNavigation().isDone()) return false; // a path ends a block short
        } else me.getNavigation().stop();
        turn(me, yaw(way), 20);
        if (me.onGround()) me.setDeltaMovement(way.x / far * Math.min(0.08, far * 0.5), me.getDeltaMovement().y, way.z / far * Math.min(0.08, far * 0.5));
        return false;
    }

    /** One comes and sits down beside another, looking where it looks; they lean together and nod off by turns. */
    static boolean bench(Meet g, PathfinderMob me, LivingEntity o, int t) {
        TearFrog a = (TearFrog) me, b = (TearFrog) o;
        g.hold(o, 20);
        still(a);
        still(b);
        if (t == 0) g.at = Vec3.directionFromRotation(0, o.yBodyRot); // it stays as it sits, or they would go round each other
        Vec3 fore = g.at, right = new Vec3(-fore.z, 0, fore.x);
        if (g.there == 0) {
            if (g.times == 0) {
                g.times = me.position().subtract(o.position()).dot(right) > 0 ? 1 : -1; // the side it is on
                if (!Encounters.floor(o, o.position().add(right.scale(g.times * SEAT)))) g.times = -g.times;
                if (!Encounters.floor(o, o.position().add(right.scale(g.times * SEAT)))) return false; // a brink on both
            }
            if (!comes(a, o.position().add(right.scale(g.times * SEAT)), t)) return t < 260;
        }
        int n = g.there++;
        me.getNavigation().stop();
        a.sitFacing(yaw(fore), 3);
        b.sitFacing(yaw(fore), 3);
        if (n == 16) {
            Antics.play(me, g.times > 0 ? "row_left" : "row_right", 120); // on its right the other is on this one's left
            Antics.play(o, g.times > 0 ? "row_right" : "row_left", 120);
        }
        if (n == 40 || n == 88) me.playSound(ModSounds.TEAR_FROG_AMBIENT.get(), 0.35F, 0.7F);
        if (n == 46 || n == 94) o.playSound(ModSounds.TEAR_FROG_AMBIENT.get(), 0.35F, 0.8F);
        return n < 140;
    }

    private static final double SEAT = 0.78;

    // ---------------------------------------------------------------- two Puffwisps

    static boolean bothSmall(PathfinderMob a, LivingEntity b) {
        return a != b && !((Puffwisp) a).giant() && b instanceof Puffwisp p && !p.giant() && !p.isBaby() && !a.isBaby() && !p.isLeashed() && !Encounters.taken(b, a);
    }

    /** Round one another, laid over into the ring, faster; and thrown out of it. */
    static boolean round(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 20);
        if (g.there == 0) {
            if (me.distanceToSqr(o) > 2.4 * 2.4) {
                if (t % 5 == 0) me.getMoveControl().setWantedPosition(o.getX(), o.getY(), o.getZ(), 1.2);
                return t < 240;
            }
            g.at = me.position().add(o.position()).scale(0.5);
            Vec3 d = me.position().subtract(g.at);
            g.times = (int) (Mth.atan2(d.z, d.x) * 1000);
        }
        int n = g.there++;
        if (n == 0) {
            Antics.play(me, "round_play", 78);
            Antics.play(o, "round_after", 78);
        }
        if (n % 14 == 6 && n < 60) (n % 28 == 6 ? me : o).playSound(ModSounds.PUFFWISP_PULSE.get(), 0.5F, 1.2F + n * 0.006F);
        if (n < 60) {
            double a = g.times / 1000.0 + 0.11 * n + 0.0012 * n * n, r = 1.05;
            circle(me, g.at, a, r);
            circle(o, g.at, a + Math.PI, r);
        } else if (n == 60) {
            for (LivingEntity e : new LivingEntity[] {me, o}) e.setDeltaMovement(e.position().subtract(g.at).multiply(1, 0, 1).normalize().scale(0.16).add(0, 0.03, 0));
        }
        return n < 82;
    }

    private static void circle(LivingEntity e, Vec3 mid, double a, double r) {
        Vec3 to = mid.add(Math.cos(a) * r, 0, Math.sin(a) * r).subtract(e.position()).scale(0.4);
        e.setDeltaMovement(to.length() > 0.24 ? to.normalize().scale(0.24) : to);
        float yaw = yaw(new Vec3(-Math.sin(a), 0, Math.cos(a)));
        e.setYRot(Mth.approachDegrees(e.getYRot(), yaw, 20));
        e.yBodyRot = e.yHeadRot = e.getYRot();
    }

    // ---------------------------------------------------------------- two fish

    static boolean bothLoose(PathfinderMob a, LivingEntity b) {
        if (a instanceof Skyfish f && b instanceof Skyfish o && (f.schoolSize() > FEW || o.schoolSize() > FEW)
                && (!f.schoolsWith(o, FEW) || f.schoolPlays() || f.slot().distanceTo(o.slot()) > BY)) return false; // the school would fall apart
        return a != b && loose(a) && loose(b) && !a.isBaby() && !b.isBaby();
    }

    private static boolean loose(LivingEntity e) {
        return e instanceof FishCompany.Shoaler s && s.calm() && !s.company().along();
    }

    private static void go(LivingEntity e, Vec3 at, Vec3 look, double fast) {
        if (e instanceof WaterKin w) w.call(at, look, 6, fast);
        else if (e instanceof Skyfish f) f.call(at, look, 6, fast);
    }

    private static final int TURN = 105;
    /** So many stop for a game in one spot; those of a bigger school have it on the way, or the school would be gone from them. */
    private static final int FEW = 3;
    /** In a bigger school only those whose places are this near each other play. */
    private static final double BY = 5;

    /** Nose to tail: one goes round after the other and snaps at its tail; the one in front turns on itself, and now it is the other that is chased. */
    static boolean trail(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (!((FishCompany.Shoaler) me).calm() || !((FishCompany.Shoaler) o).calm()) return false;
        ((FishCompany.Shoaler) me).company().goAlong(10);
        ((FishCompany.Shoaler) o).company().goAlong(10);
        double length = o.getBbWidth() * 1.5, gap = length + 0.55, r = 1.5 + length * 0.6;
        if (me instanceof Skyfish a && o instanceof Skyfish b && a.schoolsWith(b, FEW)) return weave(g, a, b, t, gap);
        if (g.there == 0) {
            if (me.distanceToSqr(o) > Mth.square(gap + 1.2)) { // it catches up with it
                go(me, o.position(), o.position(), 0.16);
                if (t % 5 == 0) go(o, o.position(), o.position().add(Vec3.directionFromRotation(0, o.getYRot()).scale(3)), 0.04);
                return t < 200;
            }
            Vec3 fore = Vec3.directionFromRotation(0, o.getYRot());
            g.at = o.position().add(new Vec3(-fore.z, 0, fore.x).scale(r));
        }
        int n = g.there++;
        // g.at is the middle of their ring; where the one in front began, seen from there, is kept in times
        if (n == 0) g.times = (int) (Mth.atan2(o.getZ() - g.at.z, o.getX() - g.at.x) * 1000);
        double fast = 0.095, w = fast / r, back = gap / r;
        double way = n < TURN ? n : 2 * TURN - n, a = g.times / 1000.0 + w * way;
        boolean turned = n >= TURN;
        ring(o, g.at, a, r, n, turned, fast);
        ring(me, g.at, a - back, r, n + 9, turned, fast);
        games(n, me, o);
        return n < 2 * TURN;
    }

    /** The same within a school that swims on: one dodges from side to side with the other at its tail; it drops back over that one, and is behind. */
    private static boolean weave(Meet g, Skyfish me, Skyfish o, int t, double gap) {
        Vec3 slot = o.slot();
        if (g.there == 0) {
            me.swimAt(slot.add(gap, 0, 0));
            if (me.position().distanceTo(o.position()) > gap + 1.2) return t < 200;
        }
        int n = g.there++;
        double over = Mth.clamp((n - TURN) / 36.0, 0, 1);
        over = over * over * (3 - 2 * over);
        double up = Math.sin(over * Math.PI) * 0.9;
        o.swimAt(slot.add(gap * over, up + dodgeUp(n - 6 * over), dodge(n - 6 * over)));
        me.swimAt(slot.add(gap * (1 - over), -up * 0.5 + dodgeUp(n - 6 * (1 - over)), dodge(n - 6 * (1 - over))));
        games(n, me, o);
        return n < 2 * TURN;
    }

    private static double dodge(double n) {
        return 0.9 * Mth.clamp(n / 20, 0, 1) * Math.sin(n * 0.12);
    }

    private static double dodgeUp(double n) {
        return 0.35 * Mth.clamp(n / 20, 0, 1) * Math.sin(n * 0.085);
    }

    /** The clips of a chase: {@code me} is behind until it turns. */
    private static void games(int n, LivingEntity me, LivingEntity o) {
        boolean turned = n >= TURN;
        boolean lance = me instanceof Skyfish f && f.species() == Skyfish.Species.SKYLANCE, gloam = me instanceof Skyfish q && q.species() == Skyfish.Species.GLOAMFISH;
        String lead = gloam ? "lead_lamp" : "lead_flick", nip = lance ? "cross_play" : "nip_play";
        LivingEntity first = turned ? me : o, second = turned ? o : me;
        if (n == 16 || n == TURN + 18) Antics.play(first, lead, 62);
        if (n == 30 || n == TURN + 32) Antics.play(second, nip, 60);
    }

    private static void ring(LivingEntity e, Vec3 mid, double a, double r, int n, boolean turned, double fast) {
        double s = turned ? -1 : 1, on = a + s * 0.25, bob = 0.25 * Mth.sin(n * 0.06F);
        Vec3 at = mid.add(Math.cos(on) * r, bob, Math.sin(on) * r), fore = new Vec3(-Math.sin(on) * s, 0, Math.cos(on) * s);
        go(e, at, e.position().add(fore.scale(4)), fast * 1.5);
    }

    /** Two Deepwisps side by side: one beats, and waits; the other lights and beats after it; their threads go over to each other. */
    static boolean beats(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (!((FishCompany.Shoaler) me).calm() || !((FishCompany.Shoaler) o).calm()) return false;
        ((FishCompany.Shoaler) me).company().goAlong(10);
        ((FishCompany.Shoaler) o).company().goAlong(10);
        if (g.there == 0) {
            if (t == 0) {
                g.at = o.position();
                g.times = (int) o.getYRot();
            }
            Vec3 fore = Vec3.directionFromRotation(0, g.times), right = new Vec3(-fore.z, 0, fore.x);
            Vec3 seat = g.at.add(right.scale(BESIDE));
            go(o, g.at, g.at.add(fore.scale(3)), 0.05);
            go(me, seat, seat.add(fore.scale(3)), 0.1);
            if (me.distanceToSqr(seat) > 0.1 || Math.abs(Mth.wrapDegrees(me.getYRot() - o.getYRot())) > 25) return t < 300;
        }
        int n = g.there++;
        Vec3 fore = Vec3.directionFromRotation(0, g.times), right = new Vec3(-fore.z, 0, fore.x), seat = g.at.add(right.scale(BESIDE));
        go(o, g.at, g.at.add(fore.scale(3)), 0.05);
        go(me, seat, seat.add(fore.scale(3)), 0.05);
        // the first one's threads go to its right, where the other is
        if (n % 84 == 0) {
            Antics.play(o, "beat_first", 70);
            Antics.play(me, "beat_after", 78);
        }
        if (n % 84 == 5) o.playSound(ModSounds.DEEPWISP_CLENCH.get(), 0.3F, 0.7F);
        if (n % 84 == 21) me.playSound(ModSounds.DEEPWISP_CLENCH.get(), 0.3F, 0.85F);
        return n < 168;
    }

    private static final double BESIDE = 1.35;
}
