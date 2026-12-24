package io.github.rowena151.endoverhaul.elder;

import io.github.rowena151.endoverhaul.mixin.ArrowGroundAccessor;
import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.Effort;
import io.github.rowena151.endoverhaul.combat.FightBack;
import io.github.rowena151.endoverhaul.config.FightBackConfig;
import io.github.rowena151.endoverhaul.entity.GrazerPack;
import io.github.rowena151.endoverhaul.fray.Strays;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a wild Elder Wyrm does about somebody who struck it (2026-12-23): too old to bite and in no hurry, it comes over, hangs
 * before them, draws one long breath with its whole throat, and blows them away from it. Once; then it goes its way. Out of
 * its breath's line (it stops turning before it blows), or behind something solid, nothing happens to you. Server only.
 */
final class ElderRebuke {
    /** Ticks into its `rebuke` clip at which the breath comes, those it lasts, and those after it that it takes to get its breath back. */
    private static final int BLOWS = 36, LASTS = 14, SPENT = 10;
    /** From its middle to its mouth. */
    private static final double MOUTH = 1.7;

    private final ElderWyrm w;
    @Nullable
    private LivingEntity foe;
    /** Ticks into the clip; -1 while it is still on its way over. */
    private int t = -1;
    private int giveUpAt, readyAt;
    private Vec3 way = Vec3.ZERO;
    private final Set<LivingEntity> blown = new HashSet<>();

    ElderRebuke(ElderWyrm w) {
        this.w = w;
    }

    boolean busy() {
        return foe != null;
    }

    /** Drawing its breath, or blowing. */
    boolean windingUp() {
        return foe != null && t >= 0;
    }

    void struck(LivingEntity by) {
        if (foe != null || w.tickCount < readyAt || !able() || w.distanceTo(by) > FightBackConfig.elderRange()) return;
        foe = by;
        t = -1;
        giveUpAt = w.tickCount + FightBackConfig.elderPatience();
    }

    private boolean able() {
        return w.flying() && !w.edgeReturning() && !w.isVehicle() && !w.isTame();
    }

    void tick(ServerLevel level) {
        if (foe == null) return;
        if (!able() || t < BLOWS && !FightBack.may(w, foe)) {
            leave();
            return;
        }
        if (t < 0) {
            comeOver();
            return;
        }
        t++;
        w.getNavigation().stop();
        w.setDeltaMovement(w.getDeltaMovement().scale(0.8));
        if (t <= BLOWS - FightBackConfig.elderLock()) way = foe.getBoundingBox().getCenter().subtract(mouth(w.getLookAngle())).normalize();
        turn();
        Vec3 mouth = mouth(way);
        if (t < BLOWS) {
            Effort.inhale(level, w.getRandom(), mouth, way, 2 + 3.5 * t / BLOWS, 1 + 4 * t / BLOWS);
            return;
        }
        if (t >= BLOWS + LASTS) { // out of breath: it hangs there a moment, head low
            if (t >= BLOWS + LASTS + SPENT) leave();
            return;
        }
        if (t == BLOWS) w.playSound(ModSounds.ELDER_WYRM_BLOW.get(), 2.0F, 0.95F + w.getRandom().nextFloat() * 0.1F);
        blow(level, mouth, FightBackConfig.elderReach() * Math.min(1, (t - BLOWS + 1) / 8.0));
    }

    /** To where it can breathe on them from: a few blocks off, a little above. */
    private void comeOver() {
        double d = w.distanceTo(foe), near = FightBackConfig.elderReach() * 0.6;
        if (d <= near + 1 && w.hasLineOfSight(foe) && AttackTurns.claim(w, foe, BLOWS)) {
            t = 0;
            w.playAction("rebuke");
            w.playSound(ModSounds.ELDER_WYRM_INHALE.get(), 1.6F, 1.0F);
            return;
        }
        if (w.tickCount > giveUpAt || d > FightBackConfig.elderRange() * 1.5) {
            leave();
            return;
        }
        if (w.tickCount % 10 != 0) return;
        Vec3 off = w.position().subtract(foe.position()).multiply(1, 0, 1);
        off = off.lengthSqr() < 1 ? Vec3.directionFromRotation(0, w.getYRot() + 180) : off.normalize();
        Vec3 to = foe.position().add(off.scale(near * 0.85)).add(0, 2, 0);
        if (!holds(to)) { // out of its breath: they are out of its reach there
            leave();
            return;
        }
        w.getNavigation().moveTo(to.x, to.y, to.z, FightBackConfig.elderHurry());
    }

    private boolean holds(Vec3 at) {
        return w.level() instanceof ServerLevel l && ElderWyrm.breathHolds(l, at);
    }

    private void turn() {
        w.setYRot(Mth.approachDegrees(w.getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, 9));
        w.yBodyRot = w.yHeadRot = w.getYRot();
    }

    private Vec3 mouth(Vec3 to) {
        Vec3 flat = Vec3.directionFromRotation(0, w.getYRot());
        return w.position().add(flat.scale(MOUTH)).add(0, 0.9 + to.y * 0.3, 0);
    }

    /** The front of its breath is {@code far} blocks out: whoever it has come to is thrown along with it. */
    private void blow(ServerLevel level, Vec3 mouth, double far) {
        var r = w.getRandom();
        for (int i = 0; i < 9; i++) {
            Vec3 off = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).scale(0.13), to = way.add(off), p = mouth.add(way.scale(r.nextDouble() * 0.8));
            level.sendParticles(i % 3 == 0 ? ModWeather.ABYSS_BREATH.get() : ModWeather.BILLOW.get(), p.x, p.y, p.z, 0, to.x, to.y, to.z, 0.55 + 0.35 * r.nextDouble());
        }
        if (t % 2 == 0) Effort.wash(level, mouth.add(way.scale(far)), 3, 10);
        AABB box = new AABB(mouth, mouth.add(way.scale(far))).inflate(far * 0.45 + 0.5);
        reach(level, foe, mouth, far);
        for (LivingEntity e : Strays.in(w, foe, box)) reach(level, e, mouth, far);
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, box, p -> !(p instanceof AbstractArrow a) || ((ArrowGroundAccessor) a).endoverhaul$inGroundTime() == 0))
            if (within(p, mouth, far) && p.getDeltaMovement().dot(way) < 0) { // what flies at it is blown back the way it came, spent
                p.setDeltaMovement(way.scale(0.7).add(0, 0.1, 0));
                p.hasImpulse = p.hurtMarked = true;
            }
    }

    private boolean within(Entity e, Vec3 mouth, double far) {
        Vec3 to = e.getBoundingBox().getCenter().subtract(mouth);
        double along = to.dot(way);
        return to.length() <= far + 0.5 && along >= 0 && to.subtract(way.scale(along)).length() <= 0.7 + along * 0.32;
    }

    private void reach(ServerLevel level, LivingEntity e, Vec3 mouth, double far) {
        if (blown.contains(e) || !e.isAlive() || e.level() != level || e == foe && !FightBack.may(w, foe)) return;
        if (!within(e, mouth, far) || !w.hasLineOfSight(e)) return;
        blown.add(e);
        if (!FightBack.sweeps(w, e, FightBackConfig.elderDamage())) return;
        Vec3 flat = way.multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, w.getYRot()) : flat.normalize();
        GrazerPack.shove(e, flat, FightBackConfig.elderShove(), 0);
    }

    /** It has said it, or can't: it goes its way. */
    private void leave() {
        if (foe != null) AttackTurns.release(w, foe);
        readyAt = w.tickCount + FightBackConfig.elderCooldown();
        w.getNavigation().stop();
        if (t >= BLOWS && able()) { // that was that: it turns aside and goes
            Vec3 to = w.position().add(way.multiply(1, 0, 1).yRot(w.getRandom().nextBoolean() ? 1.7F : -1.7F).scale(12)).add(0, 3, 0);
            if (holds(to)) w.getNavigation().moveTo(to.x, to.y, to.z, 1.2);
        }
        foe = null;
        t = -1;
        blown.clear();
    }
}
