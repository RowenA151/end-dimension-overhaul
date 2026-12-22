package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * One Void Drifter's place in its pod (server only, never saved): it swims with the others near it, the way the one they
 * go by is going; when one leaps clear of the tears the rest follow it up one after another; hurt one and all of them
 * make off from there together. A Drifter with a rider leads any wild ones it passes.
 */
public final class Pod {
    private final VoidDrifter self;
    private List<VoidDrifter> near = List.of();
    private int breachIn, tries, boltTicks;

    public Pod(VoidDrifter self) {
        this.self = self;
    }

    /** Others of its kind close enough to swim with, as of its last look round. */
    public List<VoidDrifter> near() {
        return near;
    }

    private void look() {
        int r = MobLifeConfig.podRange();
        near = !MobLifeConfig.enabled() || r <= 0 ? List.of()
                : self.level().getEntitiesOfClass(VoidDrifter.class, self.getBoundingBox().inflate(r, 6, r), d -> d != self && d.isAlive() && !d.isNoAi());
    }

    /** The one it goes by: a ridden one, else a grown one before a young one, a large one before a small one, the eldest first; null when that is itself. */
    @Nullable
    public VoidDrifter leader() {
        VoidDrifter best = self;
        for (VoidDrifter d : near) if (d.isAlive() && rank(d) > rank(best)) best = d;
        return best == self ? null : best;
    }

    private static long rank(VoidDrifter d) {
        return (d.isVehicle() ? 4L << 32 : 0) + (d.isBaby() ? 0 : 2L << 32) + (d.isLarge() ? 1L << 32 : 0) - d.getId();
    }

    /** Once a server tick while it floats with nobody steering. */
    public void tick() {
        if ((self.tickCount + self.getId()) % 20 == 0) look();
        if (boltTicks > 0) boltTicks--;
        if (breachIn > 0 && --breachIn == 0 && !self.breach() && tries-- > 0) breachIn = 8; // no room just now: it turns, and tries again
        int every = MobLifeConfig.breachInterval(), lith = MobLifeConfig.lithBreachInterval();
        if (lith > 0 && self.underLith()) every = every <= 0 ? lith : Math.min(every, lith); // they go up to it as it passes
        if (breachIn == 0 && every > 0 && MobLifeConfig.enabled() && !self.isLeashed() && self.getRandom().nextInt(every) == 0 && self.breach()) follow();
    }

    /** It has leapt: the others go up after it, the nearest first. Public for tests and films. */
    public void follow() {
        look();
        for (VoidDrifter d : near)
            if (!d.isVehicle() && !d.isLeashed() && d.pod().breachIn == 0 && d.getRandom().nextInt(4) != 0) {
                d.pod().breachIn = 6 + (int) (d.distanceTo(self) * 2) + d.getRandom().nextInt(12);
                d.pod().tries = 12;
            }
    }

    /** The heading that keeps it with its pod; NaN when it leads, is alone, or is in its place. */
    public float heading() {
        VoidDrifter lead = leader();
        if (lead == null || self.isLeashed()) return Float.NaN;
        for (VoidDrifter d : near) { // room for each one's body
            double want = (self.getBbWidth() + d.getBbWidth()) / 2 + 1;
            if (d.distanceToSqr(self) < want * want) return toward(self.position().subtract(d.position()));
        }
        double keep = 4 + (self.getBbWidth() + lead.getBbWidth()) / 2;
        return lead.distanceToSqr(self) > keep * keep ? toward(lead.position().subtract(self.position())) : lead.getYRot();
    }

    private static float toward(Vec3 to) {
        return (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
    }

    /** One of the pod was hurt from {@code from}: all of them turn away and go. */
    public void bolt(Vec3 from) {
        look();
        flee(from);
        for (VoidDrifter d : near) if (!d.isVehicle() && !d.isLeashed()) d.pod().flee(from);
    }

    private void flee(Vec3 from) {
        if (!MobLifeConfig.enabled()) return;
        boltTicks = MobLifeConfig.podBoltTicks();
        self.swimTo(toward(self.position().subtract(from)), boltTicks);
    }

    /** Making off from something: it swims harder. */
    public boolean bolting() {
        return boltTicks > 0;
    }
}
