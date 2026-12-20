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

    /**
     * One far cloud mass: where it is from the domain's centre (x, z) and over the deck's base (y), its radius, how much
     * wider than tall, how high in the bank it sits (0 its dark foot .. 1 the lit top of the heap), its weight (0..1,
     * the band cross-fade and the rim), whether it is a heap (a lump on top of the bank) or the bank's foot, its flash
     * group (masses in one group light together) and a seed for its look.
     */
    public record Mass(double x, double y, double z, double r, double stretch, double rise, double weight, boolean heap, long group, long seed) {}

    /** 0..1: how much of the far wall a camera {@code camR} blocks from the domain's centre sees. */
    public static double presence(double camR, double radius, Params p) {
        double in = Math.max(1, p.inner());
        return smooth((camR - (radius - in)) / (in * 0.5));
    }

    /**
     * The masses between {@code near} and {@link Params#reach} blocks from a camera at ({@code camX}, {@code camZ}) from
     * the domain's centre, in a storm of {@code strength} (0..1). {@code rimFade}: the masses thin out over this many
     * blocks in from the rim, as the cells do.
     */
    public static List<Mass> masses(long seed, double camX, double camZ, double radius, double near, double strength, double rimFade, Params p) {
        List<Mass> out = new ArrayList<>();
        double st = clamp(strength), reach = p.reach(), s0 = Math.max(8, p.spacing());
        if (reach <= near || st <= 0) return out;
        // Bands: [near, 2 near), [2 near, 4 near) ...; band t's spacing is s0 * 2^t. Each band runs a fifth past its ends
        // and fades there, so moving across a band's edge cross-fades instead of popping.
        double lo = Math.max(16, near);
        for (int t = 0; lo < reach && t < 8; t++, lo *= 2) {
            double hi = Math.min(reach, lo * 2), s = s0 * (1 << t);
            double from = lo * (t == 0 ? 1 : 0.8), to = hi * (hi >= reach ? 1 : 1.2);
            int gx0 = (int) Math.floor((camX - to) / s), gx1 = (int) Math.floor((camX + to) / s);
            int gz0 = (int) Math.floor((camZ - to) / s), gz1 = (int) Math.floor((camZ + to) / s);
            for (int gx = gx0; gx <= gx1; gx++) {
                for (int gz = gz0; gz <= gz1; gz++) {
                    long id = BreathDeck.mix(BreathDeck.mix(seed, t), BreathDeck.mix(gx, gz));
                    double x = (gx + 0.5 + 0.8 * (BreathDeck.unit(id, 1) - 0.5)) * s, z = (gz + 0.5 + 0.8 * (BreathDeck.unit(id, 2) - 0.5)) * s;
                    double r = Math.hypot(x, z);
                    if (r > radius) continue;
                    double d = Math.hypot(x - camX, z - camZ);
                    if (d < from || d > to) continue;
                    double band = Math.min(t == 0 ? 1 : smooth((d - from) / (lo * 0.4)), hi >= reach ? smooth((reach - d) / (reach * 0.15)) : smooth((to - d) / (hi * 0.4)));
                    double rim = smooth((radius - r) / Math.max(1, rimFade));
                    // Calm air: fewer masses as well as lower ones.
                    if (BreathDeck.unit(id, 3) > 0.25 + 0.75 * st) continue;
                    double w = band * rim;
                    if (w < 0.02) continue;
                    // The bank heaps up toward the domain's heart: low at the rim, its full height a heapIn in.
                    // (Weak spots 2026-12-18: from 600 blocks out the old bank, a quarter of its height at the rim, read as a low ridge.)
                    double heap = p.height() * st * (0.5 + 0.5 * smooth((radius - r) / Math.max(1, p.heapIn())));
                    // A mass is wide and flat (a sprite as wide as its share of the grid, no taller than the deck), so a far
                    // band of big masses still lies on the deck rather than standing up as balls.
                    double footW = s * (0.62 + 0.3 * BreathDeck.unit(id, 4)), footH = Math.min(footW, (12 + 0.2 * heap) * (0.8 + 0.4 * BreathDeck.unit(id, 5)));
                    long group = BreathDeck.mix(seed ^ 0x57A11L, BreathDeck.mix(Math.floorDiv(gx, 2) >> Math.max(0, 2 - t), Math.floorDiv(gz, 2) >> Math.max(0, 2 - t)));
                    // The bank's foot sits a little under the deck's base: a heavy, dark underside.
                    out.add(new Mass(x, footH * 0.1, z, Math.sqrt(footW * footH), footW / footH, 0.0, w, false, group, id));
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
                            double sw = Math.max(hw * 0.95, sh * 0.8);
                            out.add(new Mass(x + ox, foot + sh * 0.9, z + oz, Math.sqrt(sw * sh), sw / sh,
                                    clamp(0.1 + 0.6 * (foot + sh) / Math.max(1, p.height() * 1.3)), w, true, group, BreathDeck.mix(id, q + 16)));
                        }
                        out.add(new Mass(x + ox, y, z + oz, Math.sqrt(hw * hh), hw / hh, clamp(0.1 + 0.9 * (y + hh) / Math.max(1, p.height() * 1.3)), w, true, group,
                                BreathDeck.mix(id, q)));
                    }
                }
            }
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
