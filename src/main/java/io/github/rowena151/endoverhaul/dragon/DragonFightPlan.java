package io.github.rowena151.endoverhaul.dragon;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Predicate;

/**
 * The dragon fight's plan (change plan 2026-12-20, "3 phases and 14 attacks"), free of Minecraft types: which phase a
 * fight is in, which attacks each phase (and a wild dragon) has, how one is picked, how long a telegraph lasts, and the
 * shapes every attack hits (lanes, strips, rings, sweeps, spiral arms). {@code DragonAttacks} plays them in the world;
 * the numbers come from {@code dragonAttacks}.
 */
public final class DragonFightPlan {
    private DragonFightPlan() {}

    /** The three phases: towers stand (1), the towers are down (2), it is badly hurt (3). There is no health floor. */
    public enum Phase {
        TOWER_WATCH, HUNT, UNBOUND
    }

    /** How an attack is run: by vanilla's own phases (with the mod's telegraphs), scripted, cast by a crystal, or a punish. */
    public enum Run {
        VANILLA, SCRIPTED, CRYSTAL, PUNISH
    }

    /**
     * The fourteen attacks. {@code wild}: a wild dragon uses it while hunting; {@code cornered}: a wild dragon adds it
     * once badly hurt ({@code dragonAttacks.wildCornerHealth}).
     */
    public enum Attack {
        BREATH_STRAFE(Phase.TOWER_WATCH, Run.VANILLA, true, false),
        STORM_CALL(Phase.TOWER_WATCH, Run.SCRIPTED, false, false),
        TOWER_SWEEP(Phase.TOWER_WATCH, Run.SCRIPTED, false, false),
        CRYSTAL_WARD(Phase.TOWER_WATCH, Run.CRYSTAL, false, false),
        LANE_CHARGE(Phase.HUNT, Run.VANILLA, true, false),
        BREATH_SWEEP(Phase.HUNT, Run.SCRIPTED, false, true),
        TALON_RAKE(Phase.HUNT, Run.SCRIPTED, true, false),
        DOWNDRAFT(Phase.HUNT, Run.SCRIPTED, false, false),
        GROUNDING_CHAIN(Phase.HUNT, Run.SCRIPTED, true, false),
        STARFALL_DIVE(Phase.UNBOUND, Run.SCRIPTED, false, true),
        ABYSS_BARRAGE(Phase.UNBOUND, Run.SCRIPTED, false, false),
        SPIRAL_BREATH(Phase.UNBOUND, Run.SCRIPTED, false, false),
        ANCHOR_THRASH(Phase.UNBOUND, Run.PUNISH, false, false),
        LAST_BREATH(Phase.UNBOUND, Run.SCRIPTED, false, false);

        public final Phase phase;
        public final Run run;
        public final boolean wild, cornered;

        Attack(Phase phase, Run run, boolean wild, boolean cornered) {
            this.phase = phase;
            this.run = run;
            this.wild = wild;
            this.cornered = cornered;
        }

        /** Whether the director picks it (crystal casts and punishes start on their own). */
        public boolean picked() {
            return run == Run.VANILLA || run == Run.SCRIPTED;
        }
    }

    /**
     * The phase an Eyrie dragon's fight is in: Tower Watch while any of its crystals stands, Unbound at or under
     * {@code phase3Health} of its health, the Hunt between. A wild dragon (no towers) is always in the Hunt, cornered
     * under its own share.
     */
    public static Phase phase(int crystals, double healthShare, double phase3Health) {
        if (healthShare <= phase3Health) return Phase.UNBOUND;
        return crystals > 0 ? Phase.TOWER_WATCH : Phase.HUNT;
    }

    /**
     * The attacks the director may pick: an Eyrie dragon's are its phase's (the Breath Strafe and Lane Charge carry on
     * through every phase after their own, as vanilla's flight does); a wild dragon's are its hunt set, plus the
     * cornered ones once {@code cornered}. Never the crystal's cast or the anchor punish.
     */
    public static List<Attack> pool(Phase phase, boolean wild, boolean cornered) {
        List<Attack> out = new ArrayList<>();
        for (Attack a : Attack.values()) {
            if (!a.picked()) continue;
            if (wild) {
                if (a.wild || cornered && a.cornered) out.add(a);
            } else if (a.phase == phase || (a.run == Run.VANILLA || a == Attack.GROUNDING_CHAIN) && a.phase.ordinal() < phase.ordinal()) { // a glider is brought down in the last phase too
                out.add(a);
            }
        }
        return out;
    }

    /**
     * Picks the next attack from {@code pool}: one {@code ready} (off cooldown, with a target that suits it), not
     * {@code last} if anything else is ready; {@code roll} in [0, 1) chooses among them. Null when none is ready.
     */
    public static Attack pick(List<Attack> pool, Predicate<Attack> ready, Attack last, double roll) {
        List<Attack> ok = new ArrayList<>();
        for (Attack a : pool) if (ready.test(a)) ok.add(a);
        if (ok.size() > 1 && last != null) ok.remove(last);
        if (ok.isEmpty()) return null;
        return ok.get(Math.min(ok.size() - 1, (int) Math.floor(Math.max(0.0, roll) * ok.size())));
    }

    // ---- its rhythm: strings of attacks, a rest after each, a roar as each phase begins ----

    /** How far the fight has built, 0..2: an Eyrie dragon's phase; a wild dragon 0, cornered 1. */
    public static int rank(Phase phase, boolean wild, boolean cornered) {
        return wild ? cornered ? 1 : 0 : phase.ordinal();
    }

    /** Whether {@code a} leaves the dragon low or on the ground when it is done: the players' opening, so it ends a string. */
    public static boolean closes(Attack a) {
        return a == Attack.DOWNDRAFT || a == Attack.STARFALL_DIVE || a == Attack.LAST_BREATH;
    }

    /** Whether {@code a} strikes only what is on the ground or near it: wasted on someone high in the air. */
    public static boolean grounded(Attack a) {
        return a == Attack.STORM_CALL || a == Attack.BREATH_SWEEP || a == Attack.TALON_RAKE || a == Attack.DOWNDRAFT
                || a == Attack.STARFALL_DIVE || a == Attack.ABYSS_BARRAGE || a == Attack.SPIRAL_BREATH;
    }

    /** The speed of a chain thrown at someone moving at {@code flight}: its own, or {@code gain} over theirs, {@code top} at most. */
    public static double chainSpeed(double own, double flight, double gain, double top) {
        return Math.min(Math.max(own, top), Math.max(own, flight + gain));
    }

    /** What flows out of {@code a} in the same string: each picks up where the last one left the players. */
    public static List<Attack> follows(Attack a) {
        return switch (a) {
            case BREATH_STRAFE -> List.of(Attack.LANE_CHARGE, Attack.TALON_RAKE); // the fireball breaks their line, it comes through
            case LANE_CHARGE -> List.of(Attack.BREATH_SWEEP, Attack.DOWNDRAFT); // past them, it turns and breathes
            case TALON_RAKE -> List.of(Attack.BREATH_SWEEP, Attack.DOWNDRAFT);
            case BREATH_SWEEP -> List.of(Attack.TALON_RAKE, Attack.DOWNDRAFT, Attack.STARFALL_DIVE);
            case GROUNDING_CHAIN -> List.of(Attack.TALON_RAKE, Attack.STARFALL_DIVE); // pulled down, then set upon
            case ABYSS_BARRAGE, SPIRAL_BREATH -> List.of(Attack.STARFALL_DIVE, Attack.LANE_CHARGE); // off their feet, then the dive
            default -> List.of();
        };
    }

    /** The attack that opens the phase of this {@link #rank}, straight after its roar (null: any). */
    public static Attack opener(int rank, boolean wild) {
        if (rank <= 0) return null;
        return wild || rank == 2 ? Attack.STARFALL_DIVE : Attack.TALON_RAKE;
    }

    /**
     * Picks attack number {@code step} (from 0) of a string of {@code length}: as {@link #pick}, but after the first it
     * takes one that {@link #follows} the last if any is ready, and it keeps the attacks that {@link #closes close} a
     * string for its end.
     */
    public static Attack compose(List<Attack> pool, Predicate<Attack> ready, Attack last, int step, int length, double roll) {
        List<Attack> ok = new ArrayList<>();
        for (Attack a : pool) if (ready.test(a)) ok.add(a);
        if (step > 0 && last != null) ok = prefer(ok, follows(last)::contains);
        if (length > 1) ok = prefer(ok, a -> closes(a) == step >= length - 1);
        return pick(ok, a -> true, last, roll);
    }

    /** Those of {@code from} that pass, or all of them if none do. */
    private static List<Attack> prefer(List<Attack> from, Predicate<Attack> want) {
        List<Attack> out = new ArrayList<>();
        for (Attack a : from) if (want.test(a)) out.add(a);
        return out.isEmpty() ? from : out;
    }

    /** Whether a string ends with {@code done}, its attack number {@code step} (from 0) of {@code length}. */
    public static boolean stringOver(Attack done, int step, int length) {
        return closes(done) || step >= length - 1;
    }

    /**
     * Whether a shock running outward, from {@code before} to {@code wave} this tick, reaches someone {@code dist} from
     * its middle who stands {@code up} off the ground.
     */
    public static boolean onWave(double dist, double before, double wave, double up) {
        return dist >= before - 1.0 && dist <= wave + 1.0 && up < 0.4;
    }

    /**
     * Index of the fighter to aim at among {@code n}: with {@code rotate}, never {@code lastIndex} if there are others;
     * {@code roll} in [0, 1) picks among the rest. -1 with none.
     */
    public static int target(int n, int lastIndex, boolean rotate, double roll) {
        if (n <= 0) return -1;
        if (!rotate || n == 1 || lastIndex < 0 || lastIndex >= n) return Math.min(n - 1, (int) Math.floor(Math.max(0.0, roll) * n));
        int i = Math.min(n - 2, (int) Math.floor(Math.max(0.0, roll) * (n - 1)));
        return i >= lastIndex ? i + 1 : i;
    }

    /**
     * A telegraph's length: {@code base} ticks, longer for a slow (old) dragon and shorter for a fast (young) one when
     * {@code ageScale} ({@code base / speed}), never under {@code min}.
     */
    public static int telegraph(int base, double ageSpeed, boolean ageScale, int min) {
        double t = ageScale && ageSpeed > 1.0E-3 ? base / ageSpeed : base;
        return Math.max(min, (int) Math.round(t));
    }

    /** How many of something an attack makes: {@code base} plus {@code perFighter} for each fighter past the first. */
    public static int count(int base, int perFighter, int fighters) {
        return Math.max(0, base + Math.max(0, perFighter) * Math.max(0, fighters - 1));
    }

    // ---- shapes (horizontal, x/z) ----

    /** Distance from (px, pz) to the segment a-b. */
    public static double toSegment(double px, double pz, double ax, double az, double bx, double bz) {
        double dx = bx - ax, dz = bz - az, len2 = dx * dx + dz * dz;
        double t = len2 < 1.0E-9 ? 0.0 : Math.max(0.0, Math.min(1.0, ((px - ax) * dx + (pz - az) * dz) / len2));
        double cx = ax + t * dx - px, cz = az + t * dz - pz;
        return Math.sqrt(cx * cx + cz * cz);
    }

    /** Whether (px, pz) stands in the lane a-b of full {@code width} (a charge's lane). */
    public static boolean inLane(double px, double pz, double ax, double az, double bx, double bz, double width) {
        return toSegment(px, pz, ax, az, bx, bz) <= width / 2.0;
    }

    /**
     * Where (px, pz) lies against the line from a toward b: {along, side} in blocks (side positive to the right of the
     * heading, as the dragon's right wing).
     */
    public static double[] frame(double px, double pz, double ax, double az, double bx, double bz) {
        double dx = bx - ax, dz = bz - az, len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-9) return new double[] {0.0, 0.0};
        double fx = dx / len, fz = dz / len;
        double rx = -fz, rz = fx;
        double ox = px - ax, oz = pz - az;
        return new double[] {ox * fx + oz * fz, ox * rx + oz * rz};
    }

    /**
     * The Talon Rake's two strips along a-b: whether (px, pz) is in one, {@code gap} wide clear under the belly and each
     * strip {@code strip} wide beside it, over the pass's length.
     */
    public static boolean inRake(double px, double pz, double ax, double az, double bx, double bz, double gap, double strip) {
        double[] f = frame(px, pz, ax, az, bx, bz);
        double len = Math.hypot(bx - ax, bz - az);
        double side = Math.abs(f[1]);
        return f[0] >= 0.0 && f[0] <= len && side >= gap / 2.0 && side <= gap / 2.0 + strip;
    }

    /** A ring shrinking (or growing) from {@code from} to {@code to} over a telegraph: its radius at {@code progress} 0..1. */
    public static double ring(double from, double to, double progress) {
        double p = Math.max(0.0, Math.min(1.0, progress));
        return from + (to - from) * p;
    }

    /** The Breath Sweep's heading at tick {@code t} of {@code total}: from {@code start} across {@code arc} degrees. */
    public static double sweepAngle(double start, double arc, int t, int total) {
        return start + arc * Math.max(0.0, Math.min(1.0, total <= 0 ? 1.0 : t / (double) total));
    }

    /**
     * Whether (px, pz) is in a breath stream from (cx, cz) along {@code angle} degrees (0 = +z, 90 = -x, vanilla's yaw):
     * within {@code width / 2} of the ray, between {@code blind} (the clear cone under its chest) and {@code length} out.
     */
    public static boolean inStream(double px, double pz, double cx, double cz, double angle, double width, double length, double blind) {
        double a = Math.toRadians(angle);
        double fx = -Math.sin(a), fz = Math.cos(a);
        double ox = px - cx, oz = pz - cz;
        double along = ox * fx + oz * fz;
        if (along < blind || along > length) return false;
        double side = Math.abs(ox * -fz + oz * fx);
        return side <= width / 2.0;
    }

    /**
     * Whether (px, pz) is on one of {@code arms} spiral-breath arms turning about (cx, cz), the first at {@code angle}
     * degrees: within {@code width / 2} of an arm, between {@code clear} (the still centre under it) and {@code radius}.
     */
    public static boolean onArm(double px, double pz, double cx, double cz, double angle, int arms, double width, double clear, double radius) {
        if (arms <= 0) return false;
        double dist = Math.hypot(px - cx, pz - cz);
        if (dist < clear || dist > radius) return false;
        for (int i = 0; i < arms; i++)
            if (inStream(px, pz, cx, cz, angle + 360.0 * i / arms, width, radius, clear)) return true;
        return false;
    }

    /** Vanilla's yaw (degrees) facing from (ax, az) to (bx, bz). */
    public static double yaw(double ax, double az, double bx, double bz) {
        return Math.toDegrees(Math.atan2(-(bx - ax), bz - az));
    }

    /**
     * Where an Abyss Barrage's orbs fall: {@code n} spots, taking turns round the {@code targets} ({x, z} each), each
     * within {@code spread} of its target, the first on the target itself so standing still is never safe.
     */
    public static List<double[]> barrage(List<double[]> targets, int n, double spread, long seed) {
        List<double[]> out = new ArrayList<>();
        if (targets.isEmpty() || n <= 0) return out;
        SplittableRandom r = new SplittableRandom(seed);
        for (int i = 0; i < n; i++) {
            double[] t = targets.get(i % targets.size());
            if (i < targets.size()) {
                out.add(new double[] {t[0], t[1]});
                continue;
            }
            double a = r.nextDouble() * Math.PI * 2.0, d = Math.sqrt(r.nextDouble()) * spread;
            out.add(new double[] {t[0] + Math.cos(a) * d, t[1] + Math.sin(a) * d});
        }
        return out;
    }

    /** Push a Downdraft beat gives: all of {@code push}, or {@code crouchShare} of it to someone crouching. */
    public static double downdraftPush(double push, boolean crouching, double crouchShare) {
        return crouching ? push * Math.max(0.0, Math.min(1.0, crouchShare)) : push;
    }

    /** Whether Last Breath reaches someone: fewer than {@code coverBlocks} solid blocks lie between its head and them. */
    public static boolean exposed(int solidBetween, int coverBlocks) {
        return solidBetween < Math.max(1, coverBlocks);
    }

    /** Damage dealt with a scale (a wild dragon's {@code wildDamageScale}). */
    public static float scaled(double damage, double scale) {
        return (float) Math.max(0.0, damage * scale);
    }
}
