package io.github.rowena151.endoverhaul.travel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.lattice.LatticeNav;

/**
 * A player's trip through the Lattice, saved with the player so a logout or restart resumes it. {@code guided}: a trip
 * the First's liquid carries (a Sealed First Liquid drunk in the End), steered to End ({@code targetX}, {@code targetZ})
 * whatever the gaze, arriving on the island surface there; its entry is where it was drunk. {@code flown}: ticks the
 * traveller has spent in the Lattice on it, {@code total}: ticks its flight lasts (0 until the first tick sets it).
 */
public record LatticeTrip(boolean active, double x, double z, double dirX, double dirZ, double speed, boolean leftEntry, int entryX, int entryZ, int slot,
        boolean guided, int targetX, int targetZ, int flown, int total, Leg leg) {
    public static final LatticeTrip NONE = new LatticeTrip(false, 0, 0, 0, 0, 0, false, 0, 0, 0, false, 0, 0, 0, 0);

    /**
     * The leg being flown, once a trip was turned aside to a passing well (w5 B): it starts at virtual ({@code fromX},
     * {@code fromZ}) at flown tick {@code at}, with no hold; {@code diverts} counts the turns (0: the first leg, from
     * the entry after the hold).
     */
    public record Leg(double fromX, double fromZ, int at, int diverts) {
        public static final Leg NONE = new Leg(0, 0, 0, 0);
        public static final Codec<Leg> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.DOUBLE.fieldOf("fromX").forGetter(Leg::fromX),
                Codec.DOUBLE.fieldOf("fromZ").forGetter(Leg::fromZ),
                Codec.INT.fieldOf("at").forGetter(Leg::at),
                Codec.INT.fieldOf("diverts").forGetter(Leg::diverts)).apply(i, Leg::new));
    }

    public LatticeTrip(boolean active, double x, double z, double dirX, double dirZ, double speed, boolean leftEntry, int entryX, int entryZ, int slot,
            boolean guided, int targetX, int targetZ, int flown, int total) {
        this(active, x, z, dirX, dirZ, speed, leftEntry, entryX, entryZ, slot, guided, targetX, targetZ, flown, total, Leg.NONE);
    }

    public LatticeTrip(boolean active, double x, double z, double dirX, double dirZ, double speed, boolean leftEntry, int entryX, int entryZ, int slot) {
        this(active, x, z, dirX, dirZ, speed, leftEntry, entryX, entryZ, slot, false, 0, 0, 0, 0);
    }

    public static final Codec<LatticeTrip> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.fieldOf("active").forGetter(LatticeTrip::active),
            Codec.DOUBLE.fieldOf("x").forGetter(LatticeTrip::x),
            Codec.DOUBLE.fieldOf("z").forGetter(LatticeTrip::z),
            Codec.DOUBLE.fieldOf("dirX").forGetter(LatticeTrip::dirX),
            Codec.DOUBLE.fieldOf("dirZ").forGetter(LatticeTrip::dirZ),
            Codec.DOUBLE.fieldOf("speed").forGetter(LatticeTrip::speed),
            Codec.BOOL.fieldOf("leftEntry").forGetter(LatticeTrip::leftEntry),
            Codec.INT.fieldOf("entryX").forGetter(LatticeTrip::entryX),
            Codec.INT.fieldOf("entryZ").forGetter(LatticeTrip::entryZ),
            Codec.INT.optionalFieldOf("slot", 0).forGetter(LatticeTrip::slot),
            Codec.BOOL.optionalFieldOf("guided", false).forGetter(LatticeTrip::guided),
            Codec.INT.optionalFieldOf("targetX", 0).forGetter(LatticeTrip::targetX),
            Codec.INT.optionalFieldOf("targetZ", 0).forGetter(LatticeTrip::targetZ),
            Codec.INT.optionalFieldOf("flown", 0).forGetter(LatticeTrip::flown),
            Codec.INT.optionalFieldOf("total", 0).forGetter(LatticeTrip::total),
            Leg.CODEC.optionalFieldOf("leg", Leg.NONE).forGetter(LatticeTrip::leg)).apply(i, LatticeTrip::new));

    public LatticeNav.State nav() {
        return new LatticeNav.State(x, z, dirX, dirZ, speed, leftEntry, entryX, entryZ);
    }

    /** The trip at nav state {@code s}, parked in cell {@code slot}. */
    public static LatticeTrip of(LatticeNav.State s, int slot) {
        return new LatticeTrip(true, s.x(), s.z(), s.dirX(), s.dirZ(), s.speed(), s.leftEntry(), s.entryX(), s.entryZ(), slot);
    }

    /** A guided trip at nav state {@code s}, parked in cell {@code slot}, bound for End (tx, tz). */
    public static LatticeTrip guided(LatticeNav.State s, int slot, int tx, int tz) {
        return new LatticeTrip(true, s.x(), s.z(), s.dirX(), s.dirZ(), s.speed(), s.leftEntry(), s.entryX(), s.entryZ(), slot, true, tx, tz, 0, 0);
    }

    /**
     * This trip moved on to {@code s} after {@code flown} ticks of a flight {@code total} ticks long (holding still
     * first included), keeping its cell and guidance.
     */
    public LatticeTrip next(LatticeNav.State s, int flown, int total) {
        return new LatticeTrip(true, s.x(), s.z(), s.dirX(), s.dirZ(), s.speed(), s.leftEntry(), s.entryX(), s.entryZ(), slot, guided, targetX, targetZ, flown, total, leg);
    }

    /** This trip, at {@code s} after {@code flown} ticks, turned aside to (tx, tz): a new leg of {@code total} ticks from where it is. */
    public LatticeTrip diverted(LatticeNav.State s, int tx, int tz, int flown, int total) {
        return new LatticeTrip(true, s.x(), s.z(), s.dirX(), s.dirZ(), 0, s.leftEntry(), s.entryX(), s.entryZ(), slot, guided, tx, tz, flown, total,
                new Leg(s.x(), s.z(), flown, leg.diverts() + 1));
    }

    /** Times this trip was turned aside to a passing well. */
    public int diverts() {
        return leg.diverts();
    }
}
