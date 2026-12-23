package io.github.rowena151.endoverhaul.worldgen;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndZones;

/**
 * The biome layer as world gen and everything else asks it (V1-D): {@link EndZones}'s pure rules with the config's
 * numbers and the First's sites. End block coordinates. Thread safe; never reads live domain state, so a biome and
 * the decoration world gen places by it are fixed by the seed.
 */
public final class EndBiomes {
    private EndBiomes() {}

    /** The biome zone of End block (x, z). */
    public static EndZones.Zone zone(ClusterLattice l, double x, double z) {
        return EndZones.zone(l, x, z, EndOverhaulConfig.biomeRules(), FirstSites.of(l), patches(), ribbons(l), EndZones.Inverted.NONE, fen());
    }

    /** Whether the running world's End biome source places the Breath Fen (docs/20); set at server start, as {@link #setInvertedShelf}. */
    private static volatile boolean fenBiome = true;

    public static void setFen(boolean on) {
        fenBiome = on;
    }

    /** The Breath Fen's patches as this world uses them: the config's, or none where its biome source has no Fen. */
    public static EndZones.Fen fen() {
        return fenBiome ? io.github.rowena151.endoverhaul.config.FenConfig.placement() : EndZones.Fen.NONE;
    }

    /** How far into a Breath Fen patch End (x, z) lies, patch-rank units (positive inside): what its hollows deepen by. Ignores the Ribbons. */
    public static double fenDepth(ClusterLattice l, double x, double z) {
        return EndZones.fenDepth(l, x, z, EndOverhaulConfig.biomeRules(), FirstSites.of(l), EndZones.Inverted.NONE, fen());
    }

    /**
     * How far into an Obsidian or Duskcap patch ({@code which}) End (x, z) lies, patch-rank units (positive inside): what
     * the patch's cover and growth ramp in by, and where its spill onto the Wastes next door thins out (w4 audit B1).
     * Ignores the Ribbons. Pure seed and position maths, safe on any world-gen thread.
     */
    public static double patchDepth(ClusterLattice l, double x, double z, EndZones.Zone which) {
        return EndZones.patchDepth(l, x, z, EndOverhaulConfig.biomeRules(), FirstSites.of(l), patches(), EndZones.Inverted.NONE, fen(), which);
    }

    /** Whether the running world's End biome source places the Inverted Shelf (1.0.0); set at server start, as {@link #setPatchBiomes}. */
    private static volatile boolean invertedBiome = true;

    public static void setInvertedShelf(boolean on) {
        invertedBiome = on;
    }

    /**
     * Where the Inverted Shelf's hanging ranges grow in this world: the config's patches, or none where its biome source has
     * no Inverted Shelf. Since the change plan of 2026-12-20 these patches never take the surface (the 2D zone asks with
     * {@link EndZones.Inverted#NONE}): the Shelf is a vertical biome under other biomes' islands ({@link InvertedShelfRule}).
     */
    public static EndZones.Inverted inverted() {
        return invertedBiome ? io.github.rowena151.endoverhaul.config.InvertedShelfConfig.placement() : EndZones.Inverted.NONE;
    }

    /**
     * How far into an Inverted Shelf patch End (x, z) lies, in patch-rank units (positive inside; never in the Eyrie's
     * clearing, a Margin or a Grove pocket): what the hanging terrain fades in by. Ignores the Ribbons.
     */
    public static double invertedDepth(ClusterLattice l, double x, double z) {
        return EndZones.invertedDepth(l, x, z, EndOverhaulConfig.biomeRules(), FirstSites.of(l), inverted());
    }

    /**
     * Whether the running world's End biome source places the Obsidian and Mushroom patch biomes (V1-I). Set at server
     * start from the End's level stem; a data pack whose {@code cluster_biomes} source names neither keeps End Wastes there,
     * and then everything that asks a zone (rough terrain, big spires, features) sees End Wastes too, so a world stays
     * consistent with its own biome source. Old worlds are out of scope.
     */
    private static volatile boolean patchBiomes = true;

    public static void setPatchBiomes(boolean on) {
        patchBiomes = on;
    }

    /** The Obsidian and Mushroom patches as this world uses them: the config's, or none where its biome source has no patch biomes. */
    public static EndZones.Patches patches() {
        return patchBiomes ? EndOverhaulConfig.biomePatches() : EndZones.Patches.NONE;
    }

    /**
     * The zone depends only on the column, and a chunk asks ~1000 times for its 16 quart columns (y outer, z inner, so
     * no two asks in a row share a column). Each worker thread keeps the 4x4 quart columns of its last chunk-sized
     * block, keyed by (qx >> 2, qz >> 2): 16 zone lookups a chunk instead of ~1000.
     */
    private static final class Block {
        Object lattice, sites, patches, inverted, fen;
        int bx, bz;
        final EndZones.Zone[] zones = new EndZones.Zone[16];
    }

    private static final ThreadLocal<Block> BLOCK = ThreadLocal.withInitial(Block::new);

    /** The zone of quart column (qx, qz) (its centre block), through the thread's block cache: what the biome source asks. */
    public static EndZones.Zone quartZone(ClusterLattice lattice, int qx, int qz) {
        return quartZone(lattice, qx, qz, EndOverhaulConfig.biomeRules(), FirstSites.of(lattice), patches(), EndZones.Inverted.NONE, fen());
    }

    static EndZones.Zone quartZone(ClusterLattice lattice, int qx, int qz, EndZones.Rules rules, EndZones.Sites sites) {
        return quartZone(lattice, qx, qz, rules, sites, EndZones.Patches.DEFAULT);
    }

    static EndZones.Zone quartZone(ClusterLattice lattice, int qx, int qz, EndZones.Rules rules, EndZones.Sites sites, EndZones.Patches patches) {
        return quartZone(lattice, qx, qz, rules, sites, patches, EndZones.Inverted.DEFAULT);
    }

    static EndZones.Zone quartZone(ClusterLattice lattice, int qx, int qz, EndZones.Rules rules, EndZones.Sites sites, EndZones.Patches patches,
            EndZones.Inverted inverted) {
        return quartZone(lattice, qx, qz, rules, sites, patches, inverted, EndZones.Fen.NONE);
    }

    static EndZones.Zone quartZone(ClusterLattice lattice, int qx, int qz, EndZones.Rules rules, EndZones.Sites sites, EndZones.Patches patches,
            EndZones.Inverted inverted, EndZones.Fen fen) {
        Block b = BLOCK.get();
        int bx = qx >> 2, bz = qz >> 2;
        if (b.lattice != lattice || b.sites != sites || b.patches != patches || b.inverted != inverted || b.fen != fen || b.bx != bx || b.bz != bz) {
            java.util.Arrays.fill(b.zones, null);
            b.lattice = lattice;
            b.sites = sites;
            b.patches = patches;
            b.inverted = inverted;
            b.fen = fen;
            b.bx = bx;
            b.bz = bz;
        }
        int i = ((qx & 3) << 2) | (qz & 3);
        EndZones.Zone z = b.zones[i];
        if (z == null) b.zones[i] = z = EndZones.zone(lattice, (qx << 2) + 2, (qz << 2) + 2, rules, sites, patches, ribbons(lattice), inverted, fen);
        return z;
    }

    /** The Ribbons of a world (V1-J), or null where they are off: what the biome rule follows. */
    public static io.github.rowena151.endoverhaul.terrain.Ribbons ribbons(ClusterLattice l) {
        var s = io.github.rowena151.endoverhaul.config.TerrainShapeConfig.ribbons();
        return s.enabled() ? io.github.rowena151.endoverhaul.terrain.Ribbons.of(l.seed(), s) : null;
    }

    /** Roughly how many End blocks into a Chorus Grove pocket (x, z) lies; 0 or less outside one. */
    public static double groveDepth(ClusterLattice l, double x, double z) {
        return EndZones.groveDepth(l, x, z, EndOverhaulConfig.biomeRules(), FirstSites.of(l));
    }

    /** The life the dragons round End (x, z) would give it alive (main and wild nests), 0..1: what world gen decorates for. */
    public static double potential(ClusterLattice l, double x, double z) {
        double e = l.settings().endScale();
        return EndZones.potential(l, x / e, z / e, EndOverhaulConfig.lifeShape());
    }

    /** The domain (main or wild) whose edge is nearest End (x, z): the one its world-gen decoration belongs to. */
    public static Domain domainNear(ClusterLattice l, double x, double z) {
        double e = l.settings().endScale();
        return l.nearestEdgeDomain(x / e, z / e);
    }

    /** Whether End (x, z) lies inside any dragon's domain, main or wild. */
    public static boolean inDomain(ClusterLattice l, double x, double z) {
        double e = l.settings().endScale();
        return l.domainAt(x / e, z / e).isPresent();
    }

    /** End (x, z)'s distance from its nearest domain's centre as a share of that domain's radius (1 at the edge). */
    public static double domainFraction(ClusterLattice l, double x, double z) {
        double e = l.settings().endScale();
        Domain d = l.nearestEdgeDomain(x / e, z / e);
        return d.radius() <= 0 ? Double.POSITIVE_INFINITY : d.distance(x / e, z / e) / d.radius();
    }
}
