package io.github.rowena151.endoverhaul.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * The far view of a domain's breath storm, pure (no Minecraft types): past the few hundred blocks where {@link BreathDeck}'s
 * cells are drawn one by one, the storm is a coarse field of big cloud masses on a world grid whose spacing doubles with
 * each band of distance (so a far mass covers as much of the sky as a near one does, and the count stays small). Seen
 * from the domain's edge or from outside it, the masses mass into a dark storm bank heaped higher toward the domain's
 * heart, lit now and then from inside in broad patches. Deep inside the domain (from below the deck or above it) the
 * wall is not drawn at all: there the cells fill the sky. The masses are fixed in the world (they do not drift), so a
 * slow camera sees them stand still, as a distant storm does.
 */
public final class StormWall {
    private StormWall() {}

    /**
     * The wall's numbers (config {@code domain.deckWall*}).
     *
     * @param inner   the wall shows once the camera is within this many blocks of the domain's rim (fading in over the
     *                outer half of it), and outside the domain
     * @param reach   farthest mass from the camera, blocks
     * @param spacing grid spacing of the nearest band of masses, blocks (each farther band doubles it)
     * @param height  how high the storm heaps over the deck at its heart in a full storm, blocks
     * @param heapIn  blocks in from the rim over which the heap rises to its full height
     */
    public record Params(double inner, double reach, double spacing, double height, double heapIn) {
        public static final Params DEFAULT = new Params(700, 3000, 28, 260, 450);
    }

    /** 0..1: how much of the far wall a camera {@code camR} blocks from the domain's centre sees. */
    public static double presence(double camR, double radius, Params p) {
        double in = Math.max(1, p.inner());
        return smooth((camR - (radius - in)) / (in * 0.5));
    }

    /** Bands of distance, each with its own masses; band {@code t}'s are {@link Params#spacing} times 2^t apart. */
    public static final int BANDS = 8;
    /** A band starts this many of its spacings from the eye and ends twice as far, so far masses look as big as near ones. */
    private static final double FROM = 6;

    /** 0..1: how much of band {@code t} shows {@code d} blocks from the eye: neighbouring bands cross-fade, and all of it fades in from {@code near} and out at the wall's reach. */
    public static double band(int t, double d, double near, Params p) {
        double from = FROM * spacing(t, p), to = from * 2;
        double in = t == 0 || from <= near ? 1 : smooth((d - from * 0.8) / (from * 0.4)), out = smooth((to * 1.2 - d) / (to * 0.4));
        return in * out * smooth((d - near) / (near * 0.5)) * smooth((p.reach() - d) / (p.reach() * 0.15));
    }

    /** 0..1: the storm thins out over {@code fade} blocks in from the domain's rim, as the deck's cells do. */
    public static double rim(double r, double radius, double fade) {
        return smooth((radius - r) / Math.max(1, fade));
    }

    /** How far from the eye band {@code t} ends, blocks. */
    public static double bandEnd(int t, Params p) {
        return Math.min(p.reach(), FROM * 2.4 * spacing(t, p));
    }

    public static double spacing(int t, Params p) {
        return Math.max(8, p.spacing()) * (1 << t);
    }

    /** Masses along a tile's side ({@link #tile}), grid points of its boxes for each, and how dense a mass is. */
    private static final int ACROSS = 4;
    /** Masses this many squares round a tile may still reach into it, or shade it. */
    private static final int ROUND = 6;
    private static final double POINTS = 2.5, SOLID = 0.8;

    /** Width of band {@code t}'s tiles, blocks. */
    public static double tileWidth(int t, Params p) {
        return ACROSS * spacing(t, p);
    }

    /**
     * The boxes of one square of band {@code t} ({@code tx}, {@code tz}: its place in the grid of {@link #tileWidth} from the domain's centre), in blocks from
     * the domain's centre and the deck's base: {@link CloudForm#build}'s, all of the wall's masses run into one bank. Fixed in the world, so it can be kept.
     */
    public static float[] tile(long seed, int t, int tx, int tz, double radius, double strength, Params p) {
        List<CloudForm.Body> bodies = new ArrayList<>();
        // Built in the units of a near cloud's finest boxes, so its billows and shade have the same proportions.
        double unit = spacing(t, p) / POINTS / CloudForm.STEP;
        for (int gx = tx * ACROSS - ROUND; gx < (tx + 1) * ACROSS + ROUND; gx++)
            for (int gz = tz * ACROSS - ROUND; gz < (tz + 1) * ACROSS + ROUND; gz++)
                for (CloudForm.Body m : masses(seed, t, gx, gz, radius, strength, p))
                    // (A soft body looks smaller than its reach, so it reaches a little farther than the mass it stands for.)
                    bodies.add(new CloudForm.Body(m.x() / unit, m.y() / unit, m.z() / unit, m.wide() * 1.3 / unit, m.tall() * 1.3 / unit, m.density()));
        int points = (int) (ACROSS * POINTS);
        float[] out = CloudForm.build(bodies, BreathDeck.mix(seed, t), CloudForm.STEP, new CloudForm.Tile(tx * points, tz * points, points));
        for (int o = 0; o < out.length; o += CloudForm.F) for (int q = 0; q < 5; q++) out[o + q] *= (float) unit;
        return out;
    }

    /** The flash group (masses in one group light together) of a spot in band {@code t}. */
    public static long group(long seed, int t, double x, double z, Params p) {
        double wide = 2 * spacing(Math.max(t, 2), p);
        return BreathDeck.mix(seed ^ 0x57A11L, BreathDeck.mix((long) Math.floor(x / wide), (long) Math.floor(z / wide)));
    }

    /** The masses of one square of band {@code t}'s grid in a storm of {@code strength} (0..1): the bank's foot and the heaps on it. */
    static List<CloudForm.Body> masses(long seed, int t, int gx, int gz, double radius, double strength, Params p) {
        List<CloudForm.Body> out = new ArrayList<>();
        double st = clamp(strength), s = spacing(t, p);
        if (st <= 0) return out;
        long id = BreathDeck.mix(BreathDeck.mix(seed, t), BreathDeck.mix(gx, gz));
        double x = (gx + 0.5 + 0.8 * (BreathDeck.unit(id, 1) - 0.5)) * s, z = (gz + 0.5 + 0.8 * (BreathDeck.unit(id, 2) - 0.5)) * s;
        double r = Math.hypot(x, z);
        // Calm air: fewer masses as well as lower ones.
        if (r > radius || BreathDeck.unit(id, 3) > 0.25 + 0.75 * st) return out;
        // The bank heaps up toward the domain's heart: low at the rim, its full height a heapIn in.
        // (Weak spots 2026-12-18: from 600 blocks out the old bank, a quarter of its height at the rim, read as a low ridge.)
        double heap = p.height() * st * (0.5 + 0.5 * smooth((radius - r) / Math.max(1, p.heapIn())));
        // A mass is wide and flat (as wide as its share of the grid, no taller than the deck), so a far
        // band of big masses still lies on the deck rather than standing up as balls.
        double footW = s * (0.62 + 0.3 * BreathDeck.unit(id, 4)), footH = Math.min(footW, (12 + 0.2 * heap) * (0.8 + 0.4 * BreathDeck.unit(id, 5)));
        // The bank's foot sits a little under the deck's base: a heavy, dark underside.
        out.add(new CloudForm.Body(x, footH * 0.1, z, footW, footH, SOLID));
        // Heaps on the bank (up to three, most in a full storm, few in calm air), some of them tall towers:
        // a broken, lumpy skyline rather than one smooth smear.
        int heaps = (BreathDeck.unit(id, 6) < 0.3 + 0.6 * st ? 1 : 0) + (BreathDeck.unit(id, 14) < 0.6 * st ? 1 : 0) + (BreathDeck.unit(id, 15) < 0.2 * st ? 1 : 0);
        for (int q = 0; q < heaps; q++) {
            int u = 20 + q * 8;
            double hu = BreathDeck.unit(id, u);
            // Mostly low heads, a few towers: a broken skyline, never a level palisade.
            double tall = heap * (0.2 + 0.8 * hu * hu) * (BreathDeck.unit(id, u + 1) < 0.3 * st ? 2.0 : 1.0);
            double hw = s * (0.32 + 0.25 * BreathDeck.unit(id, u + 2)), hh = Math.min(hw * 1.1, 10 + tall * 0.5);
            double ox = (BreathDeck.unit(id, u + 3) - 0.5) * s * 0.7, oz = (BreathDeck.unit(id, u + 4) - 0.5) * s * 0.7;
            double y = footH * 0.2 + tall * 0.7, foot = footH * 0.6;
            // A tall head stands on a stem down into the bank, never a puff floating over it.
            if (y - hh > foot + 4) {
                double sh = (y - hh - foot) * 0.5 + hh * 0.5;
                // As broad as the head (a heaped tower standing up out of the bank), never a thin column.
                double sw = Math.max(hw * 0.95, Math.min(sh * 0.8, s * 1.7));
                out.add(new CloudForm.Body(x + ox, foot + sh * 0.9, z + oz, sw, sh, SOLID));
            }
            out.add(new CloudForm.Body(x + ox, y, z + oz, hw, hh, SOLID));
        }
        return out;
    }

    /**
     * How bright a flash group's lightning is now (0..1): in a strong storm a patch of the bank lights from inside in
     * two or three quick pulses now and then ({@code chance} per two seconds per group in the strongest storm).
     */
    public static double flash(long group, double time, double strength, double chance) {
        return BreathDeck.flash(group, 0, time, strength, chance);
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double smooth(double v) {
        double t = clamp(v);
        return t * t * (3 - 2 * t);
    }
}
