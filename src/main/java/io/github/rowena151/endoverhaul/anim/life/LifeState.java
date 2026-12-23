package io.github.rowena151.endoverhaul.anim.life;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One creature's life layer over time: the springs behind its look, lean and trailing chains, and the offsets they give
 * this frame. {@link #update} is called once per rendered frame (a repeat call at the same time changes nothing).
 * Pure maths (no Minecraft types).
 */
public final class LifeState {
    /** Degrees an alert one's head lifts, before its look shares (a sleeper's is laid down by its doze clip). */
    static final float ALERT_LIFT = 10;
    /** Turns a second of a dazed one's head. */
    private static final double REEL_HZ = 0.9;
    /** Per bone: rotation x, y, z (degrees), position x, y, z (pixels), scale x, y, z (multipliers). */
    private final Map<String, float[]> offsets = new LinkedHashMap<>();
    private final LifeProfile profile;
    private final Spring lookYaw = new Spring(), lookPitch = new Spring(), yawRate = new Spring(), exertion = new Spring(),
            life = new Spring(), forward = new Spring(), bank = new Spring(), surge = new Spring(), climb = new Spring(), doze = new Spring(), alert = new Spring(), cower = new Spring(), dazed = new Spring();
    private final Spring[][] chainTurn, chainPitch;
    private float lastTime = Float.NaN, lastYaw, breathPhase, lastForward;
    private float[] spinPhase;
    private boolean breathedOut;
    private String twitched;
    private float effort;

    public LifeState(LifeProfile profile) {
        this.profile = profile;
        int n = profile.chains.size();
        chainTurn = new Spring[n][];
        chainPitch = new Spring[n][];
        for (int i = 0; i < n; i++) {
            int links = profile.chains.get(i).bones().size();
            chainTurn[i] = new Spring[links];
            chainPitch[i] = new Spring[links];
            for (int k = 0; k < links; k++) {
                chainTurn[i][k] = new Spring();
                chainPitch[i][k] = new Spring();
            }
        }
        life.reset(1);
    }

    public LifeProfile profile() {
        return profile;
    }

    /** Did a breath turn from in to out in the last update? (What a small sound is timed by.) */
    public boolean breathedOut() {
        return breathedOut;
    }

    /** The bone that began to twitch in the last update, or null. */
    public String twitched() {
        return twitched;
    }

    /** How hard it is working, 0 (at rest) to 1.5. */
    public float effort() {
        return effort;
    }

    /** The offsets for this frame: bone name to {rx, ry, rz, px, py, pz, sx, sy, sz}. Valid until the next update. */
    public Map<String, float[]> update(LifeInput in, float strength) {
        float dt, before = lastTime;
        breathedOut = false;
        twitched = null;
        if (Float.isNaN(lastTime) || in.time() < lastTime || in.time() - lastTime > 1.0F) {
            dt = 0;
            lastYaw = in.bodyYaw();
            lastForward = in.forward();
            forward.reset(in.forward());
        } else {
            dt = in.time() - lastTime;
        }
        lastTime = in.time();
        if (dt == 0 && !offsets.isEmpty()) return offsets;
        offsets.values().forEach(LifeState::clear);

        float rate = 0;
        if (dt > 0) {
            rate = wrap(in.bodyYaw() - lastYaw) / dt;
            rate = Math.max(-720, Math.min(720, rate));
        }
        lastYaw = in.bodyYaw();
        float turn = yawRate.step(rate, dt, 4, 1);
        float fwd = forward.step(in.forward(), dt, 3, 1);
        float accel = dt > 0 ? (fwd - lastForward) / dt : 0;
        lastForward = fwd;
        float speed = (float) Math.sqrt(in.forward() * in.forward() + in.side() * in.side() + in.vertical() * in.vertical());
        float ex = exertion.step(Math.min(1, speed / Math.max(0.1F, profile.runSpeed) + (in.hurt() ? 0.6F : 0)), dt, 0.35F, 1);
        ex = Math.max(0, Math.min(1.5F, ex));
        effort = ex;
        float alive = Math.max(0, Math.min(1, life.step(in.alive() ? 1 : 0, dt, 1.2F, 1)));
        float k = alive * strength;

        // moods: falling asleep takes a second or two, waking and pricking up take no time at all
        boolean asleep = in.mood() == LifeInput.DOZING;
        float dz = Math.max(0, Math.min(1, doze.step(asleep ? 1 : 0, dt, asleep ? 0.35F : 2.5F, 1)));
        float al = Math.max(0, Math.min(1.3F, alert.step(in.mood() == LifeInput.ALERT ? 1 : 0, dt, 2.2F, 0.55F)));

        float free = (1 - dz) * (1 - Math.max(0, Math.min(1, cower.step(in.mood() == LifeInput.COWERING ? 1 : 0, dt, 2.2F, 1))));

        // dazed: it comes on at once and wears off slowly
        float dazzle = Math.max(0, Math.min(1, dazed.step(in.mood() == LifeInput.DAZED ? 1 : 0, dt, in.mood() == LifeInput.DAZED ? 2.5F : 0.6F, 1)));
        if (dazzle < 0.01F) dazzle = 0;
        double reel = 2 * Math.PI * in.time() * REEL_HZ + (in.seed() & 7) * 0.8;

        // look
        if (!profile.looks.isEmpty()) {
            float nod = al * ALERT_LIFT;
            float y = lookYaw.step(clamp(in.headYaw(), profile.lookMaxYaw) * free * (1 - dazzle), dt, profile.lookFreq, 0.75F);
            float p = lookPitch.step(clamp(in.headPitch(), profile.lookMaxPitch) * free, dt, profile.lookFreq, 0.75F);
            for (LifeProfile.Look l : profile.looks) {
                float[] o = of(l.bone());
                o[0] += (p + nod) * l.pitchShare() * k;
                o[1] += y * l.yawShare() * k;
            }
            if (dazzle > 0) {
                // The head rolls round loosely; for the last part of every turn it is shaken hard, to clear it.
                double shake = Math.pow(0.5 + 0.5 * Math.sin(reel * 0.5), 4) * Math.sin(2 * Math.PI * in.time() * 4.5);
                float[] o = of(profile.looks.get(profile.looks.size() - 1).bone());
                o[0] += (float) (12 * Math.cos(reel)) * dazzle * k;
                o[1] += (float) (18 * Math.sin(reel) + 22 * shake) * dazzle * k;
                o[2] += (float) (16 * Math.sin(reel - 0.6)) * dazzle * k;
            }
        }

        // breathing: the phase advances faster with exertion, so the rhythm never jumps
        if (!profile.breathes.isEmpty()) {
            float rush = (1 + ex * 1.4F + al * 0.8F) * (1 - 0.5F * dz);
            float whole = Math.max(0.2F, profile.breathes.get(0).period()), full = 0.5F + (in.seed() & 7) * 0.4F / (2 * (float) Math.PI);
            breathedOut = Math.floor(breathPhase / whole + full) < Math.floor((breathPhase + dt * rush) / whole + full);
            breathPhase += dt * rush;
            float depth = (1 + ex * 0.6F + dz * 1.2F) * k;
            for (LifeProfile.Breathe b : profile.breathes) {
                double ph = 2 * Math.PI * (breathPhase / Math.max(0.2F, b.period())) + (in.seed() & 7) * 0.4;
                float s = (float) (0.5 - 0.5 * Math.cos(ph)); // 0 (out) .. 1 (in), easing at both ends
                float[] o = of(b.bone());
                o[0] += b.rotX() * s * depth; // tips back (nose-up) on the in-breath
                o[4] += b.posY() * s * depth;
                o[6] *= 1 + b.sx() * s * depth;
                o[7] *= 1 + b.sy() * s * depth;
                o[8] *= 1 + b.sz() * s * depth;
            }
        }

        // blinking: stateless, from the time and the creature's seed
        if (profile.blink != null && alive > 0.5F) {
            float shut = Blinks.closed(in.time(), in.seed(), profile.blink.interval(), profile.blink.duration(), profile.blink.doubleChance()) * (1 - al);
            shut = Math.max(shut, dz); // asleep, shut; alert, wide open
            shut = Math.max(shut, dazzle * (0.75F + 0.25F * (float) Math.sin(reel * 3))); // dazed, squinting
            if (shut > 0) {
                float sy = 1 - (1 - profile.blink.closedScale()) * shut;
                for (String bone : profile.blink.bones()) of(bone)[7] *= sy;
            }
        }

        // trailing chains
        for (int i = 0; i < profile.chains.size(); i++) {
            LifeProfile.Chain c = profile.chains.get(i);
            // In a right turn (yaw rising) the body's rear swings left under a trailing tail, so its tip lags to the right:
            // +Y on a bone that points back. Drifting left leaves it to the right the same way.
            float turnSignal = turn * c.turn() + in.side() * c.side();
            // -X trails a chain's tips back and up (hanging bones swing back, backward tails lift)
            float pitchSignal = -(fwd * c.drag() + in.vertical() * c.lift());
            float prevT = turnSignal, prevP = pitchSignal, w = 1;
            for (int l = 0; l < c.bones().size(); l++) {
                float t = chainTurn[i][l].step(prevT, dt, c.freq(), c.damping());
                float p = chainPitch[i][l].step(prevP, dt, c.freq(), c.damping());
                prevT = t;
                prevP = p;
                float sway = c.swayAmp() == 0 ? 0
                        : c.swayAmp() * (float) Math.sin(2 * Math.PI * in.time() / Math.max(0.2F, c.swayPeriod()) - l * c.phaseLag() + (in.seed() & 15) * 0.39);
                float[] o = of(c.bones().get(l));
                o[axis(c.turnAxis())] += clamp(t * w, c.max()) * k;
                o[0] += clamp(p * w, c.max()) * k;
                o[axis(c.swayAxis())] += sway * w * k * (1 - 0.7F * dz);
                w *= c.grow();
            }
        }

        // leaning into motion
        if (profile.lean != null) {
            LifeProfile.Lean le = profile.lean;
            // Into the turn: a right turn (yaw rising) rolls the right side down, which is -Z on a GeckoLib bone (+Z lifts
            // the right side). Checked in game on the Breath Grazer (AnimFlyTour): the first sign banked outward.
            float b = bank.step(clamp(-turn * fwd * le.bank(), le.max()), dt, le.freq(), le.damping());
            float s = surge.step(clamp(-accel * le.surge(), le.max()), dt, le.freq(), le.damping()); // dips nose-down speeding up
            float cl = climb.step(clamp(in.vertical() * le.climb(), le.max()), dt, le.freq(), le.damping()); // nose-up rising
            float[] o = of(le.bone());
            o[2] += b * k;
            o[0] += (s + cl) * k;
            // dazed: it sways on its feet, a little behind its head
            o[2] += (float) (9 * Math.sin(reel - 1.4)) * dazzle * k;
            o[0] += (float) (4 * Math.cos(reel - 1.4)) * dazzle * k;
        }

        // twitches: stateless damped flicks
        for (LifeProfile.Twitch t : profile.twitches) {
            float a = Blinks.flick(in.time(), in.seed() ^ t.bone().hashCode(), t.interval(), t.freq());
            if (dt > 0 && Blinks.flicked(before, in.time(), in.seed() ^ t.bone().hashCode(), t.interval())) twitched = t.bone();
            if (a != 0) of(t.bone())[axis(t.axis())] += t.amp() * a * k * (1 + al * 0.6F - dz * 0.5F);
        }

        spins(in, dt);
        return offsets;
    }

    private float[] of(String bone) {
        return offsets.computeIfAbsent(bone, b -> clear(new float[9]));
    }

    private static float[] clear(float[] o) {
        for (int i = 0; i < 6; i++) o[i] = 0;
        o[6] = o[7] = o[8] = 1;
        return o;
    }

    private static int axis(LifeProfile.Axis a) {
        return a.ordinal();
    }

    /**
     * Spins only (for when the rest of the layer is turned off: a spin is part of how the creature looks, not extra
     * life). Same clock as {@link #update}; call one or the other each frame.
     */
    public Map<String, float[]> updateSpins(LifeInput in) {
        float dt = Float.isNaN(lastTime) || in.time() < lastTime || in.time() - lastTime > 1.0F ? 0 : in.time() - lastTime;
        lastTime = in.time();
        offsets.values().forEach(LifeState::clear);
        spins(in, dt);
        return offsets;
    }

    /**
     * Steady turns: each spin's angle advances by its speed over the frame (a per-creature start angle, so two never
     * turn in step). Kept as a phase, not worked out from the time, so the time's wrap (and a pause) never jumps it.
     */
    private void spins(LifeInput in, float dt) {
        if (profile.spins.isEmpty()) return;
        if (spinPhase == null) {
            spinPhase = new float[profile.spins.size()];
            for (int i = 0; i < spinPhase.length; i++)
                spinPhase[i] = ((in.seed() ^ profile.spins.get(i).bone().hashCode()) & 0xFFFF) * (360F / 0x10000);
        }
        for (int i = 0; i < spinPhase.length; i++) {
            LifeProfile.Spin sp = profile.spins.get(i);
            spinPhase[i] = spinStep(spinPhase[i], sp.speed(), dt);
            of(sp.bone())[axis(sp.axis())] += spinPhase[i];
        }
    }

    /** A spin's angle after {@code dt} seconds more, kept within 0..360 (a whole turn looks the same as none). */
    static float spinStep(float angle, float degreesPerSecond, float dt) {
        float a = (angle + degreesPerSecond * dt) % 360F;
        return a < 0 ? a + 360 : a;
    }

        static float clamp(float v, float max) {
        return Math.max(-max, Math.min(max, v));
    }

    static float wrap(float deg) {
        float d = deg % 360;
        if (d >= 180) d -= 360;
        if (d < -180) d += 360;
        return d;
    }
}
