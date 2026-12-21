package io.github.rowena151.endoverhaul.lattice;

import io.github.rowena151.endoverhaul.ground.GroundMath;

/**
 * The biome layer's rules (docs/11, V1-D): biomes by seeded noise and a few rules, fixed at world gen. Pure (lattice
 * maths, the seed and value noise; no Minecraft types), so any world-gen thread gets the same answer.
 *
 * <ul>
 *   <li>End Wastes: the default, most of the End, and always the Eyrie's own island and arrival.</li>
 *   <li>Chorus Grove: noise-shaped pockets inside a dragon's domain (main or wild; never past its edge), commoner the more life the dragon's
 *       domain would give the spot ({@link DomainLife.Shape} on the seeded nests, never the live state); never a whole
 *       domain.</li>
 *   <li>First Margin: round the First's sites (whatever {@link Sites} says, with a ragged edge).</li>
 *   <li>Crystal Shelf: noise patches anywhere past the Eyrie's clearing (Rowen, Dec 21: "most biomes can be anywhere");
 *       it ignores the dragons' life on purpose.</li>
 *   <li>Void Kelp Forest: noise patches anywhere past the Eyrie's clearing; always alive.</li>
 *   <li>Obsidian and Mushroom (V1-I): noise patches laid over land that would otherwise be End Wastes
 *       ({@link Patches}): Obsidian uncommon, Mushroom rare, both anywhere (Obsidian's inner limit is 0 by default).</li>
 *   <li>Inverted Shelf (1.0.0): rare noise patches anywhere ({@link Inverted}; its domain limits default to none); big
 *       islands there hang a range of stepped spires and shelves under them.</li>
 *   <li>Breath Fen (docs/20): noise patches anywhere in the End ({@link Fen}); low misty hollows in big islands, alive or
 *       dead by the live life value, never by the biome.</li>
 * </ul>
 */
public final class EndZones {
    private EndZones() {}

    public enum Zone { GROVE, MARGIN, WASTES, SHELF, DEEP,
        /** Ribbon (V1-J): along the Ribbons' strips in the outer Wastes ({@link io.github.rowena151.endoverhaul.terrain.Ribbons}). */
        RIBBON,
        /** Obsidian Wastes and Duskcap Forest (V1-I): patches over what would be End Wastes ({@link Patches}). */
        OBSIDIAN, MUSHROOM,
        /** Inverted Shelf (1.0.0): rare patches anywhere, over the Wastes, Shelf and deep Wastes ({@link Inverted}). */
        INVERTED,
        /** Breath Fen (docs/20, Dec 19): noise patches anywhere in the End past the Grove, a Ribbon strip and the Inverted Shelf ({@link Fen}). */
        FEN }

    private static final long GROVE_SALT = 0x6A09E667F3BCC909L, SHELF_SALT = 0xBB67AE8584CAA73BL, DEEP_SALT = 0x3C6EF372FE94F82BL,
            MARGIN_SALT = 0xA54FF53A5F1D36F1L, OBSIDIAN_SALT = 0x510E527FADE682D1L, MUSHROOM_SALT = 0x9B05688C2B3E6C1FL,
            INVERTED_SALT = 0x1F83D9ABFB41BD6BL ^ 0x5BE0CD19137E2179L, FEN_SALT = 0x428A2F98D728AE22L ^ 0x7137449123EF65CDL;

    /**
     * The Breath Fen's patches (docs/20, 2026-12-19): noise patches anywhere in the End, so most lie out in the dead
     * Wastes and the few inside a domain are alive. They lie over what would be End Wastes, an Obsidian or Mushroom patch,
     * the Crystal Shelf or the Void Kelp Forest; never the Eyrie's clearing, a Margin, a Grove pocket, a Ribbon strip or
     * an Inverted Shelf patch (and they thin out toward each). End blocks unless noted.
     *
     * @param scale       rough size of a patch (the noise grid)
     * @param cover       share of the eligible land in patches outside every domain
     * @param coverDomain share of the eligible land in patches deep inside a domain (so living fens are found)
     * @param domainBand  share of a domain's radius in from its edge over which the cover grows from {@code cover} to {@code coverDomain}
     * @param clearRamp   End blocks past the Eyrie's clearing and a First Margin's farthest edge over which the cover fades in
     */
    public record Fen(int scale, double cover, double coverDomain, double domainBand, double clearRamp) {
        public static final Fen DEFAULT = new Fen(240, 0.1, 0.1, 0.5, 96);
        public static final Fen NONE = new Fen(240, 0, 0, 0.5, 96);

        public boolean on() {
            return cover > 0 || coverDomain > 0;
        }
    }

    /**
     * The Obsidian and Mushroom patches (V1-I), laid over land the rules would otherwise make End Wastes (never the
     * Eyrie's clearing, a Margin, a Grove pocket, the Shelf or the deep Wastes). End blocks unless noted.
     *
     * @param obsidianScale rough size of an Obsidian patch (the noise grid)
     * @param obsidianCover share of the eligible Wastes in Obsidian patches
     * @param obsidianInner share of a domain's radius inside which no Obsidian patch lies (its outer rim and beyond are eligible)
     * @param mushroomScale rough size of a Mushroom patch
     * @param mushroomCover share of the Wastes in Mushroom patches (rare; Mushroom wins where both would be)
     */
    public record Patches(int obsidianScale, double obsidianCover, double obsidianInner, int mushroomScale, double mushroomCover) {
        // Dec 21 (biomes anywhere): no inner limit, so Obsidian patches lie in a domain's heart too (past the Eyrie's clearing)
        public static final Patches DEFAULT = new Patches(192, 0.14, 0, 448, 0.055);
        public static final Patches NONE = new Patches(192, 0, 0, 448, 0);
    }

    /**
     * The Inverted Shelf's patches (1.0.0): rare, anywhere by default (the domain limits below are config, 0 by default). They lie
     * over what would be End Wastes, an Obsidian or Mushroom patch, the Crystal Shelf or the Void Kelp Forest; never the
     * Eyrie's clearing, a Margin, a Grove pocket or a Ribbon strip. End blocks unless noted.
     *
     * @param scale      rough size of a patch (the noise grid)
     * @param coverInner share of the eligible land in patches at a domain's edge
     * @param coverOuter share of the land in patches {@code coverRamp} Overworld blocks past every domain's edge and beyond
     * @param coverRamp  Overworld blocks past the nearest domain's edge over which the cover grows from inner to outer
     * @param innerLimit share of a domain's radius inside which no patch lies
     * @param innerRamp  share of a domain's radius past {@code innerLimit} over which the cover fades in from nothing
     * @param clearRamp  End blocks past the Eyrie's clearing and a First Margin's ragged edge over which the cover fades in
     * @param coverDomain share of the eligible land in patches inside a living domain's rim (where its dragon's life is
     *                    full, so the range is seen alive), past {@code innerLimit}
     * @param domainBand share of a domain's radius in from its edge over which the cover grows from {@code coverInner}
     *                   (at the edge) to {@code coverDomain}
     */
    public record Inverted(int scale, double coverInner, double coverOuter, double coverRamp, double innerLimit, double innerRamp, double clearRamp,
            double coverDomain, double domainBand) {
        // Dec 21 (biomes anywhere): one cover everywhere and no inner limit, so a patch may lie anywhere past the Eyrie's clearing
        public static final Inverted DEFAULT = new Inverted(288, 0.07, 0.07, 900, 0, 0.05, 96, 0.07, 0.35);
        public static final Inverted NONE = new Inverted(288, 0, 0, 900, 0, 0.05, 96, 0, 0.35);

        /** The 1.0.0 placement, before the domain-inner allowance (rare inside domains). */
        public Inverted(int scale, double coverInner, double coverOuter, double coverRamp, double innerLimit, double innerRamp, double clearRamp) {
            this(scale, coverInner, coverOuter, coverRamp, innerLimit, innerRamp, clearRamp, coverInner, 0);
        }

        public boolean on() {
            return coverInner > 0 || coverOuter > 0 || coverDomain > 0;
        }
    }

    /**
     * Every number the biome rules use. End blocks unless noted.
     *
     * @param eyrieClear   round every Eyrie (a cluster's centre) the biome stays End Wastes, the vanilla look
     * @param groveScale   rough size of a Chorus Grove pocket (the noise grid)
     * @param groveCover   share of the land a Grove pocket covers where a dragon's life would be full (below 1: never a whole domain)
     * @param marginRadius the First Margin's radius round a First site
     * @param marginWobble how ragged the Margin's edge is, as a share of its radius
     * @param shelfScale   rough size of a Crystal Shelf patch
     * @param shelfCover   share of the eligible land in Crystal Shelf patches, the same anywhere (no distance from a domain)
     * @param kelpScale    rough size of a Void Kelp Forest patch
     * @param kelpCover    share of the eligible land in Void Kelp Forest patches, the same anywhere (the Shelf wins where both are)
     * @param shape        the life shape round a nest (the same one the live life value uses)
     */
    public record Rules(double eyrieClear, int groveScale, double groveCover, double marginRadius, double marginWobble,
            int shelfScale, double shelfCover, int kelpScale, double kelpCover, DomainLife.Shape shape) {
        // Dec 21 (biome balance): the Wastes trio (End Wastes, Obsidian Wastes, Ribbons) comes to 40-50% of the End
        // (WastesShareTest). Dec 21 (biomes anywhere): the Shelf and the Kelp Forest are patches anywhere, not bands by
        // distance from a domain.
        public static final Rules DEFAULT = new Rules(128, 224, 0.6, 112, 0.3, 320, SHELF_COVER_DEFAULT, 384, KELP_COVER_DEFAULT, DomainLife.Shape.DEFAULT);
    }

    /** The default Crystal Shelf and Void Kelp Forest covers (config defaults too). */
    public static final double SHELF_COVER_DEFAULT = 0.16, KELP_COVER_DEFAULT = 0.1;

    /**
     * The Crystal Shelf patch rank's margin over its bar at End (x, z): positive in a Shelf patch (before the Eyrie's
     * clearing, a Margin, a Grove pocket, a Ribbon strip, an Inverted Shelf or Fen patch take the spot).
     */
    public static double shelfRank(ClusterLattice lattice, double x, double z, Rules r) {
        if (r.shelfCover() <= 0) return -1;
        return GroundMath.patchRank(lattice.seed() ^ SHELF_SALT, (int) Math.floor(x), (int) Math.floor(z), r.shelfScale()) - (1 - r.shelfCover());
    }

    /** Where the First live. */
    @FunctionalInterface
    public interface Sites {
        /** End-block distance from End (x, z) to the nearest First site within {@code reach} of it, or infinity. */
        double nearest(double x, double z, double reach);

        Sites NONE = (x, z, reach) -> Double.POSITIVE_INFINITY;
    }

    /**
     * How far Overworld (x, z) lies past the nearest main domain's edge (negative inside one). Domains differ in size,
     * so this is the least of distance minus radius over the 3×3 cells around, not the nearest centre's.
     */
    public static double pastEdge(ClusterLattice lattice, double x, double z) {
        Cluster d = domainCluster(lattice, x, z);
        return d.distance(x, z) - d.domainRadius();
    }

    /** How far Overworld (x, z) lies past the nearest edge of any dragon's domain, main or wild (negative inside one). */
    public static double pastAnyEdge(ClusterLattice lattice, double x, double z) {
        return lattice.pastAnyEdge(x, z);
    }

    /** The cluster whose domain edge is nearest Overworld (x, z) (least distance minus radius over the 3×3 cells around). */
    public static Cluster domainCluster(ClusterLattice lattice, double x, double z) {
        CellPos c = lattice.cellAt(x, z);
        double best = Double.MAX_VALUE;
        Cluster found = null;
        for (int di = -1; di <= 1; di++)
            for (int dj = -1; dj <= 1; dj++) {
                Cluster cl = lattice.cluster(c.i() + di, c.j() + dj);
                double d = cl.distance(x, z) - cl.domainRadius();
                if (d < best) {
                    best = d;
                    found = cl;
                }
            }
        return found;
    }

    /**
     * The life every dragon round Overworld (x, z) would give it alive, 0..1: {@link DomainLife#life} over the seeded
     * nests (main and wild), each at full strength. Fixed by the seed, so world gen can lean on it; the live life
     * value is this with each dragon's strength now.
     */
    public static double potential(ClusterLattice lattice, double x, double z, DomainLife.Shape shape) {
        return potential(lattice.domainsAround(x, z), x, z, shape);
    }

    /** {@link #potential} over domains already looked up ({@link ClusterLattice#domainsAround}). */
    static double potential(java.util.List<Domain> around, double x, double z, DomainLife.Shape shape) {
        double sum = 0;
        for (Domain d : around) {
            sum += shape.at(d.distance(x, z), d.radius());
            if (sum >= 1) return 1;
        }
        return sum;
    }

    /** Whether End (x, z) lies within {@code clear} End blocks of any Eyrie (a cluster's centre). */
    public static boolean nearEyrie(ClusterLattice lattice, double x, double z, double clear) {
        if (clear <= 0) return false;
        double e = lattice.settings().endScale();
        Cluster c = lattice.nearestCluster(x / e, z / e);
        double dx = x - c.centerX() * e, dz = z - c.centerZ() * e;
        return dx * dx + dz * dz < clear * clear;
    }

    /**
     * The biome zone of End block (x, z). The Eyrie's clearing comes first (it stays End Wastes even where a First
     * site's Margin would reach it), then the Margin, the Grove pockets, and the Shelf and Kelp Forest patches.
     */
    public static Zone zone(ClusterLattice lattice, double x, double z, Rules r, Sites sites) {
        return zone(lattice, x, z, r, sites, Patches.DEFAULT, null);
    }

    /** {@link #zone} with the Obsidian and Mushroom patches given: what would be End Wastes may be one of them. */
    public static Zone zone(ClusterLattice lattice, double x, double z, Rules r, Sites sites, Patches p) {
        return zone(lattice, x, z, r, sites, p, null);
    }

    /**
     * {@link #zone(ClusterLattice, double, double, Rules, Sites)} with the Ribbons (V1-J; null for none): past the
     * Grove, a column within the Ribbons' biome margin of a strip is Ribbon, whatever Shelf or deep Wastes lie round it.
     */
    public static Zone zone(ClusterLattice lattice, double x, double z, Rules r, Sites sites, io.github.rowena151.endoverhaul.terrain.Ribbons ribbons) {
        return zone(lattice, x, z, r, sites, Patches.DEFAULT, ribbons);
    }

    /**
     * The full rules: the Eyrie's clearing, the Margin, a Grove pocket, a Ribbon strip (V1-J; null for none), the Shelf
     * and Kelp Forest, then End Wastes or an Obsidian or Mushroom patch over it (V1-I). A Ribbon strip wins over a
     * patch: it follows real terrain, is narrow and starts well past a domain's edge, so the patches stay reachable.
     */
    public static Zone zone(ClusterLattice lattice, double x, double z, Rules r, Sites sites, Patches p,
            io.github.rowena151.endoverhaul.terrain.Ribbons ribbons) {
        return zone(lattice, x, z, r, sites, p, ribbons, Inverted.DEFAULT);
    }

    /**
     * The full rules with the Inverted Shelf's patches given ({@link Inverted#NONE} for none): past the Grove and a
     * Ribbon strip, an Inverted Shelf patch wins over the Shelf, the deep Wastes, End Wastes and the V1-I patches.
     */
    public static Zone zone(ClusterLattice lattice, double x, double z, Rules r, Sites sites, Patches p,
            io.github.rowena151.endoverhaul.terrain.Ribbons ribbons, Inverted inv) {
        return zone(lattice, x, z, r, sites, p, ribbons, inv, Fen.NONE);
    }

    /**
     * The full rules with the Breath Fen's patches given ({@link Fen#NONE} for none): past the Grove, a Ribbon strip and
     * an Inverted Shelf patch, a Fen patch wins over the Shelf, the deep Wastes, End Wastes and the V1-I patches.
     */
    public static Zone zone(ClusterLattice lattice, double x, double z, Rules r, Sites sites, Patches p,
            io.github.rowena151.endoverhaul.terrain.Ribbons ribbons, Inverted inv, Fen fen) {
        if (nearEyrie(lattice, x, z, r.eyrieClear())) return Zone.WASTES;
        if (inMargin(lattice, x, z, r, sites)) return Zone.MARGIN;
        double e = lattice.settings().endScale();
        java.util.List<Domain> around = lattice.domainsAround(x / e, z / e);
        Zone base = outer(lattice, around, x, z, r, sites, ribbons, inv, fen);
        if (base == Zone.WASTES) return patch(lattice, around, x, z, p);
        // a Duskcap patch wins over a Shelf or Kelp Forest patch too (they lie anywhere now), so the forests stay whole
        if ((base == Zone.SHELF || base == Zone.DEEP) && mushroomAt(lattice, x, z, p)) return Zone.MUSHROOM;
        return base;
    }

    /**
     * How far into a Breath Fen patch End (x, z) lies, in patch-rank units: positive inside, 0 or less outside (also in
     * the Eyrie's clearing, a Margin, a Grove pocket and an Inverted Shelf patch, where the zone never is). It shrinks
     * toward a Grove pocket's or an Inverted patch's edge, so the fen's hollows fade out before them instead of ending
     * in a cut. Ignores the Ribbons (a strip through a fen keeps its own biome; world gen leaves thin rock alone).
     */
    public static double fenDepth(ClusterLattice lattice, double x, double z, Rules r, Sites sites, Inverted inv, Fen fen) {
        if (!fen.on()) return -1;
        double e = lattice.settings().endScale();
        java.util.List<Domain> around = lattice.domainsAround(x / e, z / e);
        double d = fenRank(lattice, around, x, z, r, sites, fen);
        if (d <= 0) return d;
        if (nearEyrie(lattice, x, z, r.eyrieClear()) || inMargin(lattice, x, z, r, sites)) return -1;
        double g = groveStrength(lattice, around, x, z, r);
        if (g > 0) return -1;
        d = Math.min(d, -g);
        double iv = invertedRank(lattice, around, x, z, r, sites, inv);
        if (iv > 0) return -1;
        return Math.min(d, -iv);
    }

    /**
     * The Fen patch rank's margin over its bar at End (x, z): positive in a patch. The cover grows from {@code cover} at a
     * domain's edge to {@code coverDomain} {@code domainBand} of its radius in, and fades in from nothing over
     * {@code clearRamp} End blocks past the Eyrie's clearing and a First Margin's farthest edge.
     */
    private static double fenRank(ClusterLattice lattice, java.util.List<Domain> around, double x, double z, Rules r, Sites sites, Fen fen) {
        if (!fen.on()) return -1;
        double e = lattice.settings().endScale();
        double ox = x / e, oz = z / e;
        double inside = 0;
        for (Domain d : around) {
            if (d.radius() <= 0) continue;
            double f = d.distance(ox, oz) / d.radius();
            if (f < 1) inside = Math.max(inside, fen.domainBand() > 0 ? smooth((1 - f) / fen.domainBand()) : 1);
        }
        double cover = Math.max(0, Math.min(0.95, fen.cover() + (fen.coverDomain() - fen.cover()) * inside));
        if (cover <= 0) return -1;
        double ramp = fen.clearRamp();
        if (ramp > 0) {
            if (r.eyrieClear() > 0) {
                Cluster c = lattice.nearestCluster(ox, oz);
                double de = Math.hypot(x - c.centerX() * e, z - c.centerZ() * e) - r.eyrieClear();
                if (de < ramp) cover *= smooth(de / ramp);
            }
            if (r.marginRadius() > 0 && cover > 0) {
                double reach = r.marginRadius() * (1 + Math.abs(r.marginWobble()));
                double dm = sites.nearest(x, z, reach + ramp) - reach;
                if (dm < ramp) cover *= smooth(dm / ramp);
            }
            if (cover <= 0) return -1;
        }
        return GroundMath.patchRank(lattice.seed() ^ FEN_SALT, (int) Math.floor(x), (int) Math.floor(z), fen.scale()) - (1 - cover);
    }

    /**
     * How far into an Inverted Shelf patch End (x, z) lies, in patch-rank units: positive inside, 0 or less outside
     * (also in the Eyrie's clearing, a Margin and a Grove pocket, where the zone never is). Ignores the Ribbons: a strip
     * through a patch keeps its own biome, but the islands round it hang the same. Smooth inside a patch, so world gen
     * can fade the hanging rock in from its edge.
     */
    public static double invertedDepth(ClusterLattice lattice, double x, double z, Rules r, Sites sites, Inverted inv) {
        if (!inv.on()) return -1;
        double e = lattice.settings().endScale();
        java.util.List<Domain> around = lattice.domainsAround(x / e, z / e);
        double d = invertedRank(lattice, around, x, z, r, sites, inv);
        if (d <= 0) return d;
        if (nearEyrie(lattice, x, z, r.eyrieClear()) || inMargin(lattice, x, z, r, sites)) return -1;
        double g = groveStrength(lattice, around, x, z, r);
        return g > 0 ? -1 : Math.min(d, -g);
    }

    /**
     * The patch rank's margin over the Inverted Shelf's bar at End (x, z): positive in a patch; -1 inside a domain's inner
     * part. The cover fades in from nothing over {@code innerRamp} of a domain's radius past {@code innerLimit}, and over
     * {@code clearRamp} End blocks past the Eyrie's clearing and a First Margin's farthest edge, so the patches thin out
     * toward those instead of ending in a straight cut.
     */
    private static double invertedRank(ClusterLattice lattice, java.util.List<Domain> around, double x, double z, Rules r, Sites sites, Inverted inv) {
        if (!inv.on()) return -1;
        double e = lattice.settings().endScale();
        double ox = x / e, oz = z / e;
        double fade = 1, inside = 0;
        for (Domain d : around) {
            if (d.radius() <= 0) continue;
            double f = d.distance(ox, oz) / d.radius();
            double q = f - inv.innerLimit();
            if (q < 0) return -1;
            if (inv.innerRamp() > 0) fade = Math.min(fade, smooth(q / inv.innerRamp()));
            if (f < 1) inside = Math.max(inside, inv.domainBand() > 0 ? smooth((1 - f) / inv.domainBand()) : 1);
        }
        if (fade <= 0) return -1;
        double past = Math.max(0, pastAnyEdge(around, ox, oz));
        double t = smooth(past / Math.max(1, inv.coverRamp()));
        double base = inv.coverInner() + (inv.coverOuter() - inv.coverInner()) * t;
        // inside a domain's rim the cover grows toward coverDomain, so the range is seen where its dragon's life is full
        double cover = Math.max(0, Math.min(0.95, base + (inv.coverDomain() - base) * inside)) * fade;
        if (cover <= 0) return -1;
        double ramp = inv.clearRamp();
        if (ramp > 0) {
            if (r.eyrieClear() > 0) {
                Cluster c = lattice.nearestCluster(ox, oz);
                double de = Math.hypot(x - c.centerX() * e, z - c.centerZ() * e) - r.eyrieClear();
                if (de < ramp) cover *= smooth(de / ramp);
            }
            if (r.marginRadius() > 0 && cover > 0) {
                double reach = r.marginRadius() * (1 + Math.abs(r.marginWobble()));
                double dm = sites.nearest(x, z, reach + ramp) - reach;
                if (dm < ramp) cover *= smooth(dm / ramp);
            }
            if (cover <= 0) return -1;
        }
        return GroundMath.patchRank(lattice.seed() ^ INVERTED_SALT, (int) Math.floor(x), (int) Math.floor(z), inv.scale()) - (1 - cover);
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /**
     * Rough End blocks per patch-rank unit near an Obsidian patch's edge, per block of the patch noise's grid: a rank
     * margin of {@code m} on a grid of {@code scale} lies about {@code m * RANK_BLOCKS * scale} blocks in (0.08 on 192 is
     * ~24 at the median edge, EndZonesTest). Used only to put a domain's inner limit, an End-block distance, on the same
     * footing as the noise's margin, so the patch fades out before it too; a property of the noise, not a tuning number.
     */
    public static final double RANK_BLOCKS = 1.5;

    /**
     * How far into an Obsidian ({@link Zone#OBSIDIAN}) or Duskcap ({@link Zone#MUSHROOM}) patch End (x, z) lies, in
     * patch-rank units (w4 audit B1): positive inside, 0 or less outside, and smooth across the edge, so world gen can
     * ramp a patch's cover and growth in from its edge and spill a little of it onto the Wastes next door, as
     * {@link #fenDepth} and {@link #invertedDepth} do. -1 in the Eyrie's clearing and a Margin (where the zone never is).
     * It shrinks toward whatever cuts the patch: an Obsidian patch fades out before a Duskcap patch (which wins there)
     * and a domain's inner limit; both fade out before a Grove pocket, an Inverted Shelf patch and a Fen patch. Ignores
     * the Ribbons and the Shelf (their own edges follow terrain and distance). Positive exactly where the patch noise and
     * those rules would make the zone, the Ribbons, the Shelf and the deep Wastes aside.
     */
    public static double patchDepth(ClusterLattice lattice, double x, double z, Rules r, Sites sites, Patches p, Inverted inv, Fen fen, Zone which) {
        if (which != Zone.OBSIDIAN && which != Zone.MUSHROOM) throw new IllegalArgumentException("not a patch zone: " + which);
        long seed = lattice.seed();
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double mush = p.mushroomCover() > 0 ? GroundMath.patchRank(seed ^ MUSHROOM_SALT, ix, iz, p.mushroomScale()) - (1 - p.mushroomCover()) : -1;
        double d;
        double e = lattice.settings().endScale();
        java.util.List<Domain> around = lattice.domainsAround(x / e, z / e);
        if (which == Zone.MUSHROOM) d = mush;
        else {
            if (p.obsidianCover() <= 0) return -1;
            d = GroundMath.patchRank(seed ^ OBSIDIAN_SALT, ix, iz, p.obsidianScale()) - (1 - p.obsidianCover());
            d = Math.min(d, -mush);
            double ox = x / e, oz = z / e, perRank = RANK_BLOCKS * Math.max(1, p.obsidianScale());
            if (p.obsidianInner() > 0)
                for (Domain dm : around)
                    if (dm.radius() > 0) d = Math.min(d, (dm.distance(ox, oz) - dm.radius() * p.obsidianInner()) * e / perRank);
        }
        if (d <= -1) return d;
        if (nearEyrie(lattice, x, z, r.eyrieClear()) || inMargin(lattice, x, z, r, sites)) return -1;
        double g = groveStrength(lattice, around, x, z, r);
        d = Math.min(d, -g);
        double iv = invertedRank(lattice, around, x, z, r, sites, inv);
        d = Math.min(d, -iv);
        double fr = fenRank(lattice, around, x, z, r, sites, fen);
        return Math.min(d, -fr);
    }

    /**
     * The share of a patch's full cover and growth at depth {@code depth} (from {@link #patchDepth}): eased in from 0 at
     * the edge to 1 at {@code edgeRamp} rank units in. 0 outside.
     */
    public static double patchFade(double depth, double edgeRamp) {
        if (depth <= 0) return 0;
        return edgeRamp <= 0 ? 1 : smooth(depth / edgeRamp);
    }

    /**
     * The share of a patch's full ground cover a column at depth {@code depth} gets (w4 audit B1). Inside, it eases from
     * {@code spillShare} at the edge up to 1 at {@code edgeRamp} in; outside, the Wastes next door keep {@code spillShare}
     * at the edge, thinning to none at {@code edgeSpill} out. Continuous across the edge, never above 1.
     */
    public static double coverShare(double depth, double edgeRamp, double edgeSpill, double spillShare) {
        double s = Math.max(0, Math.min(1, spillShare));
        if (depth > 0) return s + (1 - s) * patchFade(depth, edgeRamp);
        if (edgeSpill <= 0 || s <= 0) return 0;
        return s * (1 - smooth(-depth / edgeSpill));
    }

    private static boolean mushroomAt(ClusterLattice lattice, double x, double z, Patches p) {
        return p.mushroomCover() > 0 && GroundMath.patchRank(lattice.seed() ^ MUSHROOM_SALT, (int) Math.floor(x), (int) Math.floor(z), p.mushroomScale()) > 1 - p.mushroomCover();
    }

    /** End Wastes, or an Obsidian or Mushroom patch over it (V1-I). */
    private static Zone patch(ClusterLattice lattice, java.util.List<Domain> around, double x, double z, Patches p) {
        long seed = lattice.seed();
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        if (mushroomAt(lattice, x, z, p)) return Zone.MUSHROOM;
        if (p.obsidianCover() <= 0) return Zone.WASTES;
        double e = lattice.settings().endScale();
        double ox = x / e, oz = z / e;
        if (p.obsidianInner() > 0)
            for (Domain d : around) if (d.radius() > 0 && d.distance(ox, oz) < d.radius() * p.obsidianInner()) return Zone.WASTES;
        return GroundMath.patchRank(seed ^ OBSIDIAN_SALT, ix, iz, p.obsidianScale()) > 1 - p.obsidianCover() ? Zone.OBSIDIAN : Zone.WASTES;
    }

    /** The zone past the Eyrie's clearing and the Margin: a Grove pocket, a Ribbon strip, a Shelf or Kelp Forest patch, or End Wastes. */
    private static Zone outer(ClusterLattice lattice, java.util.List<Domain> around, double x, double z, Rules r, Sites sites,
            io.github.rowena151.endoverhaul.terrain.Ribbons ribbons, Inverted inv, Fen fen) {
        double e = lattice.settings().endScale();
        double ox = x / e, oz = z / e;
        if (groveStrength(lattice, around, x, z, r) > 0) return Zone.GROVE;
        double past = pastAnyEdge(around, ox, oz);
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        if (ribbons != null && ribbons.biome(ix, iz, past)) return Zone.RIBBON;
        if (invertedRank(lattice, around, x, z, r, sites, inv) > 0) return Zone.INVERTED;
        if (fenRank(lattice, around, x, z, r, sites, fen) > 0) return Zone.FEN;
        // Dec 21 (biomes anywhere): the Shelf and the Kelp Forest are patches anywhere, the same in a domain and out past it
        if (shelfRank(lattice, x, z, r) > 0) return Zone.SHELF;
        if (r.kelpCover() > 0 && GroundMath.patchRank(lattice.seed() ^ DEEP_SALT, ix, iz, r.kelpScale()) > 1 - r.kelpCover()) return Zone.DEEP;
        return Zone.WASTES;
    }

    /** Least distance past an edge among domains already looked up (negative inside one). */
    private static double pastAnyEdge(java.util.List<Domain> around, double x, double z) {
        double best = Double.MAX_VALUE;
        for (Domain d : around) best = Math.min(best, d.pastEdge(x, z));
        return best;
    }

    /** Whether End (x, z) lies in a First Margin: within the (ragged) margin radius of a First site. */
    public static boolean inMargin(ClusterLattice lattice, double x, double z, Rules r, Sites sites) {
        if (r.marginRadius() <= 0) return false;
        double reach = r.marginRadius() * (1 + Math.abs(r.marginWobble()));
        double d = sites.nearest(x, z, reach);
        if (d > reach) return false;
        double wob = GroundMath.patchNoise(lattice.seed() ^ MARGIN_SALT, (int) Math.floor(x), (int) Math.floor(z), 40);
        return d < r.marginRadius() * (1 + r.marginWobble() * wob);
    }

    /**
     * How far into a Grove pocket End (x, z) lies, in noise-rank units: positive inside, 0 or less outside. The pocket
     * noise must clear a bar that drops as the seeded life rises, so pockets are commoner and bigger toward the nests.
     * Only inside a domain (main or wild): the life's tail past the edge (to the shape's cutoff) grows no pocket, so
     * a Grove never spills into the strip where the domain's flora, coral and rough ground read "outside". Ignores
     * the Eyrie's clearing and the Margin ({@link #groveDepth} doesn't).
     */
    public static double groveStrength(ClusterLattice lattice, double x, double z, Rules r) {
        double e = lattice.settings().endScale();
        return groveStrength(lattice, lattice.domainsAround(x / e, z / e), x, z, r);
    }

    private static double groveStrength(ClusterLattice lattice, java.util.List<Domain> around, double x, double z, Rules r) {
        double cover = groveCover(lattice, around, x, z, r);
        if (cover <= 0) return -1;
        double rank = GroundMath.patchRank(lattice.seed() ^ GROVE_SALT, (int) Math.floor(x), (int) Math.floor(z), r.groveScale());
        return rank - (1 - cover);
    }

    /** The share of land a Grove pocket would cover at End (x, z): groveCover times the seeded life, 0 outside every domain. */
    private static double groveCover(ClusterLattice lattice, java.util.List<Domain> around, double x, double z, Rules r) {
        double e = lattice.settings().endScale();
        double ox = x / e, oz = z / e;
        if (pastAnyEdge(around, ox, oz) > 0) return 0;
        return Math.min(0.95, Math.max(0, r.groveCover())) * potential(around, ox, oz, r.shape());
    }

    /**
     * Roughly how many End blocks into a Chorus Grove pocket (x, z) lies (negative outside): 0 at a pocket's edge, up to
     * about half {@code groveScale} at its heart. The Grove's soil patches ramp up with it.
     */
    public static double groveDepth(ClusterLattice lattice, double x, double z, Rules r, Sites sites) {
        double e = lattice.settings().endScale();
        java.util.List<Domain> around = lattice.domainsAround(x / e, z / e);
        double cover = groveCover(lattice, around, x, z, r);
        if (cover <= 0) return -1;
        double s = GroundMath.patchRank(lattice.seed() ^ GROVE_SALT, (int) Math.floor(x), (int) Math.floor(z), r.groveScale()) - (1 - cover);
        if (s <= 0) return -1;
        if (nearEyrie(lattice, x, z, r.eyrieClear()) || inMargin(lattice, x, z, r, sites)) return -1;
        return s / Math.max(1e-6, cover) * r.groveScale() * 0.5;
    }
}
