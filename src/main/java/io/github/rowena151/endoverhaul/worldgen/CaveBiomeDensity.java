package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * The small cave biomes cut into the End's noise ({@code endoverhaul:cave_biomes}; the router takes the min of it and
 * the islands): each {@link CaveSites} chamber and its shaft to the surface. A chamber column is cut only where the
 * uncarved island ({@code island}) stays solid {@code caveBiomes.floorThickness} under the floor and
 * {@code roofThickness} over the roof, so a chamber never opens to the void below or holes the top; the shaft is
 * the one way in.
 *
 * <p>Thread safe: the sites are pure and cached per lattice; the island is read through the caves' per-thread column
 * cache. Never touches a level.
 */
public record CaveBiomeDensity(DensityFunction island) implements DensityFunction {
    public static final MapCodec<CaveBiomeDensity> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("island").forGetter(CaveBiomeDensity::island)).apply(i, CaveBiomeDensity::new));
    public static final KeyDispatchDataCodec<CaveBiomeDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private static final ConcurrentHashMap<ClusterLattice, CaveSites> SITES = new ConcurrentHashMap<>();

    /** The cave biome sites of a lattice (the active world's, as world gen and the biome source see them). */
    public static CaveSites sites(ClusterLattice l) {
        return of(l).sites;
    }

    /** The Deep Breach's kind index in {@link #sites}{@code (l)}, or -1 (looked up once, not by name per block). */
    public static int breachIndex(ClusterLattice l) {
        return of(l).breach;
    }

    /** {@code l}'s own entry, never re-read from {@link #last}: another thread may have asked for another lattice since. */
    private static Last of(ClusterLattice l) {
        Last c = last;
        if (c != null && c.lattice == l) return c;
        if (SITES.size() > 8) SITES.clear();
        CaveSites s = SITES.computeIfAbsent(l, CaveBiomeDensity::make);
        last = c = new Last(l, s, kindIndex(s, io.github.rowena151.endoverhaul.under.UnderBiomes.DEEP_BREACH));
        return c;
    }

    /** The last lattice asked for and its sites (perf pass: one volatile read per block instead of a map look-up). */
    private record Last(ClusterLattice lattice, CaveSites sites, int breach) {}

    private static volatile Last last;

    /** Index of a kind by its biome id in {@link #sites}, or -1. */
    public static int kindIndex(CaveSites s, String id) {
        for (int i = 0; i < s.kinds().size(); i++) if (s.kinds().get(i).id().equals(id)) return i;
        return -1;
    }

    private static CaveSites make(ClusterLattice l) {
        return new CaveSites(l.seed(), UnderConfig.caveKinds(), (kind, x, z, r) -> {
            double c = UnderConfig.caveChance(kind.id(), EndBiomes.zone(l, x, z));
            if (c <= 0) return 0;
            if (kind.breach() != null) { // a Deep Breach keeps clear of structures
                int clear = UnderConfig.breachStructureClearance();
                if (TallTerrainDensity.structureDistance(l, x, z, clear + (int) kind.reach()) < clear + kind.reach()) return 0;
            }
            int e = l.settings().endScale();
            Cluster cl = EndZones.domainCluster(l, x / (double) e, z / (double) e);
            if (cl != null && cl.domainRadius() > 0 && cl.distance(x / (double) e, z / (double) e) < cl.domainRadius() * UnderConfig.caveDomainInnerShare()) return 0;
            if (cl != null && cl.domainRadius() > 0) c *= UnderConfig.caveRimWeight(kind.id(), cl.distance(x / (double) e, z / (double) e) / cl.domainRadius());
            if (kind.id().equals(UnderConfig.HEART.id()) && TallTerrainDensity.wellDistance(l, x, z, UnderConfig.heartWellClearance()) < UnderConfig.heartWellClearance()) return 0;
            double need = EndOverhaulConfig.cavesMinIslandHeight() + UnderConfig.caveHostHeightExtra();
            if (EndCaveDensity.mask(l, x, z) < need) return 0;
            for (int k = 0; k < 4; k++) {
                double a = k * Math.PI / 2;
                if (ClusterIslandsDensity.height(l, (int) (x + Math.cos(a) * r), (int) (z + Math.sin(a) * r)) < need) return 0;
            }
            return c;
        }, UnderConfig.caveSiteTries());
    }

    @Override
    public double compute(FunctionContext ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return 1;
        int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
        if (y < -42) return 1; // no floor lies this low (floorYMin's range), nor a breach's drop
        CaveSites sites = sites(l);
        int n = sites.kinds().size();
        CaveSites.Site[] near = Columns.near(COLUMNS.get(), sites, x, z);
        if (near == null) return 1;
        for (int k = 0; k < n; k++) {
            CaveSites.Site s = near[k];
            if (s == null) continue;
            if (CaveSites.inShaft(s, x, y, z, 0)) return -1;
            if (s.kind().breach() != null) { // a Deep Breach: the Throat opens below, its forced keel holds it (BreachRockDensity)
                if (CaveSites.inChamber(s, x, y, z, 0)) return -1;
                continue;
            }
            if (CaveSites.inChamber(s, x, y, z, 0)) {
                double roof = CaveSites.roofAt(s, x, z);
                if (EndCaveDensity.islandAt(island, x, s.floor() - UnderConfig.caveFloorThickness(), z) <= 0) return 1;
                if (EndCaveDensity.islandAt(island, x, (int) Math.ceil(roof) + UnderConfig.caveRoofThickness(), z) <= 0
                        && !CaveSites.inShaft(s, x, (int) Math.ceil(roof) + 1, z, 1)) return 1;
                return -1;
            }
        }
        return 1;
    }

    /**
     * A worker thread's last chunk of columns: the site of each kind whose cell holds the column (perf pass 2026-12-21:
     * looked up once a column, not once a block and kind). Shared with {@link BreachRockDensity}.
     */
    static final class Columns {
        CaveSites sites;
        int cx = Integer.MIN_VALUE, cz = Integer.MIN_VALUE, n;
        final boolean[] valid = new boolean[256];
        CaveSites.Site[][] near = new CaveSites.Site[256][];

        /** The sites of every kind near column (x, z), indexed by kind, or null when there are none. */
        static CaveSites.Site[] near(Columns c, CaveSites sites, int x, int z) {
            int cx = x >> 4, cz = z >> 4;
            if (c.sites != sites || c.cx != cx || c.cz != cz) {
                if (c.sites != sites || c.n != sites.kinds().size()) {
                    c.n = sites.kinds().size();
                    c.near = new CaveSites.Site[256][];
                }
                c.sites = sites;
                c.cx = cx;
                c.cz = cz;
                java.util.Arrays.fill(c.valid, false);
            }
            int i = ((x & 15) << 4) | (z & 15);
            if (!c.valid[i]) {
                CaveSites.Site[] a = null;
                for (int k = 0; k < c.n; k++) {
                    CaveSites.Site s = sites.near(k, x, z);
                    if (s == null) continue;
                    if (a == null) a = new CaveSites.Site[c.n];
                    a[k] = s;
                }
                c.near[i] = a;
                c.valid[i] = true;
            }
            return c.near[i];
        }
    }

    static final ThreadLocal<Columns> COLUMNS = ThreadLocal.withInitial(Columns::new);

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        provider.fillAllDirectly(array, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new CaveBiomeDensity(island.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return -1;
    }

    @Override
    public double maxValue() {
        return 1;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
