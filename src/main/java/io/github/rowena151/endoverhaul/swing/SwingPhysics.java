package io.github.rowena151.endoverhaul.swing;

import io.github.rowena151.endoverhaul.config.SwinglineConfig;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Moves a player on their Swingline rope, after vanilla's own movement for the tick. Runs where the player is moved:
 * on the owner's client (the way Elytra flight is), while the server owns the rope and checks the player stays on it.
 * Gravity is the player's own ({@code Attributes.GRAVITY} and whatever changes it: Drift fields, flips, Slow Falling), so
 * the swing needs no special cases.
 */
public final class SwingPhysics {
    private SwingPhysics() {}

    /** Whether vanilla air movement ran this tick (so its drag and gravity can be swapped for the swing's). */
    static boolean airborne(Player p) {
        return !p.onGround() && !p.isInWater() && !p.isInLava() && !p.onClimbable() && !p.getAbilities().flying && !p.isFallFlying()
                && !p.hasEffect(MobEffects.LEVITATION);
    }

    /**
     * One tick on the rope. {@code preVy} is the player's vertical speed before vanilla moved them this tick (it decides
     * whether vanilla's Slow Falling cap applied).
     */
    public static void hang(Player p, Vec3 anchor, double length, double preVy) {
        Vec3 v = p.getDeltaMovement();
        double vx = v.x, vy = v.y, vz = v.z;
        boolean air = airborne(p);
        if (air) {
            double drag = SwinglineConfig.swingDrag();
            double g = p.getGravity();
            boolean slow = p.hasEffect(MobEffects.SLOW_FALLING);
            double used = slow && preVy <= 0 ? Math.min(g, 0.01) : g;
            double want = slow ? g * SwinglineConfig.slowFallSwingGravity() : g;
            vy = (vy / 0.98 + used - want) * drag;
            vx = vx / 0.91 * drag;
            vz = vz / 0.91 * drag;
        }
        Vec3 at = SwingHook.ropePoint(p);
        double[] pos = {at.x, at.y, at.z};
        double[] vel = {vx, vy, vz};
        SwingMath.constrain(pos, vel, anchor.x, anchor.y, anchor.z, length);
        if (air && SwingMath.taut(pos, anchor.x, anchor.y, anchor.z, length) && (p.xxa != 0 || p.zza != 0)) {
            // A pump never builds more speed than would carry you back to the anchor's height: no pumping over the top.
            double ceiling = SwingMath.pumpCeiling(pos, anchor.y, p.getGravity());
            double speed = Math.sqrt(vel[0] * vel[0] + vel[1] * vel[1] + vel[2] * vel[2]);
            if (speed < ceiling) {
                double yaw = Math.toRadians(p.getYRot());
                double fx = -Math.sin(yaw), fz = Math.cos(yaw), lx = Math.cos(yaw), lz = Math.sin(yaw);
                SwingMath.pump(vel, pos, anchor.x, anchor.y, anchor.z, fx * p.zza + lx * p.xxa, fz * p.zza + lz * p.xxa, SwinglineConfig.pumpAccel());
                SwingMath.cap(vel, ceiling);
            }
        }
        SwingMath.cap(vel, SwinglineConfig.maxSwingSpeed());
        double dx = pos[0] - at.x, dy = pos[1] - at.y, dz = pos[2] - at.z;
        if (dx * dx + dy * dy + dz * dz > 1.0E-8) p.move(MoverType.SELF, new Vec3(dx, dy, dz));
        p.setDeltaMovement(vel[0], vel[1], vel[2]);
        p.resetFallDistance();
    }

    /** One tick of a fling after letting go: horizontal speed is kept ({@code flingDrag}, not vanilla air drag). */
    public static void fling(Player p) {
        if (!airborne(p)) return;
        Vec3 v = p.getDeltaMovement();
        double k = SwinglineConfig.flingDrag() / 0.91;
        p.setDeltaMovement(v.x * k, v.y, v.z * k);
    }
}
