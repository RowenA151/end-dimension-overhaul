package io.github.rowena151.endoverhaul.anim.life;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * How one creature's model comes alive on top of its clips (the life layer): which bones turn to look, breathe, blink,
 * trail behind the body's motion, lean into turns or twitch now and then. Angles in degrees, positions in model pixels,
 * speeds in blocks per second, times in seconds. Rotations follow the GeckoLib bone convention (+X pitches a bone
 * nose-up, +Y turns it to the creature's left, +Z rolls it). Pure data, no Minecraft types; each creature's profile
 * lives in {@code anim/life/creatures/} and is checked against its geo file by LifeLayerTest.
 */
public final class LifeProfile {
    public enum Axis { X, Y, Z }

    /** A bone that takes a share of the head's look (a neck chain splits it; shares usually add up to about 1). */
    public record Look(String bone, float yawShare, float pitchShare) {}

    /**
     * A breathing bone: scale and a small pitch/rise on a cycle of {@code period} seconds, quicker and deeper with
     * exertion (moving fast, just hurt).
     */
    public record Breathe(String bone, float period, float sx, float sy, float sz, float rotX, float posY) {}

    /** Eyes or lids that squash shut on scale Y for {@code duration} seconds about every {@code interval} seconds. */
    public record Blink(List<String> bones, float interval, float duration, float closedScale, float doubleChance) {}

    /**
     * A chain of bones (tail, tendrils, ears, filaments, antennae) that trails the body's motion through cascaded
     * springs, so a turn or a stop ripples down it. Signals (each a gain, 0 for none): {@code turn} degrees of bend on
     * {@code turnAxis} per degree/second of body turn (positive: swings out opposite the turn, like a trailing tail);
     * {@code side} per block/second of sideways drift on the same axis; {@code drag} degrees per block/second of forward
     * speed that a chain's tips trail back (a hanging bone swings back, a backward tail lifts); {@code lift} degrees per
     * block/second of climb that its tips rise (negative: they sag behind a climb). Plus a free sway of {@code swayAmp}
     * degrees over {@code swayPeriod} seconds on {@code swayAxis}, each link {@code phaseLag} radians behind the last
     * (a travelling wave). Link i carries {@code grow}^i of the motion; every link is clamped to +-{@code max}.
     */
    public record Chain(List<String> bones, Axis turnAxis, float turn, float side, float drag, float lift, Axis swayAxis, float swayAmp,
            float swayPeriod, float phaseLag, float freq, float damping, float grow, float max) {}

    /**
     * The whole body leaning into its motion: banks on Z into a turn ({@code bank} degrees per (deg/s x block/s); positive
     * rolls the inside of the turn down, as a flier banks, checked in game),
     * pitches on X when it speeds up or slows down ({@code surge} degrees per block/s/s) and with climb or fall
     * ({@code climb} degrees per block/s, positive: nose up when rising), clamped to +-{@code max}.
     */
    public record Lean(String bone, float bank, float surge, float climb, float max, float freq, float damping) {}

    /** A sudden flick now and then (ear, antenna, fin, lid): a damped wobble of {@code amp} degrees about every {@code interval} s. */
    public record Twitch(String bone, Axis axis, float amp, float interval, float freq) {}

    /**
     * A steady turn about one axis on the creature's own clock, {@code speed} degrees a second (a spinning part: a
     * Void Mote's lattice, its sparks' orbits). Kept out of clips, so no clip change ever unwinds it backwards.
     */
    public record Spin(String bone, Axis axis, float speed) {}

    public final String model;
    public final List<Look> looks;
    public final float lookMaxYaw, lookMaxPitch, lookFreq;
    public final List<Breathe> breathes;
    public final Blink blink;
    public final List<Chain> chains;
    public final Lean lean;
    public final List<Twitch> twitches;
    public final List<Spin> spins;
    /** Speed (blocks/s) counted as full exertion: breathing at its quickest and deepest. */
    public final float runSpeed;

    private LifeProfile(Builder b) {
        model = b.model;
        looks = List.copyOf(b.looks);
        lookMaxYaw = b.lookMaxYaw;
        lookMaxPitch = b.lookMaxPitch;
        lookFreq = b.lookFreq;
        breathes = List.copyOf(b.breathes);
        blink = b.blink;
        chains = List.copyOf(b.chains);
        lean = b.lean;
        twitches = List.copyOf(b.twitches);
        spins = List.copyOf(b.spins);
        runSpeed = b.runSpeed;
    }

    /** Every bone this profile moves (for the geo check). */
    public Set<String> bones() {
        Set<String> s = new LinkedHashSet<>();
        looks.forEach(l -> s.add(l.bone()));
        breathes.forEach(l -> s.add(l.bone()));
        if (blink != null) s.addAll(blink.bones());
        chains.forEach(c -> s.addAll(c.bones()));
        if (lean != null) s.add(lean.bone());
        twitches.forEach(t -> s.add(t.bone()));
        spins.forEach(t -> s.add(t.bone()));
        return s;
    }

    public static Builder of(String model) {
        return new Builder(model);
    }

    public static final class Builder {
        private final String model;
        private final List<Look> looks = new ArrayList<>();
        private float lookMaxYaw = 60, lookMaxPitch = 35, lookFreq = 4;
        private final List<Breathe> breathes = new ArrayList<>();
        private Blink blink;
        private final List<Chain> chains = new ArrayList<>();
        private Lean lean;
        private final List<Twitch> twitches = new ArrayList<>();
        private final List<Spin> spins = new ArrayList<>();
        private float runSpeed = 6;

        private Builder(String model) {
            this.model = model;
        }

        /** The head (or neck bones) turn toward what the creature looks at; shares split the angle down a neck. */
        public Builder look(String bone, float yawShare, float pitchShare) {
            looks.add(new Look(bone, yawShare, pitchShare));
            return this;
        }

        public Builder look(String bone) {
            return look(bone, 1, 1);
        }

        /** Limits of the look in degrees, and how quickly it follows (Hz; it settles with a slight overshoot). */
        public Builder lookLimits(float maxYaw, float maxPitch, float freq) {
            lookMaxYaw = maxYaw;
            lookMaxPitch = maxPitch;
            lookFreq = freq;
            return this;
        }

        public Builder breathe(String bone, float period, float sx, float sy, float sz, float rotX, float posY) {
            breathes.add(new Breathe(bone, period, sx, sy, sz, rotX, posY));
            return this;
        }

        /** A plain chest swell: {@code amount} of extra width and depth, half that in height. */
        public Builder breathe(String bone, float period, float amount) {
            return breathe(bone, period, amount, amount * 0.5F, amount, 0, 0);
        }

        public Builder blink(float interval, float duration, String... bones) {
            blink = new Blink(List.of(bones), interval, duration, 0.1F, 0.15F);
            return this;
        }

        public Builder chain(Chain c) {
            chains.add(c);
            return this;
        }

        /** Starts a chain over {@code bones} (root first) with gentle defaults; finish it with {@link ChainBuilder#done()}. */
        public ChainBuilder chain(String... bones) {
            return new ChainBuilder(this, List.of(bones));
        }

        public Builder lean(String bone, float bank, float surge, float climb, float max) {
            lean = new Lean(bone, bank, surge, climb, max, 2.5F, 0.7F);
            return this;
        }

        public Builder spin(String bone, Axis axis, float degreesPerSecond) {
            spins.add(new Spin(bone, axis, degreesPerSecond));
            return this;
        }

        public Builder twitch(String bone, Axis axis, float amp, float interval) {
            twitches.add(new Twitch(bone, axis, amp, interval, 3.5F));
            return this;
        }

        public Builder runSpeed(float blocksPerSecond) {
            runSpeed = blocksPerSecond;
            return this;
        }

        public LifeProfile build() {
            return new LifeProfile(this);
        }
    }

    public static final class ChainBuilder {
        private final Builder parent;
        private final List<String> bones;
        private Axis turnAxis = Axis.Y, swayAxis = Axis.Y;
        private float turn, side, drag, lift, swayAmp, swayPeriod = 3, phaseLag = 0.6F, freq = 2.2F, damping = 0.45F, grow = 1, max = 35;

        private ChainBuilder(Builder parent, List<String> bones) {
            this.parent = parent;
            this.bones = bones;
        }

        /** Bend on {@code axis} per degree/second of body turn (and per block/second of sideways drift). */
        public ChainBuilder turn(Axis axis, float perDegPerSec, float perSideSpeed) {
            turnAxis = axis;
            turn = perDegPerSec;
            side = perSideSpeed;
            return this;
        }

        /** Pitch on X per block/second of forward speed ({@code drag}) and of vertical speed ({@code lift}). */
        public ChainBuilder drag(float drag, float lift) {
            this.drag = drag;
            this.lift = lift;
            return this;
        }

        public ChainBuilder sway(Axis axis, float amp, float period, float phaseLag) {
            swayAxis = axis;
            swayAmp = amp;
            swayPeriod = period;
            this.phaseLag = phaseLag;
            return this;
        }

        /** How the springs feel: frequency in Hz, damping ratio (below 1 wobbles), growth of motion down the chain, clamp. */
        public ChainBuilder feel(float freq, float damping, float grow, float max) {
            this.freq = freq;
            this.damping = damping;
            this.grow = grow;
            this.max = max;
            return this;
        }

        public Builder done() {
            return parent.chain(new Chain(bones, turnAxis, turn, side, drag, lift, swayAxis, swayAmp, swayPeriod, phaseLag, freq, damping, grow, max));
        }
    }
}
