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
 * one-deep tear pools on sealed Void Slate, each 2 blocks below the last, toward the middle), Weeping Stone over the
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

    /** What a column of the stair holds: rock to {@code top}, then a rim block, a pool, or open floor. */
    public enum Kind { OUTSIDE, ROCK, RIM, POOL, FLOOR }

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

    /** {@link #base}, with pools that would spill into a lower neighbour turned to rim. */
    public static Cell cell(CaveSites.Site s, int x, int z) {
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
        for (CaveSites.Site s : here) any |= dress(level, l, s, x0, z0, ctx.random());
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
        BlockState froglight = (host == EndZones.Zone.DEEP ? TearFrog.Colour.TEAL : host == EndZones.Zone.GROVE ? TearFrog.Colour.VIOLET : TearFrog.Colour.PALE)
                .froglight().defaultBlockState();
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
                } else if (c.kind() == Kind.POOL) {
                    level.setBlock(m.set(x, c.top() + 1, z), tears, Block.UPDATE_CLIENTS);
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
        if ((s.x() >> 4) == (x0 >> 4) && (s.z() >> 4) == (z0 >> 4)) {
            cistern(level, s, r);
            frogs(level, s, r, host);
            DRESSED.addFirst(new BlockPos(s.x(), s.floor(), s.z()));
            while (DRESSED.size() > 16) DRESSED.pollLast();
        }
        return any;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    /** {@code weepingGrotto.stalactitesMin..Max} Weeping Stone stalactites within 9 blocks of the shaft's foot, from the site's seed. */
    private static boolean stalactites(WorldGenLevel level, CaveSites.Site s, int x0, int z0, BlockState weeping) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x57A1AC717EL));
        int lo = UnderConfig.grottoStalactitesMin(), n = lo + r.nextInt(UnderConfig.grottoStalactitesMax() - lo + 1), len = UnderConfig.grottoStalactiteLength();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 2 + r.nextDouble() * 7;
            int x = s.sx() + (int) Math.round(Math.cos(a) * d), z = s.sz() + (int) Math.round(Math.sin(a) * d), l = 1 + r.nextInt(len);
            if (x < x0 || x >= x0 + 16 || z < z0 || z >= z0 + 16 || base(s, x, z).kind() == Kind.ROCK || base(s, x, z).kind() == Kind.OUTSIDE) continue;
            if (CaveSites.inShaft(s, x, (int) CaveSites.roofAt(s, x, z) + 1, z, 0)) continue;
            int roof = (int) Math.floor(CaveSites.roofAt(s, x, z));
            if (level.getBlockState(m.set(x, roof + 1, z)).isAir()) continue;
            level.setBlock(m, weeping, Block.UPDATE_CLIENTS);
            int floorTop = cell(s, x, z).top() + 2;
            for (int k = 0; k < l && roof - k > floorTop + 1; k++)
                if (level.getBlockState(m.set(x, roof - k, z)).isAir()) level.setBlock(m, weeping, Block.UPDATE_CLIENTS);
            any = true;
        }
        return any;
    }

    /** A ring of Weeping Stone round the Weep's mouth on the island top. */
    private static boolean weepRim(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        BlockState weeping = ModUnder.WEEPING_STONE.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        any |= CaveWalls.crags(level, s, x0, z0, weeping, null);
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

    /** The Cistern cache: a Polished Void Slate mark in the riser of the first terrace, the sealed pot behind it. */
    private static void cistern(WorldGenLevel level, CaveSites.Site s, RandomSource r) {
        double a = (s.seed() & 0xFFFF) / 65536.0 * Math.PI * 2;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int y = s.floor();
        for (int d = 1; d < s.rx(); d++) {
            int x = s.x() + (int) Math.round(Math.cos(a) * d), z = s.z() + (int) Math.round(Math.sin(a) * d);
            if ((x >> 4) != (s.x() >> 4) || (z >> 4) != (s.z() >> 4)) return;
            if (level.getBlockState(m.set(x, y, z)).isAir() || !level.getFluidState(m).isEmpty()) continue;
            Direction out = Direction.getNearest(Math.cos(a), 0, Math.sin(a));
            BlockPos mark = m.immutable(), pot = mark.relative(out);
            if ((pot.getX() >> 4) != (s.x() >> 4) || (pot.getZ() >> 4) != (s.z() >> 4) || !SeamCaches.sealable(level, pot, mark)) return;
            level.setBlock(mark, ModGround.POLISHED_VOID_SLATE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            SeamCaches.seal(level, pot, out.getOpposite(), r, CISTERN);
            return;
        }
    }

    /** {@code frogsMin..Max} Tear Frogs on the stair's pools, in the host's colour; grotto frogs never fade. */
    private static void frogs(WorldGenLevel level, CaveSites.Site s, RandomSource r, EndZones.Zone host) {
        int lo = UnderConfig.grottoFrogsMin(), n = lo + r.nextInt(UnderConfig.grottoFrogsMax() - lo + 1);
        TearFrog.Colour colour = host == EndZones.Zone.DEEP ? TearFrog.Colour.TEAL : host == EndZones.Zone.GROVE ? TearFrog.Colour.VIOLET : TearFrog.Colour.PALE;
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
