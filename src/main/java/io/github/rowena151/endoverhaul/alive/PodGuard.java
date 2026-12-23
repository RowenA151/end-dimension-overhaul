package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.combat.AttackTurns;
import io.github.rowena151.endoverhaul.combat.FightBack;
import io.github.rowena151.endoverhaul.config.FightBackConfig;
import io.github.rowena151.endoverhaul.entity.GrazerPack;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.fray.Strays;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * One of a pod of wild Void Drifters was struck (2026-12-23): the others make off, and the nearest large grown one stays
 * between. It swims at whoever did it, rears up out of the tears with its fins spread, and comes down flat: the tears it
 * throws up knock them off their feet. Once, then it follows its pod. Server only, ticked by {@link Pod}.
 */
public final class PodGuard {
    /** Ticks into its `slam` clip at which it comes down (a little after the clip's 1.15 s, which reaches players late), and those the wave runs on after. */
    private static final int LANDS = 25, RUNS = 5;

    private final VoidDrifter self;
    @Nullable
    private LivingEntity foe;
    /** Ticks into the clip; -1 while it still swims at them. */
    private int t = -1;
    private int giveUpAt, readyAt, heldTill;
    /** The way it comes down, once it has stopped turning. */
    private float yaw;
    private final Set<LivingEntity> met = new HashSet<>();

    PodGuard(VoidDrifter self) {
        this.self = self;
    }

    /** The one of {@code struck}'s pod that will stand up to {@code by}, or null. */
    @Nullable
    static VoidDrifter of(VoidDrifter struck, List<VoidDrifter> pod, LivingEntity by) {
        if (pod.isEmpty()) return null; // nobody to stand up for
        VoidDrifter best = struck.pod().guard().dares(by) ? struck : null;
        for (VoidDrifter d : pod) if (d.pod().guard().dares(by) && (best == null || d.distanceToSqr(by) < best.distanceToSqr(by))) best = d;
        return best;
    }

    private boolean dares(LivingEntity by) {
        return foe == null && self.tickCount >= readyAt && able() && FightBack.may(self, by) && self.distanceTo(by) <= FightBackConfig.drifterRange();
    }

    /** Wild, large and on the tears: one that somebody rode, fed or bred is theirs, and stands up to nobody. */
    private boolean able() {
        return self.isAlive() && self.isLarge() && !self.isBaby() && !self.isVehicle() && !self.fromBucket() && !self.isChorusSaddled() && !self.isPersistenceRequired() && !self.leaping() && (self.inWater() || !Double.isNaN(self.tearsSurface()));
    }

    void stand(LivingEntity by) {
        foe = by;
        t = -1;
        heldTill = 0;
        self.forgetShore();
        giveUpAt = self.tickCount + FightBackConfig.drifterPatience();
    }

    /** On its way to somebody, or at it. */
    public boolean busy() {
        return foe != null;
    }

    /** Rearing up, or coming down. */
    public boolean windingUp() {
        return foe != null && t >= 0;
    }

    /** The way to whom it stands up to. */
    float heading() {
        return t >= LANDS - FightBackConfig.drifterLock() ? yaw : Pod.toward(foe.position().subtract(self.position()));
    }

    void tick() {
        if (foe == null || !(self.level() instanceof ServerLevel level)) return;
        if (!able() || t < LANDS && !FightBack.may(self, foe)) {
            off();
            return;
        }
        double reach = FightBackConfig.drifterReach();
        if (t < 0) {
            if (self.tickCount > giveUpAt) {
                off();
                return;
            }
            boolean faces = Math.abs(Mth.wrapDegrees(heading() - self.getYRot())) < 25;
            if (!faces || gap(foe) > reach * (self.tickCount < heldTill ? 0.9 : 0.6) || Math.abs(foe.getY() - self.getY()) > 3 || !AttackTurns.claim(self, foe, LANDS)) return;
            t = 0;
            self.triggerAnim(Anims.ACTION, "slam");
            self.playSound(ModSounds.VOID_DRIFTER_REAR.get(), 1.4F, 0.95F + self.getRandom().nextFloat() * 0.1F);
            return;
        }
        t++;
        if (t == LANDS - FightBackConfig.drifterLock()) yaw = self.getYRot();
        double top = self.inWater() ? self.waterSurface() : self.tearsSurface();
        if (t < LANDS) { // tears run off it as it rises
            Vec3 f = Vec3.directionFromRotation(0, self.getYRot()).scale(self.getBbWidth() * 0.5);
            level.sendParticles(drops(), self.getX() + f.x, top + 0.5 + 0.8 * t / LANDS, self.getZ() + f.z, 2, self.getBbWidth() * 0.25, 0.2, self.getBbWidth() * 0.25, 0.02);
            return;
        }
        if (t == LANDS) {
            self.playSound(ModSounds.VOID_DRIFTER_SLAM.get(), 1.8F, 0.95F + self.getRandom().nextFloat() * 0.1F);
            level.sendParticles(ModWeather.VOID_SPARK.get(), self.getX(), top + 0.1, self.getZ(), 50, self.getBbWidth() * 0.5, 0.1, self.getBbWidth() * 0.5, 0.2);
        }
        double out = reach * (t - LANDS + 1) / RUNS;
        spray(level, top, out);
        if (t < LANDS || t >= LANDS + RUNS) {
            off();
            return;
        }
        wash(foe, out);
        for (LivingEntity e : Strays.in(self, foe, self.getBoundingBox().inflate(out, 1.5, out))) wash(e, out);
    }

    private ParticleOptions drops() {
        return self.inWater() ? ParticleTypes.SPLASH : ModWeather.TEAR_SPRAY.get();
    }

    /** Between the edges of the two. */
    private double gap(LivingEntity e) {
        return Math.sqrt(Mth.square(e.getX() - self.getX()) + Mth.square(e.getZ() - self.getZ())) - (self.getBbWidth() + e.getBbWidth()) / 2;
    }

    /** What it knocked up, thrown out ahead of it, {@code out} blocks from its side by now. */
    private void spray(ServerLevel level, double top, double out) {
        var r = self.getRandom();
        for (int i = 0; i < 26; i++) {
            double a = (self.getYRot() + 90 + (r.nextDouble() - 0.5) * 150) * Mth.DEG_TO_RAD, d = self.getBbWidth() / 2 + out * (0.6 + 0.4 * r.nextDouble());
            level.sendParticles(drops(), self.getX() + Math.cos(a) * d, top + 0.1, self.getZ() + Math.sin(a) * d, 0, Math.cos(a) * 0.5, 0.9 + r.nextDouble() * 0.6, Math.sin(a) * 0.5, 0.35);
        }
    }

    /** The wave has come {@code out} blocks: it throws whoever it reaches, once, up more than away. */
    private void wash(LivingEntity e, double out) {
        if (met.contains(e) || !e.isAlive() || e.level() != self.level() || gap(e) > out || Math.abs(e.getY() - self.getY()) > 3 || !self.hasLineOfSight(e) || e == foe && !FightBack.may(self, e)) return;
        Vec3 way = e.position().subtract(self.position()).multiply(1, 0, 1);
        if (way.dot(Vec3.directionFromRotation(0, self.getYRot())) < 0) return; // behind it there is no wave
        met.add(e);
        if (!FightBack.sweeps(self, e, FightBackConfig.drifterDamage())) return;
        way = way.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, self.getYRot()) : way.normalize();
        GrazerPack.shove(e, way, FightBackConfig.drifterShove(), FightBackConfig.drifterLift());
    }

    /** Done, or it can't: after its pod. */
    private void off() {
        Vec3 from = foe.position();
        cancel();
        self.pod().flee(from);
    }

    /** Broken off: somebody steers it now, or it is out of the tears. */
    public void cancel() {
        if (foe == null) return;
        AttackTurns.release(self, foe);
        readyAt = self.tickCount + FightBackConfig.drifterCooldown();
        foe = null;
        t = -1;
        met.clear();
    }

    /** The bank is before it: it holds there a moment, facing them. */
    public void hold() {
        heldTill = self.tickCount + 10;
    }

    /** Lying where it is: at the bank, or at it. */
    boolean still() {
        return foe != null && (t >= 0 || self.tickCount < heldTill);
    }
}
