package io.github.rowena151.endoverhaul.config;

import io.github.rowena151.endoverhaul.lattice.LatticeSky;
import io.github.rowena151.endoverhaul.lattice.MarkerMind;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Lattice shows the road (w5 B, docs/07): the standing wells a trip passes, a glimpse of what lies by its far end,
 * and turning aside to a passing well. In {@link EndOverhaulConfig}'s spec under {@code latticeSky}; kept in its own
 * class so the big config file only gains a few lines. Distances are End blocks.
 */
public final class LatticeSkyConfig {
    private LatticeSkyConfig() {}

    private static ModConfigSpec.DoubleValue WELL_RANGE, WELL_SCALE, WELL_BAND, STAR_RANGE, STAR_HEIGHT, STAR_SPREAD, STAR_SIZE, GLIMPSE_RANGE, DIVERT_CONE, DIVERT_RISE, DIVERT_CLEAR,
            MARKER_HEIGHT, MARKER_SIZE, MARKER_MIN, MARKER_MAX, MARKER_SEEN, MARKER_CONE, MARKER_SHARE, MARKER_GOING, MARKER_COMING, MARKER_EVERY, MARKER_STRAY;
    private static ModConfigSpec.IntValue MAX_STARS, MAX_KNOWN_STARS, MAX_WELLS, WELL_REFRESH, WELL_STARS_MIN, WELL_STARS_MAX, GLIMPSE_CHECKS, DIVERT_LOOK, DIVERT_GRACE, DIVERTS;

    /** Defines the keys; called inside the {@code latticeSky} section while the spec is built. */
    static void define(ModConfigSpec.Builder b) {
        MARKER_HEIGHT = b.comment("Height above the End's origin of what is above.").defineInRange("markerHeight", 6000.0, 1.0, 10000000.0);
        MARKER_SIZE = b.comment("Its size: angular radius is atan(markerSize / distance), so it grows as a ride nears the origin.")
                .defineInRange("markerSize", 5000.0, 1.0, 10000000.0);
        MARKER_MIN = b.comment("Its smallest angular radius, degrees.").defineInRange("markerMin", 4.0, 0.1, 60.0);
        MARKER_MAX = b.comment("Its largest angular radius, degrees.").defineInRange("markerMax", 40.0, 0.1, 60.0);
        MARKER_SEEN = b.comment("Seconds it can be looked at before it is gone.").defineInRange("markerSeenSeconds", 1.5, 0.0, 3600.0);
        MARKER_CONE = b.comment("Degrees from its middle that count as looking at it...").defineInRange("markerCone", 9.0, 0.0, 180.0);
        MARKER_SHARE = b.comment("...and this share of its own radius on top.").defineInRange("markerConeShare", 0.35, 0.0, 2.0);
        MARKER_GOING = b.comment("Seconds it takes to go.").defineInRange("markerGoSeconds", 0.7, 0.0, 60.0);
        MARKER_COMING = b.comment("Seconds it takes to be back once nobody looks.").defineInRange("markerComeSeconds", 0.9, 0.0, 60.0);
        MARKER_EVERY = b.comment("Seconds from one of its small movements to the next.").defineInRange("markerStrayEvery", 11.0, 0.5, 3600.0);
        MARKER_STRAY = b.comment("Seconds such a movement lasts (0: it never moves).").defineInRange("markerStraySeconds", 1.9, 0.0, 60.0);
        WELL_RANGE = b.comment("A traveller in the Lattice sees the standing First wells within this many End blocks of where they are, as small dim figures.")
                .defineInRange("wellRange", 1200.0, 0.0, 100000.0);
        MAX_WELLS = b.comment("Most passing wells shown at once (nearest first; 0: none). One view carries at most 64.").defineInRange("maxWells", 24, 0, 64);
        WELL_REFRESH = b.comment("Ticks between two looks for the wells a traveller passes.").defineInRange("wellRefreshTicks", 10, 1, 200);
        WELL_STARS_MIN = b.comment("Fewest stars in a passing well's figure.").defineInRange("wellStarsMin", 2, 1, 16);
        WELL_STARS_MAX = b.comment("Most stars in a passing well's figure.").defineInRange("wellStarsMax", 3, 1, 16);
        WELL_SCALE = b.comment("A passing well's figure is this share of the size the bound figure would have at the same distance.")
                .defineInRange("wellScale", 0.25, 0.01, 1.0);
        WELL_BAND = b.comment("Degrees above the horizon the nearest passing well stands at most (they rise as they near and sink behind).")
                .defineInRange("wellBand", 20.0, 0.0, 80.0);
        MAX_STARS = b.comment("Fixed Stars (docs/22) shown on every trip: the nearest this many to its way (0: only those the traveller has touched).")
                .defineInRange("maxStars", 6, 0, 32);
        STAR_RANGE = b.comment("End blocks from a trip's way within which an untouched Fixed Star shows.").defineInRange("starRange", 8192.0, 0.0, 65536.0);
        MAX_KNOWN_STARS = b.comment("Fixed Stars the traveller has touched, shown from any distance (nearest first).").defineInRange("maxKnownStars", 16, 0, 32);
        STAR_HEIGHT = b.comment("Degrees above the horizon the lowest Fixed Star stands (it rises over the bound figure where they would meet).")
                .defineInRange("starHeight", 24.0, 0.0, 80.0);
        STAR_SPREAD = b.comment("Degrees of height the Fixed Stars are spread over above that.").defineInRange("starSpread", 8.0, 0.0, 60.0);
        STAR_SIZE = b.comment("Reach of a Fixed Star's rays in the Lattice, degrees.").defineInRange("starSize", 3.0, 0.2, 15.0);
        GLIMPSE_RANGE = b.comment("End blocks round a trip's far end in which an End City, a Keeper's hold, a quarry or a living domain shows as a sign star.")
                .defineInRange("glimpseRange", 384.0, 0.0, 4096.0);
        GLIMPSE_CHECKS = b.comment("Most structure starts confirmed for one far end (nearest candidates first); a candidate not confirmed is never shown.")
                .defineInRange("glimpseChecks", 4, 0, 32);
        DIVERT_CONE = b.comment("Degrees from a passing well's figure or a Fixed Star the gaze must stay within to pick it.").defineInRange("divertCone", 6.0, 0.5, 45.0);
        DIVERT_LOOK = b.comment("Ticks the gaze must hold on a passing well or a Fixed Star before a jump turns the trip aside to it.").defineInRange("divertLookTicks", 10, 1, 200);
        DIVERT_GRACE = b.comment("Ticks a well looked at long enough stays picked after the gaze slips off it (passing wells sweep by fast).")
                .defineInRange("divertGraceTicks", 10, 0, 200);
        DIVERT_RISE = b.comment("Blocks a traveller must rise over their cell's floor for the server to count a jump.").defineInRange("divertRise", 0.4, 0.05, 1.0);
        DIVERTS = b.comment("Most times one trip can be turned aside to a passing well or a Fixed Star (0: never).")
                .defineInRange("divertsPerTrip", 2, 0, 16);
        DIVERT_CLEAR = b.comment("A well within this many End blocks of where the trip began, or of where it is bound, is never a divert.")
                .defineInRange("divertClear", 48.0, 0.0, 4096.0);
    }

    private static double safe(ModConfigSpec.DoubleValue v, double fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    private static int safe(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static double wellRange() { return safe(WELL_RANGE, 1200.0); }
    public static int maxWells() { return safe(MAX_WELLS, 24); }
    public static int maxStars() { return safe(MAX_STARS, 6); }
    public static int maxKnownStars() { return safe(MAX_KNOWN_STARS, 16); }
    public static double starRange() { return safe(STAR_RANGE, 8192.0); }
    /** How Fixed Stars stand in the Lattice's sky. */
    public static LatticeSky.StarLook starLook() {
        var d = LatticeSky.StarLook.DEFAULT;
        return new LatticeSky.StarLook(safe(STAR_HEIGHT, d.height()), safe(STAR_SPREAD, d.spread()), safe(STAR_SIZE, d.size()));
    }
    public static int wellRefreshTicks() { return safe(WELL_REFRESH, 10); }
    public static double glimpseRange() { return safe(GLIMPSE_RANGE, 384.0); }
    public static int glimpseChecks() { return safe(GLIMPSE_CHECKS, 4); }
    public static int divertLookTicks() { return safe(DIVERT_LOOK, 10); }
    public static int divertGraceTicks() { return safe(DIVERT_GRACE, 10); }
    public static double divertRise() { return safe(DIVERT_RISE, 0.4); }
    public static int divertsPerTrip() { return safe(DIVERTS, 2); }
    public static double divertClear() { return safe(DIVERT_CLEAR, 48.0); }

    public static double markerHeight() { return safe(MARKER_HEIGHT, LatticeSky.Params.DEFAULT.markerHeight()); }
    public static double markerSize() { return safe(MARKER_SIZE, LatticeSky.Params.DEFAULT.markerSize()); }
    public static double markerMin() { return safe(MARKER_MIN, LatticeSky.Params.DEFAULT.markerMin()); }
    public static double markerMax() { return safe(MARKER_MAX, LatticeSky.Params.DEFAULT.markerMax()); }

    /** What the marker does about the one who looks. */
    public static MarkerMind.Rules markerMind() {
        var d = MarkerMind.Rules.DEFAULT;
        return new MarkerMind.Rules(safe(MARKER_SEEN, d.seen()), safe(MARKER_CONE, d.cone()), safe(MARKER_SHARE, d.share()), safe(MARKER_GOING, d.going()),
                safe(MARKER_COMING, d.coming()), safe(MARKER_EVERY, d.every()), safe(MARKER_STRAY, d.stray()));
    }

    /** How passing wells look and the cone that picks one. */
    public static LatticeSky.WellLook wellLook() {
        var d = LatticeSky.WellLook.DEFAULT;
        int lo = safe(WELL_STARS_MIN, d.minStars());
        return new LatticeSky.WellLook(safe(WELL_SCALE, d.scale()), lo, Math.max(lo, safe(WELL_STARS_MAX, d.maxStars())), safe(WELL_BAND, d.band()),
                wellRange(), safe(DIVERT_CONE, d.cone()));
    }
}
