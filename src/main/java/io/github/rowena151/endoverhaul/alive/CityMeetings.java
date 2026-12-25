package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.alive.Encounters.Meet;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import io.github.rowena151.endoverhaul.entity.Shellward;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import java.util.function.Supplier;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

/** What those of the cities do with each other ({@link Encounters#rows}). Clips: scripts/models/city_pastimes.py. */
final class CityMeetings {
    private CityMeetings() {}

    /** On the same floor, both with their feet on it. */
    static boolean level(PathfinderMob a, LivingEntity b) {
        return a != b && a.onGround() && b.onGround() && Math.abs(b.getY() - a.getY()) < 0.6;
    }

    /** Both free, and neither with anything to do. */
    static boolean free(PathfinderMob a, LivingEntity b) {
        return level(a, b) && idle(a) && idle(b);
    }

    private static boolean idle(LivingEntity e) {
        return e instanceof FolkCompany.Folk f && f.isUnbound() && f.calm() && f.waiting() == null;
    }

    static boolean inspects(PathfinderMob a, LivingEntity b) {
        return level(a, b) && ((Custodian) a).calm() && !((Custodian) a).onRound() && !((Stilled) b).isFree() && ((Stilled) b).calm();
    }

    /** One Shellless gets in under another: that is nearly a lid. */
    static boolean under(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 10);
        if (g.there == 0 && !Encounters.reach(me, o, 0.12, 0.7, t)) return t < 300;
        me.getNavigation().stop();
        int n = g.there++;
        me.getLookControl().setLookAt(o, 30, 40);
        face(me, o);
        if (n < 12) face(o, me);
        if (n == 12) {
            Antics.play(me, "burrow_under", 104);
            Antics.play(o, "hoisted", 104);
        }
        int k = n - 12;
        if (k == 6 || k == 12 || k == 22 || k == 28) say(me, ModSounds.SHELLLESS_SHULKER_STEP, 0.6F, 1.1F);
        if (k == 32) say(o, ModSounds.SHELLLESS_SHULKER_AMBIENT, 0.6F, 1.35F);
        if (k == 65) {
            say(o, ModSounds.SHELLLESS_SHULKER_SPLAT, 0.6F, 1.05F);
            bits(o, 6);
        }
        if (k == 74) say(me, ModSounds.SHELLLESS_SHULKER_AMBIENT, 0.4F, 0.8F);
        return k < 108;
    }

    /** A Shellless knocks at a Shellward: somebody is in, and that is that. A shut one stays where it sits. */
    static boolean lodger(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Shellward box = (Shellward) o;
        if (box.isAwake()) g.hold(o, 10); // a shut one would turn round on its seat
        if (g.there == 0 && !Encounters.reach(me, o, 0.2, 0.7, t)) return t < 300;
        me.getNavigation().stop();
        int n = g.there++;
        me.getLookControl().setLookAt(o, 10, 40);
        if (n < 60) face(me, o);
        if (n == 8) {
            if (!box.isAwake()) Antics.play(o, "dormant_lodger", 96);
            Antics.play(me, "knock", 60);
        }
        if (n == 18 || n == 24 || n == 29) say(o, ModSounds.SHELLWARD_HURT_SHUT, 0.3F, 1.4F);
        if (n == 34 && box.isAwake()) Antics.play(o, "lid_snap", 70);
        int out = 61;
        if (n == out - 1) say(o, ModSounds.SHELLWARD_OPEN, 0.6F, 1);
        if (n == out + 3 || n == out + 10 && box.isAwake()) say(o, ModSounds.SHELLWARD_CLOSE, 0.7F, 1.05F);
        if (n == out) {
            Antics.play(me, "shooed", 62);
            say(me, ModSounds.SHELLLESS_SHULKER_WINDUP, 0.6F, 1.4F);
        }
        if (n == out + 2) {
            Vec3 off = me.position().subtract(o.position()).multiply(1, 0, 1).normalize();
            if (Encounters.ground(me, off)) me.setDeltaMovement(off.x * 0.32, me.getDeltaMovement().y, off.z * 0.32);
        }
        if (n == out + 9) {
            say(me, ModSounds.SHELLLESS_SHULKER_SPLAT, 0.5F, 1.1F);
            bits(me, 5);
        }
        return n < out + 64;
    }

    /** A free Wick has to see what a free Yoked carries; and the great brow comes round and sets it aside. */
    static boolean porter(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 10);
        Vec3 ahead = Vec3.directionFromRotation(0, o.yBodyRot), left = new Vec3(ahead.z, 0, -ahead.x);
        Vec3 by = o.position().add(left.scale(o.getBbWidth() / 2 + 0.55)).add(ahead.scale(0.7)), way = by.subtract(me.position()).multiply(1, 0, 1);
        if (g.there == 0 && !Encounters.floor(o, by)) return false;
        if (g.there == 0 && way.lengthSqr() > 0.12) {
            me.getLookControl().setLookAt(o, 30, 40);
            if (way.lengthSqr() < 2) me.getMoveControl().setWantedPosition(by.x, by.y, by.z, 0.7);
            else if (t % 10 == 0) me.getNavigation().moveTo(by.x, by.y, by.z, 0.8);
            return t < 300;
        }
        me.getNavigation().stop();
        int n = g.there++;
        turn(me, me.position().subtract(left)); // to the basket, square to its side
        if (n == 12) {
            Antics.play(me, "free_peer_in", 94);
            Antics.play(o, "free_nudge", 90);
        }
        int k = n - 12;
        if (k == 14) say(me, ModSounds.WICK_FREE, 0.5F, 1.1F);
        if (k == 47) say(me, ModSounds.WICK_COWER, 0.5F, 1.3F);
        if (k == 58) say(o, ModSounds.YOKED_FREE, 0.7F, 0.9F);
        return k < 96;
    }

    /** Two free Stilled: what one hand does, the other's does too. */
    static boolean palms(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 20);
        if (g.there == 0 && !Encounters.reach(me, o, 0.95, 0.7, t)) return t < 300;
        me.getNavigation().stop();
        int n = g.there++;
        me.getLookControl().setLookAt(o, 30, 40);
        face(me, o);
        if (n < 16) face(o, me);
        if (n == 12) Antics.play(me, "free_palms", 112);
        if (n == 20) Antics.play(o, "free_palms", 112);
        if (n == 60) say(o, ModSounds.STILLED_FREE, 0.5F, 1);
        if (n == 98) say(me, ModSounds.STILLED_FREE, 0.6F, 0.85F);
        return n < 134;
    }

    /** The Custodian stops before one in irons, sets what it carries straight on its back, and goes on. */
    static boolean inspect(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 20);
        if (g.there == 0 && !Encounters.reach(me, o, 0.75, 0.7, t)) return t < 400;
        me.getNavigation().stop();
        int n = g.there++;
        me.getLookControl().setLookAt(o, 30, 40);
        face(me, o);
        if (n < 14) face(o, me);
        if (n == 12) {
            Antics.play(me, "inspect", 130);
            Antics.play(o, "inspected", 130);
        }
        int k = n - 12;
        if (k == 5 || k == 17 || k == 24 || k == 31 || k == 73) say(me, ModSounds.CUSTODIAN_CRACK, 0.35F, 0.95F);
        if (k == 46 || k == 61) say(o, ModSounds.STILLED_CHAIN, 0.7F, 0.9F);
        if (k == 104) {
            say(me, ModSounds.CUSTODIAN_STEP, 1, 0.7F);
            bits(me, 6);
        }
        return k < 132;
    }

    private static void say(LivingEntity e, Supplier<SoundEvent> what, float volume, float pitch) {
        e.playSound(what.get(), volume, pitch * (0.96F + e.getRandom().nextFloat() * 0.08F));
    }

    private static void face(LivingEntity me, LivingEntity to) {
        turn(me, to.position());
    }

    private static void turn(LivingEntity me, Vec3 to) {
        float yaw = (float) (Mth.atan2(to.z - me.getZ(), to.x - me.getX()) * Mth.RAD_TO_DEG) - 90;
        me.setYRot(Mth.approachDegrees(me.getYRot(), yaw, 10));
        me.yBodyRot = me.getYRot();
    }

    private static void bits(LivingEntity e, int n) {
        if (e.level() instanceof ServerLevel l && !e.getBlockStateOn().isAir()) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, e.getBlockStateOn()), e.getX(), e.getY() + 0.1, e.getZ(), n, 0.25, 0.04, 0.25, 0.05);
    }
}
