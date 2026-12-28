package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.crawler.SeamCaches;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.annotation.Nullable;
import java.util.SplittableRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Dresses a Weeping Grotto (plan Dec 21) inside the chamber {@link CaveSites} cut: the Weeping Stair (terraces of still,
 * one-deep tear pools on sealed Void Slate, each 2 blocks below the last, toward the middle, their tears running over
 * the lips), the Weep (tears falling from the horn over the way in, down to the pools: the lift in and out), Weeping Stone over the
 * shaft's foot with stalactites hanging from it, froglight rims (host colour), a ring of Weeping Stone round the Weep
 * (the sinkhole on the island top), the Cistern cache behind the lowest pool and a few Tear Frogs that stay.
 *
 * <p>Every block comes from a pure per-column rule ({@link #cell}), so neighbouring chunks agree without reading each
 * other; each chunk writes only its own columns. Thread safe: works on the WorldGenLevel it is given.
 */
public class WeepingGrottoFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceKey<LootTable> CISTERN = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("chests/grotto_cistern"));

    public WeepingGrottoFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Grottos dressed so far and their centres (smoke diagnostics; never read by world gen). */
    public static final java.util.concurrent.ConcurrentLinkedDeque<BlockPos> DRESSED = new java.util.concurrent.ConcurrentLinkedDeque<>();

    /** What a column of the stair holds: rock to {@code top}, then a rim block, a pool, a gap in the rim the pool runs over, or open floor. */
    public enum Kind { OUTSIDE, ROCK, RIM, POOL, SPILL, FLOOR }

    public record Cell(Kind kind, int top, int ring) {}

    /** The stair's terraces at a site (from its own seed). */
    public static int terraces(CaveSites.Site s) {
        int lo = UnderConfig.grottoTerracesMin(), hi = UnderConfig.grottoTerracesMax();
        return lo + (int) Math.floorMod(s.seed(), (long) (hi - lo + 1));
    }

    private static double ringPos(CaveSites.Site s, int x, int z) {
        double dx = x + 0.5 - s.x(), dz = z + 0.5 - s.z();
        double t = Math.atan2(dz, dx);
        double w = 1 + 0.12 * Math.sin(3 * t + s.ph()) + 0.06 * Math.sin(7 * t + 2 * s.ph());
        double ax = dx / (s.rx() * w), az = dz / (s.rz() * w);
        return Math.sqrt(ax * ax + az * az);
    }

    /** The stair at column (x, z), pure: rings outward from the middle, each 2 blocks higher, a rim on each ring's inner lip. */
    public static Cell base(CaveSites.Site s, int x, int z) {
        double q = ringPos(s, x, z);
        if (q >= 1) return new Cell(Kind.OUTSIDE, 0, -1);
        int n = terraces(s), ring = Math.min(n - 1, (int) (q * n));
        int top = s.floor() - 1 + 2 * ring;
        double roof = CaveSites.roofAt(s, x, z);
        if (roof - top < 4) return new Cell(Kind.ROCK, (int) Math.floor(roof), ring);
        double lip = (q - (double) ring / n) * s.rx();
        if (ring > 0 && lip < 1.2) return new Cell(Kind.RIM, top, ring);
        return new Cell(Kind.POOL, top, ring);
    }

    /** The Cistern's bearing from the middle of the stair. */
    private static double cisternAngle(CaveSites.Site s) {
        return (s.seed() & 0xFFFF) / 65536.0 * Math.PI * 2;
    }

    /** Whether the tears of terrace {@code ring} run over its lip at column (x, z); over the lowest lip they fall before the Cistern. */
    private static boolean spills(CaveSites.Site s, int x, int z, int ring) {
        int n = UnderConfig.grottoCascades();
        if (ring < 1 || n == 0) return false;
        double dx = x + 0.5 - s.x(), dz = z + 0.5 - s.z(), t = Math.atan2(dz, dx), half = UnderConfig.grottoCascadeWidth() / 2;
        for (int i = 0; i < n; i++) {
            double a = cisternAngle(s) + (ring - 1) * 2.399963 + i * Math.PI * 2 / n, off = Math.atan2(Math.sin(t - a), Math.cos(t - a));
            if (Math.abs(off) < 1 && Math.abs(Math.sin(off)) * Math.hypot(dx, dz) < half) return true;
        }
        return false;
    }

    /** {@link #base}, with pools that would spill into a lower neighbour turned to rim, but for the gaps their tears run out of. */
    public static Cell cell(CaveSites.Site s, int x, int z) {
        Cell c = held(s, x, z);
        return c.kind() == Kind.RIM && spills(s, x, z, c.ring()) ? new Cell(Kind.SPILL, c.top(), c.ring()) : c;
    }

    private static Cell held(CaveSites.Site s, int x, int z) {
        Cell c = base(s, x, z);
        if (c.kind() != Kind.POOL) return c;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Cell n = base(s, x + d.getStepX(), z + d.getStepZ());
            boolean holds = n.kind() == Kind.ROCK || n.kind() == Kind.OUTSIDE || n.top() > c.top()
                    || n.top() == c.top() && (n.kind() == Kind.POOL || n.kind() == Kind.RIM);
            if (!holds) return new Cell(Kind.RIM, c.top(), c.ring());
        }
        return c;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return false;
        WorldGenLevel level = ctx.level();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.WEEPING_GROTTO);
        if (k < 0) return false;
        Set<CaveSites.Site> here = new LinkedHashSet<>();
        for (int[] c : new int[][] {{x0, z0}, {x0 + 15, z0}, {x0, z0 + 15}, {x0 + 15, z0 + 15}}) {
            CaveSites.Site s = sites.near(k, c[0], c[1]);
            if (s != null) here.add(s);
        }
        boolean any = false;
        for (CaveSites.Site s : here) {
            any |= io.github.rowena151.endoverhaul.stray.StrayDoors.passage(level, s, x0, z0);
            any |= dress(level, l, s, x0, z0, ctx.random());
            any |= io.github.rowena151.endoverhaul.stray.StrayDoors.place(level, s, x0, z0);
        }
        return any;
    }

    private static boolean dress(WorldGenLevel level, ClusterLattice l, CaveSites.Site s, int x0, int z0, RandomSource r) {
        double reach = Math.max(s.rx(), s.rz()) * 1.25 + 4;
        if (x0 + 16 < s.x() - reach - 16 || x0 > s.x() + reach + 16 || z0 + 16 < s.z() - reach - 16 || z0 > s.z() + reach + 16) {
            // the Weep's rim may still be in this chunk
            return weepRim(level, s, x0, z0);
        }
        boolean alive = EndBiomes.potential(l, s.x(), s.z()) >= UnderConfig.grottoAlivePotential();
        EndZones.Zone host = EndBiomes.zone(l, s.x(), s.z());
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState(), weeping = ModUnder.WEEPING_STONE.get().defaultBlockState();
        BlockState tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        BlockState froglight = colour(host).froglight().defaultBlockState();
        double frogShare = alive ? UnderConfig.grottoFroglightAlive() : UnderConfig.grottoFroglightQuiet();
        double glow = UnderConfig.grottoPoolGlow(alive), wet = UnderConfig.grottoRimWeeping();
        CaveWalls.paint(level, s, x0, z0);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                Cell c = cell(s, x, z);
                if (c.kind() == Kind.OUTSIDE) continue;
                // only where the chamber was really cut here (the density leaves columns without solid floor and roof whole)
                // The floor rises where the island's underside does: rock standing over the terrace stays (it holds the pools
                // beside it), an open column whose floor is already up is still dressed, or the pools beside it would spill in.
                if (c.kind() == Kind.ROCK ? CaveBiomeDensity.openFloor(level, s, x, z, m) == Integer.MIN_VALUE
                        : !level.getBlockState(m.set(x, c.top() + 1, z)).isAir()) continue;
                long h = mix(s.seed() ^ ((long) x << 32) ^ (z & 0xFFFFFFFFL));
                // slate from the terrace's top down to the island's rock (its first block turned to slate too), never on under a raised floor
                int fill = c.top();
                if (c.kind() == Kind.ROCK) while (fill > s.floor() && !level.getBlockState(m.set(x, fill, z)).isAir()) fill--;
                for (boolean open = true; open && fill >= s.floor() - 1; fill--) {
                    open = level.getBlockState(m.set(x, fill, z)).isAir();
                    level.setBlock(m, slate, Block.UPDATE_CLIENTS);
                }
                if (c.kind() == Kind.RIM) {
                    boolean light = (h & 1023) / 1024.0 < frogShare;
                    level.setBlock(m.set(x, c.top() + 1, z), light ? froglight : CaveWalls.damp(s, x, c.top(), z) < wet ? weeping : slate, Block.UPDATE_CLIENTS);
                } else if (c.kind() == Kind.POOL || c.kind() == Kind.SPILL) {
                    level.setBlock(m.set(x, c.top() + 1, z), tears, Block.UPDATE_CLIENTS);
                    if (c.kind() == Kind.SPILL) level.scheduleTick(m.immutable(), ModFluids.VOID_TEARS.get(), 1); // it starts to run when someone comes near
                    if ((h & 1023) / 1024.0 < glow) level.setBlock(m.set(x, c.top(), z), froglight, Block.UPDATE_CLIENTS); // light up through the tears
                }
                // Weeping Stone over the shaft's foot: the ceiling within 9 blocks drips
                double sd = Math.hypot(x + 0.5 - s.sx(), z + 0.5 - s.sz());
                if (sd <= 9 && c.kind() != Kind.ROCK) {
                    int roof = (int) Math.floor(CaveSites.roofAt(s, x, z)) + 1;
                    if (!level.getBlockState(m.set(x, roof, z)).isAir() && (h >>> 12 & 3) != 0) level.setBlock(m, weeping, Block.UPDATE_CLIENTS);
                }
                any = true;
            }
        any |= stalactites(level, s, x0, z0, weeping);
        any |= weepRim(level, s, x0, z0);
        any |= weepFall(level, s, x0, z0);
        cistern(level, s, x0, z0, r);
        if ((s.x() >> 4) == (x0 >> 4) && (s.z() >> 4) == (z0 >> 4)) {
            frogs(level, s, r, host);
            DRESSED.addFirst(new BlockPos(s.x(), s.floor(), s.z()));
            while (DRESSED.size() > 16) DRESSED.pollLast();
        }
        return any;
    }

    /** The colour of a grotto's frogs and lamps, by the biome over it. */
    private static TearFrog.Colour colour(EndZones.Zone host) {
        return host == EndZones.Zone.DEEP ? TearFrog.Colour.TEAL : host == EndZones.Zone.GROVE ? TearFrog.Colour.VIOLET : TearFrog.Colour.PALE;
    }

    /** The colour of the frogs in a grotto at block (x, z). */
    public static TearFrog.Colour frogColour(ClusterLattice l, int x, int z) {
        return colour(EndBiomes.zone(l, x, z));
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    /** One dripstone cone or pillar of a grotto: its middle column, its radius and how long it hangs (0: a pillar, floor to roof). */
    private record Drip(int x, int z, double r, int length) {}

    /** The grotto's {@code pillarsMin..Max} pillars and {@code stalactitesMin..Max} stalactites (thickest and nearest round the Weep), from its seed. */
    private static java.util.List<Drip> drips(CaveSites.Site s) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x57A1AC717EL));
        java.util.List<Drip> out = new java.util.ArrayList<>();
        int plo = UnderConfig.grottoPillarsMin(), pillars = plo + r.nextInt(UnderConfig.grottoPillarsMax() - plo + 1);
        int lo = UnderConfig.grottoStalactitesMin(), n = lo + r.nextInt(UnderConfig.grottoStalactitesMax() - lo + 1), len = UnderConfig.grottoStalactiteLength();
        double wide = UnderConfig.grottoStalactiteRadius();
        double turn = r.nextDouble();
        for (int i = 0; i < pillars; i++) {
            double a = (i + turn + 0.4 * r.nextDouble()) * Math.PI * 2 / pillars, d = 0.55 + 0.2 * r.nextDouble();
            int x = s.x() + (int) Math.round(Math.cos(a) * s.rx() * d), z = s.z() + (int) Math.round(Math.sin(a) * s.rz() * d);
            double pr = wide * (0.8 + 0.5 * r.nextDouble());
            if (Math.hypot(x - s.sx(), z - s.sz()) > s.kind().shaftR() + pr + 3) out.add(new Drip(x, z, pr, 0));
        }
        for (int i = 0; i < n; i++) {
            boolean weep = i % 3 != 2; // two in three round the Weep, the rest anywhere under the dome
            double a = r.nextDouble() * Math.PI * 2, d = weep ? s.kind().shaftR() + 1.5 + r.nextDouble() * 7 : 0, q = 0.25 + 0.5 * r.nextDouble(), big = r.nextDouble();
            int x = weep ? s.sx() + (int) Math.round(Math.cos(a) * d) : s.x() + (int) Math.round(Math.cos(a) * s.rx() * q);
            int z = weep ? s.sz() + (int) Math.round(Math.sin(a) * d) : s.z() + (int) Math.round(Math.sin(a) * s.rz() * q);
            out.add(new Drip(x, z, Math.max(0.6, wide * (0.35 + 0.65 * big)), Math.max(1, (int) Math.round(len * (0.35 + 0.65 * big)))));
        }
        return out;
    }

    /**
     * Stalactites, the stalagmites the longest drip up under them, and pillars where the two met: Weeping Stone where the
     * wet runs down them, Void Slate between. Rock put into a pool only takes that column of it; the pool stays sealed.
     */
    private static boolean stalactites(WorldGenLevel level, CaveSites.Site s, int x0, int z0, BlockState weeping) {
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int[] weep = weep(s);
        boolean any = false;
        for (Drip p : drips(s)) {
            int c = (int) Math.ceil(p.r() * 1.5);
            for (int x = Math.max(x0, p.x() - c); x <= Math.min(x0 + 15, p.x() + c); x++)
                for (int z = Math.max(z0, p.z() - c); z <= Math.min(z0 + 15, p.z() + c); z++) {
                    Cell cell = cell(s, x, z);
                    if (cell.kind() == Kind.ROCK || cell.kind() == Kind.OUTSIDE || CaveSites.inShaft(s, x, s.top(), z, 0.5)
                            || weep != null && Math.max(Math.abs(x - weep[0]), Math.abs(z - weep[1])) <= 1) continue;
                    double d = Math.hypot(x - p.x(), z - p.z());
                    int floor = cell.top() + 1, roof = (int) Math.floor(CaveSites.roofAt(s, x, z)) + 1;
                    while (roof > floor && roof <= s.top() + 4 && level.getBlockState(m.set(x, roof, z)).isAir()) roof++; // a cave took some of the roof
                    if (roof > s.top() + 4) continue;
                    while (roof > floor && !level.getBlockState(m.set(x, roof - 1, z)).isAir()) roof--; // roof: the lowest rock over the room
                    if (roof - floor < 4) continue;
                    if (p.length() == 0) {
                        for (int y = floor; y < roof; y++) {
                            if (d >= CaveShapes.pillar(p.r(), (y - floor) / (double) (roof - floor))) continue;
                            level.setBlock(m.set(x, y, z), wet(s, x, y, z, 0.6) ? weeping : slate, Block.UPDATE_CLIENTS);
                            any = true;
                        }
                        continue;
                    }
                    int hang = Math.min(CaveShapes.cone(d, p.r(), p.length()), roof - floor - 4);
                    for (int k = 1; k <= hang; k++) level.setBlock(m.set(x, roof - k, z), d < 0.6 || wet(s, x, roof - k, z, 0.55) ? weeping : slate, Block.UPDATE_CLIENTS);
                    any |= hang > 0;
                    int up = p.length() < 5 ? 0 : Math.min(CaveShapes.cone(d, p.r() * 0.75, p.length() / 3 + 1), roof - floor - hang - 3);
                    for (int k = 0; k < up; k++) level.setBlock(m.set(x, floor + k, z), slate, Block.UPDATE_CLIENTS);
                }
        }
        return any;
    }

    /** Whether the wet runs down the rock at (x, y, z): upright streaks, about {@code share} of it. */
    private static boolean wet(CaveSites.Site s, int x, int y, int z, double share) {
        return 0.5 + 0.7 * CaveWalls.n(s, x, y / 6, z, 2.4, 8) < share;
    }

    /** How far up from the room's roof the way in is looked at for the fall, blocks. */
    private static final int WAY = 28;

    /**
     * The column {x, z} the tears fall down from the horn's tip to the pools: over a pool, where the least rock of the winding
     * way in stands in it. Null where no pool lies under the way in, or falls are off. Pure.
     */
    static int[] weep(CaveSites.Site s) {
        if (!UnderConfig.grottoWeepFalls()) return null;
        int[] best = null;
        int least = Integer.MAX_VALUE;
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                int x = s.sx() + dx, z = s.sz() + dz;
                if (cell(s, x, z).kind() != Kind.POOL) continue;
                int rock = dx * dx + dz * dz;
                for (int y = s.top() - 3; y < s.top() + WAY; y++) if (!CaveSites.inShaft(s, x, y, z, 0)) rock += 4;
                if (rock < least) {
                    least = rock;
                    best = new int[] {x, z};
                }
            }
        return best;
    }

    /**
     * The Weep: tears well out of the horn's tip ({@link CaveLandmarks#hornTip}), fall down the way in and into the pools. The
     * one source sits in the stone, closed in on its sides, so the fall is a single running column that heals itself; it
     * lifts players like any sealed tear-fall and carries everything else down. The three by three round it are cleared so nobody catches on a ledge.
     */
    private static boolean weepFall(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        int[] w = weep(s);
        if (w == null || w[0] + 1 < x0 || w[0] - 1 > x0 + 15 || w[1] + 1 < z0 || w[1] - 1 > z0 + 15) return false;
        BlockPos tip = CaveLandmarks.hornTip(s);
        if (tip == null) return false;
        BlockState air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), weeping = ModUnder.WEEPING_STONE.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = Math.max(x0, w[0] - 1); x <= Math.min(x0 + 15, w[0] + 1); x++)
            for (int z = Math.max(z0, w[1] - 1); z <= Math.min(z0 + 15, w[1] + 1); z++) {
                boolean middle = x == w[0] && z == w[1];
                for (int y = s.top() - 3; y < tip.getY() - (middle ? 0 : 3); y++)
                    if (!level.getBlockState(m.set(x, y, z)).isAir()) level.setBlock(m, air, Block.UPDATE_CLIENTS);
                if (Math.abs(x - w[0]) + Math.abs(z - w[1]) <= 1) for (int y = tip.getY(); y <= tip.getY() + 1; y++) level.setBlock(m.set(x, y, z), weeping, Block.UPDATE_CLIENTS);
            }
        if (w[0] < x0 || w[0] > x0 + 15 || w[1] < z0 || w[1] > z0 + 15) return true;
        int y = tip.getY() - 1;
        while (y > s.floor() - 1 && level.getBlockState(m.set(w[0], y, w[1])).isAir()) y--;
        if (!level.getBlockState(m).is(ModFluids.VOID_TEARS_BLOCK.get())) return true; // the island's rock stands higher here than the stair: no pool to fall into
        BlockState tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState(), falling = tears.setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 8);
        for (int k = y + 1; k < tip.getY(); k++) level.setBlock(m.set(w[0], k, w[1]), falling, Block.UPDATE_CLIENTS);
        level.setBlock(tip, tears, Block.UPDATE_CLIENTS);
        return true;
    }

    /** A ring of Weeping Stone round the Weep's mouth on the island top. */
    private static boolean weepRim(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        BlockState weeping = ModUnder.WEEPING_STONE.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        any |= CaveWalls.crags(level, s, x0, z0, weeping, null);
        any |= CaveLandmarks.place(level, s, x0, z0);
        int r = (int) Math.ceil(s.kind().mouthR() * 1.3 + 4);
        for (int x = Math.max(x0, s.sx() - r); x < Math.min(x0 + 16, s.sx() + r + 1); x++)
            for (int z = Math.max(z0, s.sz() - r); z < Math.min(z0 + 16, s.sz() + r + 1); z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                if (top <= s.top() + 2) continue;
                if (CaveSites.inShaft(s, x, top, z, 0) || !CaveSites.inShaft(s, x, top, z, 1.6)) continue;
                if (!level.getBlockState(m.set(x, top, z)).isSolidRender(level, m)) continue;
                level.setBlock(m, weeping, Block.UPDATE_CLIENTS);
                any = true;
            }
        return any;
    }

    /**
     * Where the Cistern lies, {mark, urn}, or null: in the riser of the first terrace, under one of the lowest lip's falls
     * or as near one as it can with both blocks in one chunk. Pure, so every chunk agrees whose it is.
     */
    @Nullable
    public static BlockPos[] cisternSpot(CaveSites.Site s) {
        int y = s.floor(), falls = Math.max(1, UnderConfig.grottoCascades());
        for (int off = 0; off < 12; off++)
            for (int i = 0; i < falls; i++) {
                double a = cisternAngle(s) + i * Math.PI * 2 / falls + (off + 1) / 2 * (off % 2 == 0 ? -0.15 : 0.15);
                Direction out = Direction.getNearest(Math.cos(a), 0, Math.sin(a));
                for (int d = 1; d < s.rx(); d++) {
                    BlockPos mark = new BlockPos(s.x() + (int) Math.round(Math.cos(a) * d), y, s.z() + (int) Math.round(Math.sin(a) * d));
                    if (!stands(s, mark)) continue;
                    BlockPos urn = mark.relative(out);
                    boolean shut = !stands(s, mark.relative(out.getOpposite())) && mark.getX() >> 4 == urn.getX() >> 4 && mark.getZ() >> 4 == urn.getZ() >> 4;
                    for (Direction q : Direction.Plane.HORIZONTAL) shut &= stands(s, urn.relative(q));
                    if (shut) return new BlockPos[] {mark, urn};
                    break;
                }
            }
        return null;
    }

    /** Whether the plan has rock at {@code p}, on the stair's floor, and over it. */
    private static boolean stands(CaveSites.Site s, BlockPos p) {
        Cell c = cell(s, p.getX(), p.getZ());
        return c.kind() != Kind.OUTSIDE && c.top() > p.getY();
    }

    /** The Cistern cache: a Polished Void Slate mark at {@link #cisternSpot}, the sealed pot behind it. */
    private static void cistern(WorldGenLevel level, CaveSites.Site s, int x0, int z0, RandomSource r) {
        BlockPos[] at = cisternSpot(s);
        if (at == null || at[0].getX() >> 4 != x0 >> 4 || at[0].getZ() >> 4 != z0 >> 4) return;
        // the floor may have risen over the plan, but for the mark to be seen it must still be open in front
        if (!SeamCaches.stone(level, at[0]) || !SeamCaches.stone(level, at[1])) return;
        BlockPos in = at[0].subtract(at[1]);
        if (level.getBlockState(at[0].offset(in)).isSolidRender(level, at[0].offset(in))) return;
        for (Direction d : Direction.values()) if (!at[1].relative(d).equals(at[0]) && !stoneOrUndressed(level, s, at[1].relative(d), x0, z0)) return;
        level.setBlock(at[0], ModGround.POLISHED_VOID_SLATE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        SeamCaches.seal(level, at[1], Direction.getNearest(in.getX(), 0, in.getZ()), r, CISTERN);
    }

    /** Solid now, or in a neighbouring chunk whose part of the stair the plan has yet to put there. */
    private static boolean stoneOrUndressed(WorldGenLevel level, CaveSites.Site s, BlockPos p, int x0, int z0) {
        return level.getBlockState(p).isSolidRender(level, p) || (p.getX() >> 4 != x0 >> 4 || p.getZ() >> 4 != z0 >> 4) && stands(s, p);
    }

    /** {@code frogsMin..Max} Tear Frogs on the stair's pools, in the host's colour; grotto frogs never fade. */
    private static void frogs(WorldGenLevel level, CaveSites.Site s, RandomSource r, EndZones.Zone host) {
        int lo = UnderConfig.grottoFrogsMin(), n = lo + r.nextInt(UnderConfig.grottoFrogsMax() - lo + 1);
        TearFrog.Colour colour = colour(host);
        for (int i = 0; i < n; i++) {
            int x = (s.x() & ~15) + r.nextInt(16), z = (s.z() & ~15) + r.nextInt(16);
            Cell c = cell(s, x, z);
            if (c.kind() != Kind.RIM && c.kind() != Kind.POOL || !level.getBlockState(new BlockPos(x, c.top() + 2, z)).isAir()) continue;
            TearFrog f = ModTearPond.TEAR_FROG.get().create(level.getLevel());
            if (f == null) continue;
            f.moveTo(x + 0.5, c.top() + 2, z + 0.5, r.nextFloat() * 360, 0);
            f.finalizeSpawn(level, level.getCurrentDifficultyAt(f.blockPosition()), MobSpawnType.STRUCTURE, null);
            f.setColour(colour);
            f.setPersistenceRequired();
            level.addFreshEntityWithPassengers(f);
        }
    }
}
