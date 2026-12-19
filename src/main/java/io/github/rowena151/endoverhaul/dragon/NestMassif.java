package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.ground.GroundMath;

/**
 * The flanks of the dragon's nest hill as a massif (weak spots 2026-12-18, ticket "nest": "it still reads as a cone
 * from the ground"): not one slope turned round the hollow but a lump of rock whose outline changes as you walk round
 * it. Its footprint is stretched along a long axis and lobed by a slow angular noise; one side breaks off as a cliff
 * while the opposite side runs out as a long gentle skirt; a sub-peak stands off the hollow higher than the nest's own
 * rim, with lower shoulders further down; buttress spurs run down the flanks with gullies cut between them; and a few
 * broken shelves of ledges and risers step out of some sectors only (never all round, which read as a ziggurat).
 *
 * <p>All of it is a height field over the column's offset from the perch: pure (no Minecraft types), deterministic per
 * key and immutable once laid out, so any world-gen thread may ask it.
 */
public final class NestMassif {
    private NestMassif() {}

    /** The bearing (radians, {@code atan2(z, x)}) of north, where the breach and the scree spur run down to the Spire. */
    public static final double NORTH = -Math.PI / 2;

    /**
     * The massif's numbers (config {@code eyrie.massif*}).
     *
     * @param stretch          how much longer the footprint runs along its long axis than across it (0: round)
     * @param lobes            strength of the slow angular noise that lobes the footprint
     * @param gentleSlope      blocks down per block out down the gentle skirt
     * @param flankSlope       blocks down per block out on the rest of the flanks
     * @param cliffSlope       blocks down per block out on the cliff side
     * @param cliffWidth       half-width (radians) of the arc that breaks off as a cliff
     * @param skirtWidth       half-width (radians) of the gentle skirt's tongue
     * @param skirtSkew        how far (radians) the skirt swings off straight across from the cliff, one way or the other
     * @param peakHeight       how far the sub-peak's top stands over the hill's top (give or take a third)
     * @param peakDistance     blocks from the perch to the sub-peak (give or take a fifth)
     * @param peakSlope        blocks down per block away from the sub-peak
     * @param shoulders        how many lower shoulders stand out of the flanks
     * @param shoulderDrop     how far below the hill's top a shoulder's flat top lies (give or take a third)
     * @param shoulderDistance blocks from the perch to a shoulder (give or take a fifth)
     * @param buttresses       how many buttress spurs run down the flanks
     * @param buttressHeight   how far a buttress stands proud of the slope
     * @param buttressWidth    half-width of a buttress in blocks
     * @param gullies          how many gullies are cut down the flanks
     * @param gullyDepth       how deep a gully is cut (from the crown down, so the hill's top edge is notched)
     * @param tilt             how far the whole flank is raised on the sub-peak's side and lowered across from it
     * @param shelfShare       share of the hill round (0..1) whose flank breaks into shelves of ledges and risers
     * @param breachHalfWidth  half-width (radians) round north kept free of peaks, shoulders, buttresses and the cliff
     * @param shelfStep        blocks of rise between a shelf's ledges
     * @param relief           what breaks the flanks' planes, ridges and shelves (ticket "nest2", see {@link Relief})
     */
    public record Params(double stretch, double lobes, double gentleSlope, double flankSlope, double cliffSlope, double cliffWidth,
            double skirtWidth, double skirtSkew, double peakHeight,
            double peakDistance, double peakSlope, int shoulders, double shoulderDrop, double shoulderDistance, int buttresses,
            double buttressHeight, double buttressWidth, int gullies, double gullyDepth, double tilt, double shelfShare, double breachHalfWidth, double shelfStep,
            Relief relief) {
        public static final Params DEFAULT = new Params(0.28, 0.16, 0.6, 1.1, 2.6, 0.75, 1.0, 0.6, 9.0, 17.0, 1.3, 2, 4.0, 22.0, 6, 3.5, 3.0, 5, 4.0, 3.0,
                0.35, 0.7, 3, Relief.DEFAULT);
    }

    /**
     * What keeps the massif from reading as a lopsided pyramid (weak spots 2026-12-18, ticket "nest2": "from one or two
     * bearings a hill still reads as a pyramid, straight planar faces meeting at ridges, and the shelves read as stripes
     * from the gentle side"). Config {@code eyrie.massif*}.
     *
     * @param warp            blocks the whole massif is pushed about by a slow noise, so its ridges and spurs wander
     * @param warpScale       grid (blocks) of that noise
     * @param curve           blocks each bearing's slope swells out or sinks in part way down (a rounded brow, or a
     *                        hollow under a steep top), round the hill; the knobs' flanks bend with it
     * @param curveDepth      blocks below the hill's top over which the slope bends (the hill's foot stays put)
     * @param undulation      blocks of rise and fall a mid-frequency noise lays over the flanks, so no face is a plane
     * @param undulationScale grid (blocks) of that noise (a second octave at a third of it)
     * @param knolls          lower knolls standing out of the flank across the hill from the sub-peak
     * @param knollDrop       how far below the hill's top a knoll's crown lies (give or take a third)
     * @param knollDistance   blocks from the perch to a knoll (give or take a fifth)
     * @param ledgeWander     blocks a shelf's ledge wanders up and down along its length (so the ledges are never level stripes)
     * @param ledgeBreak      share (0..1) of each ledge that has crumbled away, each ledge in its own places
     * @param bench           blocks of drop a bench part way down the sub-peak, shoulders and knolls holds back, at its
     *                        own height on each side, so no edge runs straight from crown to foot
     * @param knobReach       blocks past its crown's flat out to which a sub-peak, shoulder or knoll keeps its own slope;
     *                        past that its fall eases to under half of it for as far again (a sloping bench), then
     *                        drops on down steeper (0: one slope all the way down)
     * @param horn            how far below the sub-peak's top a second horn beside it stands (give or take two fifths; 0: none)
     */
    public record Relief(double warp, double warpScale, double curve, double curveDepth, double undulation, double undulationScale, int knolls,
            double knollDrop, double knollDistance, double ledgeWander, double ledgeBreak, double bench, double horn, double knobReach) {
        public static final Relief DEFAULT = new Relief(4.0, 14, 3.5, 16, 1.8, 9, 1, 3.5, 22.0, 1.6, 0.45, 4.0, 2.5, 5.0);
        /** None of it: the massif as ticket "nest" left it. */
        public static final Relief NONE = new Relief(0, 14, 0, 16, 0, 9, 0, 5.0, 26.0, 0, 0, 0, 0, 0);
    }

    /** A knob standing out of the flank: its centre, its top's height over the hill's top, and its flat top's radius. */
    record Knob(double x, double z, double bearing, double top, double flat) {}

    /** A ridge or groove running down the flank from the lip: its bearing, its bend per block out, and its length. */
    record Rib(double bearing, double bend, double length) {}

    /**
     * One nest's massif, laid out once from its key.
     *
     * @param axis   the footprint's long axis (roughly through the cliff and the skirt)
     * @param cliff  the bearing of the cliff side
     * @param skirt  the bearing of the gentle skirt (roughly across from the cliff, swung to one side)
     * @param knolls lower knolls across the hill from the sub-peak
     * @param curvePhase phases of the slow noise round the hill that swells or hollows each bearing's slope
     * @param horn   a second, lower horn beside the sub-peak along its crest
     */
    public record Layout(long key, Params p, double axis, double cliff, double skirt, double[] phase, Knob peak, Knob[] shoulders, Rib[] buttresses,
            Rib[] gullies, Knob[] knolls, double[] curvePhase, Knob horn) {}

    /** Lays out the massif of the nest with key {@code key}. */
    public static Layout layout(long key, Params p) {
        double cliff = bearing(key, 2, p.breachHalfWidth() + p.cliffWidth());
        // The long axis runs roughly from the cliff to the skirt, so the gentle side is the long tail (a cuesta).
        double axis = cliff + (unit(key, 1) - 0.5) * 1.0;
        double[] phase = {unit(key, 3) * Math.PI * 2, unit(key, 4) * Math.PI * 2, unit(key, 5) * Math.PI * 2};
        // The sub-peak: at one end of the cliff, crowning it without filling it in; never in the breach.
        double off = 0.45 + 0.5 * unit(key, 6), pb = cliff + (unit(key, 9) < 0.5 ? off : -off);
        if (angle(pb, NORTH) < p.breachHalfWidth() + 0.25) pb = cliff + (pb > cliff ? -off : off);
        double pd = p.peakDistance() * (0.8 + 0.4 * unit(key, 7)), ph = p.peakHeight() * (0.67 + 0.66 * unit(key, 8));
        Knob peak = new Knob(Math.cos(pb) * pd, Math.sin(pb) * pd, pb, ph, 1.5 + unit(key, 10) + (p.relief().horn() > 0 ? 1 : 0));
        // The shoulders: out to the sides of the long axis (one each side, then round again), each its own height, so
        // the hill's outline seen along the axis is lopsided and seen across it has humps.
        int ns = Math.max(0, p.shoulders());
        Knob[] sh = new Knob[ns];
        for (int i = 0; i < ns; i++) {
            double b = cliff + Math.PI / 2 * (i % 2 == 0 ? 1 : -1) * (1 + (i / 2) * 0.5) + (unit(key, 20 + i) - 0.5) * 0.9;
            if (angle(b, NORTH) < p.breachHalfWidth() + 0.3) b += (Math.IEEEremainder(b - NORTH, Math.PI * 2) >= 0 ? 1 : -1) * (p.breachHalfWidth() + 0.3);
            // Never over the cliff: a shoulder there would only fill it in.
            if (angle(b, cliff) < p.cliffWidth() + 0.3) b = cliff + (Math.IEEEremainder(b - cliff, Math.PI * 2) >= 0 ? 1 : -1) * (p.cliffWidth() + 0.3);
            if (angle(b, NORTH) < p.breachHalfWidth()) b = cliff + Math.PI;
            double d = p.shoulderDistance() * (0.8 + 0.4 * unit(key, 30 + i));
            sh[i] = new Knob(Math.cos(b) * d, Math.sin(b) * d, b, -p.shoulderDrop() * (0.4 + 1.2 * unit(key, 40 + i)), 2 + unit(key, 50 + i) * 2);
        }
        Rib[] bu = ribs(key, 100, Math.max(0, p.buttresses()), p.breachHalfWidth(), 14, 14);
        Rib[] gu = ribs(key, 200, Math.max(0, p.gullies()), p.breachHalfWidth() * 0.6, 10, 12);
        double skirt = cliff + Math.PI + (unit(key, 11) < 0.5 ? 1 : -1) * p.skirtSkew() * (0.6 + 0.4 * unit(key, 12));
        // The knolls: across the hill from the sub-peak, so the outline has a second, lower hump on the far side; never in
        // the breach or over the cliff. Rounded, not peaked: a knoll reads as an outcrop of the hill, not another horn.
        Relief rf = p.relief();
        int nk = Math.max(0, rf.knolls());
        Knob[] kn = new Knob[nk];
        for (int i = 0; i < nk; i++) {
            double b = pb + Math.PI + (unit(key, 60 + i) - 0.5) * 1.2 + (i == 0 ? 0 : (i % 2 == 1 ? 1 : -1) * 0.9);
            if (angle(b, NORTH) < p.breachHalfWidth() + 0.3) b += (Math.IEEEremainder(b - NORTH, Math.PI * 2) >= 0 ? 1 : -1) * (p.breachHalfWidth() + 0.3);
            if (angle(b, cliff) < p.cliffWidth() + 0.3) b = cliff + (Math.IEEEremainder(b - cliff, Math.PI * 2) >= 0 ? 1 : -1) * (p.cliffWidth() + 0.3);
            if (angle(b, NORTH) < p.breachHalfWidth()) b = cliff + Math.PI;
            double d = rf.knollDistance() * (0.8 + 0.4 * unit(key, 70 + i));
            kn[i] = new Knob(Math.cos(b) * d, Math.sin(b) * d, b, -rf.knollDrop() * (0.67 + 0.66 * unit(key, 80 + i)), 2.5 + unit(key, 90 + i) * 2);
        }
        double[] cp = {unit(key, 13) * Math.PI * 2, unit(key, 14) * Math.PI * 2, unit(key, 15) * Math.PI * 2};
        // A second, lower horn beside the sub-peak along its crest, so its top is a ragged ridge and never one apex.
        double hs = (unit(key, 16) < 0.5 ? 1 : -1) * (5 + 4 * unit(key, 17)), hd = rf.horn() * (0.6 + 0.8 * unit(key, 18));
        // On the side of the sub-peak away from the breach, so the way up stays clear.
        if (angle(Math.atan2(peak.z() + Math.cos(pb) * hs, peak.x() - Math.sin(pb) * hs), NORTH) < angle(pb, NORTH)) hs = -hs;
        Knob horn = new Knob(peak.x() - Math.sin(pb) * hs, peak.z() + Math.cos(pb) * hs, pb + 0.6 * Math.signum(hs), ph - hd, 1 + unit(key, 19));
        return new Layout(key, p, axis, cliff, skirt, phase, peak, sh, bu, gu, kn, cp, horn);
    }

    private static Rib[] ribs(long key, int salt, int n, double breach, double len, double lenSpread) {
        Rib[] r = new Rib[n];
        double start = unit(key, salt) * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            double b = start + (i + 0.35 + 0.3 * unit(key, salt + 1 + i)) * Math.PI * 2 / Math.max(1, n);
            if (angle(b, NORTH) < breach) b += (Math.IEEEremainder(b - NORTH, Math.PI * 2) >= 0 ? 1 : -1) * breach;
            r[i] = new Rib(b, (unit(key, salt + 20 + i) - 0.5) * 0.03, len + unit(key, salt + 40 + i) * lenSpread);
        }
        return r;
    }

    /**
     * The flank's height (blocks, relative to the hill's top; negative below it) at offset (x, z) from the perch, where
     * {@code out} is how far past the lip's foot the column lies (0 at the lip, in blocks of the hill's own outline).
     * Past {@code reach} blocks from the perch the flank falls away three blocks per block (steepening to that from six
     * blocks inside it), so the hill always ends.
     */
    public static double height(Layout m, double x, double z, double out, double reach) {
        Params p = m.p();
        Relief rf = p.relief();
        double d0 = Math.hypot(x, z);
        // The whole massif is pushed about by a slow noise (fading in below the lip, so the rim stays put): its spurs,
        // ridges, knobs and the seams where they meet wander instead of running dead straight down the flank.
        double warp = rf.warp() * smooth(out / 4.0);
        if (warp > 0) {
            int ws = (int) Math.max(2, Math.round(rf.warpScale()));
            double wx = x + warp * noise(m, 500, x, z, ws), wz = z + warp * noise(m, 501, x, z, ws);
            out += Math.hypot(wx, wz) - d0;
            x = wx;
            z = wz;
        }
        double a = Math.atan2(z, x), d = Math.hypot(x, z);
        // The footprint: stretched along its axis and lobed by a slow noise round the hill.
        double stretch = Math.max(0.4, 1 + p.stretch() * Math.cos(2 * (a - m.axis())) + p.lobes() * ring(m, a));
        double eff = Math.max(0, out) / stretch;
        // The cliff side drops off sheer, the rest runs out as a crowned skirt (steep under the lip, then long and low).
        double cliff = cliff(m, a);
        // A long gentle tongue of skirt to one side, ordinary flanks elsewhere: the outline is lopsided from every side.
        double tongue = smooth((p.skirtWidth() - angle(a, m.skirt())) / 0.6 + 0.5);
        double slope = (p.flankSlope() + (p.gentleSlope() - p.flankSlope()) * tongue) * (1 + 1.8 * p.lobes() * ring(m, a + 1.7));
        // Never straight down a bearing: part way down the drop swells into a rounded brow here and sinks into a hollow
        // there, round the hill; the rim and the foot stay where the straight slope put them.
        double gentle = swell(m, a, slope * (Math.min(eff, 3) * 1.6 + Math.max(0, eff - 3)));
        double h = -(gentle + (p.cliffSlope() * Math.max(0, out) - gentle) * cliff);
        // The sub-peak and the shoulders: knobs that stand out of the slope, each its own height and outline.
        // Over the cliff the knobs break off as sheer as the cliff itself.
        double sheer = p.cliffSlope() * cliff;
        if (p.peakHeight() > 0) {
            h = Math.max(h, knob(m, m.peak(), x, z, Math.max(p.peakSlope(), sheer), 1, 1.2, cliff));
            if (rf.horn() > 0) h = Math.max(h, knob(m, m.horn(), x, z, Math.max(p.peakSlope() * 1.2, sheer), 30, 0.9, cliff));
        }
        for (int i = 0; i < m.shoulders().length; i++) h = Math.max(h, knob(m, m.shoulders()[i], x, z, Math.max(slope * 2.2, sheer), 7 + i, 1.3, cliff));
        for (int i = 0; i < m.knolls().length; i++) h = Math.max(h, knob(m, m.knolls()[i], x, z, Math.max(slope * 1.8, sheer), 20 + i, 1.5, cliff));
        // Buttresses stand proud down the flank; gullies cut down between them.
        // The whole mass leans: higher on the sub-peak's side, lower across from it, so its top is never level.
        if (p.peakHeight() > 0) h += p.tilt() * Math.cos(a - m.peak().bearing()) * smooth(out / 4.0);
        double ramp = smooth(out / 3.0);
        for (int i = 0; i < m.buttresses().length; i++) {
            Rib r = m.buttresses()[i];
            double across = d * angle(a, r.bearing() + r.bend() * out);
            double w = p.buttressWidth() * (0.8 + 0.4 * noise(m, 300 + i, x, z, 5));
            h += p.buttressHeight() * smooth(1.4 * (1 - across / w)) * ramp * smooth((r.length() - out) / 5.0 + 1);
        }
        for (int i = 0; i < m.gullies().length; i++) {
            Rib r = m.gullies()[i];
            double across = d * angle(a, r.bearing() + r.bend() * out);
            h -= p.gullyDepth() * smooth(1.3 * (1 - across / 2.2)) * smooth(out / 1.5 + 0.4) * smooth((r.length() - out) / 4.0 + 1);
        }
        // Mid-frequency swells and hollows over the whole flank (two octaves), so no stretch of it is a plane.
        if (rf.undulation() > 0) {
            int us = (int) Math.max(2, Math.round(rf.undulationScale()));
            h += rf.undulation() * (1.6 * noise(m, 512, x, z, us * 2) + 0.75 * noise(m, 510, x, z, us) + 0.45 * noise(m, 511, x, z, Math.max(2, us / 3))) * ramp;
        }
        return Math.min(shelves(m, a, x, z, h), maxHeight(p)) - edge(d0 - reach);
    }

    /**
     * How far the flank is pulled down {@code past} blocks past the hill's reach: from six blocks inside it the fall
     * steepens smoothly to three blocks per block, so wherever the massif still stands high at its reach it rounds off
     * into a steep edge instead of breaking off as a cut wall.
     */
    static double edge(double past) {
        double e = past + 6;
        return e <= 0 ? 0 : e <= 6 ? e * e / 4 : 9 + 3 * (e - 6);
    }

    /**
     * A straight drop of {@code drop} blocks toward bearing {@code a} made a curve: part way down it swells out (a
     * rounded brow) or sinks in (a hollow under a steep top), and lower down it bends the other way or the same, each
     * bearing its own; at the top and at {@code curveDepth} it meets the straight drop again, so the rim and the foot
     * stay put.
     */
    static double swell(Layout m, double a, double drop) {
        Relief rf = m.p().relief();
        if (rf.curve() <= 0 || rf.curveDepth() <= 0 || drop <= 0) return drop;
        double t = Math.min(1, drop / rf.curveDepth());
        double[] ph = m.curvePhase();
        double c1 = Math.sin(a + ph[0]) * 0.6 + Math.sin(2 * a + ph[1]) * 0.4, c2 = Math.sin(3 * a + ph[2]) * 0.7 + Math.sin(a - ph[1]) * 0.3;
        // Never above the rim: a deep hollow just under it (a big curve over a short depth) would otherwise raise a bank
        // round the lip higher than the hill's top.
        return Math.max(0, drop + rf.curve() * (c1 * Math.sin(Math.PI * t) + 0.5 * c2 * Math.sin(2 * Math.PI * t)));
    }

    /**
     * A drop of {@code drop} blocks bent by exponent {@code g} over its first {@code depth} blocks: there a convex bend
     * ({@code g > 1}) drops less and a concave one more; at {@code depth} both meet the straight drop again and run on
     * straight below it, so the foot never moves.
     */
    static double bend(double drop, double depth, double g) {
        if (drop <= 0 || depth <= 0 || g == 1 || drop >= depth) return drop;
        return depth * Math.pow(drop / depth, g);
    }

    /**
     * The highest the flank ever stands over the hill's top: the tallest sub-peak, its tilt and a buttress on it.
     * Where buttresses crowd together they could stack higher; the height field is capped here so callers can size
     * their boxes from the config alone.
     */
    public static double maxHeight(Params p) {
        return Math.max(0, p.peakHeight()) * 1.33 + Math.max(0, p.tilt()) + Math.max(0, p.buttressHeight()) + Math.max(0, p.relief().undulation()) * 2.8;
    }

    /** How much (0..1) the flank toward bearing {@code a} is the cliff side. */
    public static double cliff(Layout m, double a) {
        return smooth((m.p().cliffWidth() - angle(a, m.cliff())) / 0.35);
    }

    /**
     * Height {@code h} broken into shelves of ledges and short risers ({@code shelfStep} blocks apart) in a few
     * sectors only: the rest of the hill keeps its smooth slope, so the steps never ring it like a ziggurat. Each ledge
     * wanders up and down along its length and has crumbled away in its own places, and the ledges stand unevenly far
     * apart, so from the gentle side they read as broken rock benches, never as level stripes (ticket "nest2").
     */
    static double shelves(Layout m, double a, double x, double z, double h) {
        if (h >= 0 || m.p().shelfShare() <= 0) return h;
        Relief rf = m.p().relief();
        double sector = smooth((ring(m, a * 1 + 2.9) * 0.5 + 0.5 - (1 - m.p().shelfShare())) * 5);
        sector *= smooth(noise(m, 400, x, z, 7) * 2 + 1.2); // broken: here and there a shelf crumbles away
        if (sector <= 0) return h;
        double step = Math.max(1, m.p().shelfStep());
        // The ledges' levels wander along the flank, so a ledge climbs and dips as it runs round.
        // (Never above the top: a ledge that wanders up past it would stand a step proud of the rim.)
        double hw = Math.min(0, h + rf.ledgeWander() * noise(m, 420, x, z, 11));
        double k = -hw / step;
        int i = (int) Math.floor(k);
        // Each ledge its own: a riser of its own steepness, and broken off where its own noise says.
        double f = k - i, sharp = 2 + 2 * unit(m.key(), 460 + Math.floorMod(i, 32));
        double stepped = -(i + Math.pow(f, sharp)) * step;
        if (rf.ledgeBreak() > 0) sector *= smooth((noise(m, 430 + Math.floorMod(i, 32) * 7, x, z, 6) * 0.5 + 0.5 - rf.ledgeBreak()) * 4 + 0.5);
        return h + (stepped - hw) * sector;
    }

    private static double knob(Layout m, Knob k, double x, double z, double slope, int salt, double round, double cliff) {
        // In the knob's own frame: a crest drawn out across its bearing (a ridge seen side-on, a horn end-on), joined to
        // the hill behind it; its top ragged.
        double dx = x - k.x(), dz = z - k.z(), c = Math.cos(k.bearing()), s = Math.sin(k.bearing());
        double along = dx * c + dz * s, across = -dx * s + dz * c;
        double r = Math.hypot(along / (along < 0 ? 1.8 : 1.0), across / 1.9) + 1.5 * noise(m, salt, x, z, 4) + 0.8 * noise(m, salt + 50, x, z, 2);
        // Never a cone: its flanks bend (rounded over a steep foot, or steep under a horn and spreading below), each side
        // its own way, so the ridges where it meets the hill curve instead of running as straight seams.
        // Past its reach the knob's fall eases into a sloping bench as wide again, then drops on down steeper: a crag
        // over a shoulder over a steep foot, never a cone whose straight sides run all the way down to the foot.
        double rr = Math.max(0, r - k.flat()), reach = m.p().relief().knobReach();
        // Over the cliff it breaks off sheer all the way down instead.
        double ease = 0.45 + 0.55 * cliff;
        double fall = slope * (reach > 0 && rr > reach ? reach + ease * Math.min(rr - reach, reach) + (1.7 - 0.7 * cliff) * Math.max(0, rr - 2 * reach) : rr);
        double side = Math.atan2(across, along);
        double g = round * (1 + m.p().relief().curve() * 0.1 * Math.sin(2 * side + k.bearing() * 3 + salt));
        // A bench part way down where the fall stops for a few blocks and then catches up again below, at its own height
        // on each side of the knob, so the line from its crown to its foot is broken (never one straight edge, never a
        // ring of steps either), and the knob's foot stays where it was.
        double bench = m.p().relief().bench() * (1 - cliff), b0 = bench * (0.8 + 0.9 * (0.5 + 0.5 * Math.sin(side + salt * 1.3 + k.bearing())));
        double drop = bend(fall, m.p().relief().curveDepth() / 2, g);
        if (bench > 0) drop -= bench * (smooth((drop - b0) / bench) - smooth((drop - b0) / bench - 2));
        return k.top() - drop;
    }

    /** A slow noise round the hill in [-1, 1]: three harmonics with this nest's own phases. */
    static double ring(Layout m, double a) {
        double[] ph = m.phase();
        return (Math.sin(a + ph[0]) * 0.55 + Math.sin(2 * a + ph[1]) * 0.3 + Math.sin(3 * a + ph[2]) * 0.2) / 1.05;
    }

    private static double noise(Layout m, int salt, double x, double z, int scale) {
        return GroundMath.noise(m.key() ^ (salt * 0x9E3779B97F4A7C15L), (int) Math.floor(x), (int) Math.floor(z), scale);
    }

    /** A bearing at least {@code clear} radians off north. */
    private static double bearing(long key, int salt, double clear) {
        double span = Math.PI * 2 - 2 * Math.min(Math.PI - 0.01, clear);
        return NORTH + clear + unit(key, salt) * span;
    }

    /** The angle (0..pi) between bearings {@code a} and {@code b}. */
    public static double angle(double a, double b) {
        return Math.abs(Math.IEEEremainder(a - b, Math.PI * 2));
    }

    static double smooth(double v) {
        double t = Math.max(0, Math.min(1, v));
        return t * t * (3 - 2 * t);
    }

    static double unit(long key, int salt) {
        return GroundMath.unit(key, salt, 0x4E57, 0x3A55);
    }
}
