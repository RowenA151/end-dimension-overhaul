package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.mount.MountMath;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Client: what shows on a Void Drifter as it glides, swims and is fed (Rowen 2026-12-22): two thin trails off its fins and
 * a few sparks off its tail, a small flare of the fins, and the light of a berry running through it from mouth to tail.
 * Kept from its position alone, so everyone near sees it, not just its rider. Numbers in {@code look.drifter}.
 */
public final class DrifterLook {
    /** Ticks a flare of the fins takes, out and back. */
    private static final int FLARE = 16;

    /** Where both fin tips were at one tick, and how fast it was going (0..1, for how solid the trail is there). */
    public record Mark(Vec3 left, Vec3 right, float speed) {}

    private final VoidDrifter d;
    private final Deque<Mark> trail = new ArrayDeque<>();
    private boolean gliding;
    private int flare, untilFlare, fed, lastFed;
    private float tuck, tuckO, wing, wingO;
    private double sinkO;

    DrifterLook(VoidDrifter d) {
        this.d = d;
    }

    /** Once a client tick, after it has moved. */
    void tick(boolean inAir, boolean falling, boolean wet) {
        double sink = d.yo - d.getY();
        Vec3 step = new Vec3(d.getX() - d.xo, -sink, d.getZ() - d.zo);
        boolean was = gliding;
        gliding = inAir && !wet && (gliding || falling);
        if (flare > 0) flare--;
        if (gliding) {
            // As the glide opens, as it pulls up out of a dive, and now and then on the way.
            if (!was || sinkO > 0.5 && sink < sinkO - 0.08 || --untilFlare <= 0) flare();
            sparks(step);
        }
        sinkO = sink;
        tuckO = tuck;
        tuck += ((gliding && d.plunging() ? 1.0F : 0.0F) - tuck) * 0.25F;
        // Its small wings come out as it glides, half way in for a plunge, and away again once it is down.
        wingO = wing;
        float out = !gliding ? 0.0F : Mth.lerp(tuck, 1.0F, 0.3F);
        wing += (out - wing) * (out > wing ? 0.16F : 0.3F);
        if (wing < 0.01F && out == 0) wing = 0.0F;
        int keep = LookConfig.DRIFTER_TRAIL.i();
        if (gliding && keep > 0) trail.addFirst(new Mark(tip(1, 1.0F), tip(-1, 1.0F), (float) MountMath.share(step.length(), 0.25, 1.4)));
        else if (!trail.isEmpty()) trail.removeLast();
        while (trail.size() > keep) trail.removeLast();
        if (wet && step.lengthSqr() > 0.09)
            for (int side = -1; side <= 1; side += 2) {
                Vec3 at = tip(side, 1.0F);
                d.level().addParticle(ParticleTypes.BUBBLE, at.x, at.y, at.z, step.x * 0.2, 0.02, step.z * 0.2);
            }
        if (fed > 0) {
            fed--;
            ring();
        }
    }

    private void flare() {
        if (flare > 0) return;
        flare = FLARE;
        untilFlare = 60 + d.getRandom().nextInt(80);
    }

    private void sparks(Vec3 step) {
        var r = d.getRandom();
        double n = LookConfig.DRIFTER_SPARKS.get() * (0.5 + MountMath.share(step.length(), 0.25, 1.4));
        Vec3 tail = at(0.0, -size() * 1.35, 0.7);
        for (; n > 0; n--)
            if (n >= 1 || r.nextFloat() < n)
                d.level().addParticle(ParticleTypes.END_ROD, tail.x + (r.nextDouble() - 0.5) * size() * 0.6, tail.y + (r.nextDouble() - 0.5) * 0.4, tail.z + (r.nextDouble() - 0.5) * size() * 0.6,
                        step.x * 0.15, step.y * 0.15 - 0.01, step.z * 0.15);
    }

    /** It has {@code pips} now: one more than before is a berry just eaten. */
    void fed(int pips) {
        if (pips > lastFed && d.tickCount > 1 && LookConfig.DRIFTER_FED.i() > 0) {
            fed = LookConfig.DRIFTER_FED.i();
            var r = d.getRandom();
            ParticleOptions crumbs = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModChorus.DRIFTBERRIES.get()));
            Vec3 mouth = at(0.0, size() * 0.95, 0.45);
            for (int i = 0; i < 12; i++) d.level().addParticle(crumbs, mouth.x, mouth.y, mouth.z, (r.nextDouble() - 0.5) * 0.25, 0.1 + r.nextDouble() * 0.15, (r.nextDouble() - 0.5) * 0.25);
        }
        lastFed = pips;
    }

    /** A ring of light round its body, on its way from its mouth to its tail; at a full stomach the ring is denser. */
    private void ring() {
        int all = LookConfig.DRIFTER_FED.i();
        double along = 1.0 - (double) fed / all; // 0 mouth, 1 tail
        if (along > 0.7) return; // the glow fades out after it
        double z = size() * Mth.lerp(along / 0.7, 0.9, -1.3), wide = size() * (0.62 - 0.35 * along);
        int n = 3 + 2 * d.fed();
        for (int i = 0; i < n; i++) {
            double a = (i + d.getRandom().nextDouble()) * 2 * Math.PI / n;
            Vec3 p = at(Math.cos(a) * wide, z, 0.5 + Math.sin(a) * 0.55);
            d.level().addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0.0, 0.015, 0.0);
        }
    }

    private double size() {
        return d.getBbWidth();
    }

    /** A point on its body: {@code side} blocks to its left, {@code ahead} of its middle, {@code up} shares of its height; now. */
    private Vec3 at(double side, double ahead, double up) {
        return on(d.position(), d.yBodyRot, side, ahead, up);
    }

    private Vec3 on(Vec3 pos, float yaw, double side, double ahead, double up) {
        float r = yaw * Mth.DEG_TO_RAD;
        return pos.add(Mth.cos(r) * side - Mth.sin(r) * ahead, d.getBbHeight() * up, Mth.sin(r) * side + Mth.cos(r) * ahead);
    }

    /** The tip of its broad second fins, {@code side} 1 left or -1 right, or of the wing that comes out under them; drawn in in a plunge. */
    public Vec3 tip(int side, float partial) {
        double out = wing(partial) * LookConfig.DRIFTER_WING.f();
        return on(d.getPosition(partial), Mth.rotLerp(partial, d.yBodyRotO, d.yBodyRot), side * size() * (0.5 - 0.15 * tuck(partial) + 0.2 * out), -size() * 0.1, 0.6 + 0.15 * out);
    }

    /** Past the top of a leap or drop, until it is down. */
    public boolean gliding() {
        return gliding;
    }

    /** Its trail, newest first. */
    public Deque<Mark> trail() {
        return trail;
    }

    /** How far its fins are flared (0..1). */
    public float flare(float partial) {
        return flare <= 0 ? 0.0F : Mth.sin((float) Math.PI * Mth.clamp((flare - partial) / FLARE, 0.0F, 1.0F));
    }

    /** How far its fins are folded for a plunge (0..1). */
    public float tuck(float partial) {
        return Mth.lerp(partial, tuckO, tuck);
    }

    /** How far its small wings are out (0..1). */
    public float wing(float partial) {
        return Mth.lerp(partial, wingO, wing);
    }

    /** The light of a berry in it (0..1), brightest just after it is eaten. */
    public float fedLight(float partial) {
        if (fed <= 0) return 0.0F;
        float f = Mth.clamp((fed - partial) / LookConfig.DRIFTER_FED.i(), 0.0F, 1.0F);
        return f * Math.min(1.0F, (1.0F - f) * 6.0F);
    }
}
