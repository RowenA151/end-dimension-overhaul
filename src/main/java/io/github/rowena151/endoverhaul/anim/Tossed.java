package io.github.rowena151.endoverhaul.anim;

import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.ThrownConfig;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * A blow to one that flies or swims carries it off. They steer every tick, which ate a knock before it was seen; now a plain one takes
 * the steering from it for a moment and a hard one for longer: it tumbles, and neither steers nor strikes until it has righted itself.
 * Server side; {@link Floored} hears of the blows, tells the clients and calls this.
 */
final class Tossed {
    private Tossed() {}

    /** What it keeps of its speed each tick, and off a wall. */
    private static final double AIR = 0.86, WATER = 0.8, WALL = -0.35;
    private static final Map<Mob, Toss> TOSSES = new WeakHashMap<>();

    private static final class Toss {
        boolean struck, hard;
        int until = -1;
        long wentDown = Long.MIN_VALUE / 2;
        Vec3 speed = Vec3.ZERO;
        float yaw, pitch;
    }

    /** One of {@link GaitController#FLYERS}, but for a giant Puffwisp: a blow only goes through that. */
    static boolean flyer(LivingEntity e) {
        return e instanceof Mob && Floored.ours(e) && GaitController.FLYERS.contains(Floored.model(e))
                && !(e instanceof Puffwisp p && p.giant());
    }

    static void struck(Mob m) {
        TOSSES.computeIfAbsent(m, k -> new Toss()).struck = true;
    }

    /** Out of its own control. */
    static boolean helpless(Mob m) {
        Toss t = TOSSES.get(m);
        return t != null && t.hard && m.tickCount < t.until;
    }

    /** A blow has the steering of it: {@link Floored#carried}. */
    static boolean carried(Mob m) {
        Toss t = TOSSES.get(m);
        return t != null && m.tickCount < t.until;
    }

    /** Before its own tick. */
    static void before(Mob m) {
        Toss t = TOSSES.get(m);
        if (t == null) return;
        if (!m.isAlive()) { // its death has motion of its own
            TOSSES.remove(m);
            return;
        }
        long now = m.level().getGameTime();
        if (t.struck) {
            t.struck = false;
            blow(m, t, now);
        }
        if (m.tickCount < t.until) {
            m.setDeltaMovement(t.speed);
            m.xxa = m.yya = m.zza = 0;
        } else if (now - t.wentDown > ThrownConfig.restTicks()) TOSSES.remove(m);
    }

    private static void blow(Mob m, Toss t, long now) {
        if (m.isPassenger() || m.isVehicle() || m.isNoAi() || WindUp.of(m) || m instanceof Skyfish f && f.stuck()) return;
        Vec3 speed = m.getDeltaMovement();
        if (helpless(m)) { // tumbling already: it only goes another way
            t.speed = speed;
            return;
        }
        Throws how = Floored.thrown(m, speed, now - t.wentDown);
        double hardFrom = ThrownConfig.downFromSpeed();
        boolean hard = how == Throws.HARD || how == Throws.FORWARD && hardFrom > 0 && speed.horizontalDistance() >= hardFrom && now - t.wentDown >= ThrownConfig.restTicks();
        if (how == Throws.NONE || m instanceof Onlooker o && o.steady(hard)) return;
        t.hard = hard;
        if (hard) t.wentDown = now;
        if (hard && m instanceof Rasp r) r.knockedOff();
        // One on a lead is held by it, and a Rasp struck lightly lets go by itself.
        int ticks = m.isLeashed() ? 0 : hard ? ThrownConfig.tumbleTicks() : m instanceof Rasp ? 0 : ThrownConfig.pushTicks();
        t.until = m.tickCount + ticks;
        t.speed = speed;
        t.yaw = m.getYRot();
        t.pitch = m.getXRot();
        Floored.tell(m, how, ThrownConfig.tumbleTicks());
    }

    /** Stopped short on this axis, it comes off whatever stopped it. */
    private static double left(double went, double speed, double keep) {
        return Math.abs(went) < 0.5 * Math.abs(speed) ? WALL : keep;
    }

    /** After it: whatever it steered, it goes where the blow sent it, facing as it did. */
    static void after(Mob m) {
        Toss t = TOSSES.get(m);
        if (t == null || m.tickCount >= t.until || !m.isAlive()) return;
        double keep = m.isInWater() ? WATER : AIR;
        double y = t.speed.y * left(m.getY() - m.yo, t.speed.y, keep);
        if (!m.isInWater() && !m.verticalCollision) y = Math.min(y, m.getDeltaMovement().y); // one that falls, falls
        t.speed = new Vec3(t.speed.x * left(m.getX() - m.xo, t.speed.x, keep), y, t.speed.z * left(m.getZ() - m.zo, t.speed.z, keep));
        m.setDeltaMovement(t.speed);
        m.hasImpulse = true;
        m.setYRot(t.yaw);
        m.yBodyRot = m.yHeadRot = t.yaw;
        m.setXRot(t.pitch);
    }
}
