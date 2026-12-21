package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.crawler.SeamCaches;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Dresses a Lantern Hollow (plan Dec 21) inside the dome {@link CaveSites} cut: Moth Roosts hung from the ceiling (full
 * and lit where the dragons around give life; one in three holding a single moth where they are gone, with Seam
 * Crawlers under the dark ones), a chorus garden on Chorus Litter under the flue (withered to litter when quiet), a
 * sealed niche cache in the wall, and the flue's mouth overgrown: a ragged rim of Chorus Litter (Duskcaps in the
 * Duskcap Forest), the moths' extra chorus round it and vines hanging down the flue's walls.
 *
 * <p>Each chunk writes only its own columns, from per-site seeded choices. Thread safe: works on the WorldGenLevel it is given.
 */
public class LanternHollowFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceKey<LootTable> NICHE = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("chests/lantern_niche"));

    /** Hollows dressed so far (smoke diagnostics; never read by world gen). */
    public static final java.util.concurrent.ConcurrentLinkedDeque<BlockPos> DRESSED = new java.util.concurrent.ConcurrentLinkedDeque<>();

    public LanternHollowFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }

    private static boolean in(int x, int z, int x0, int z0) {
        return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return false;
        WorldGenLevel level = ctx.level();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.LANTERN_HOLLOW);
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
        boolean alive = EndBiomes.potential(l, s.x(), s.z()) >= UnderConfig.lanternAlivePotential();
        EndZones.Zone host = EndBiomes.zone(l, s.x(), s.z());
        boolean any = mouth(level, s, x0, z0, host);
        double reach = Math.max(s.rx(), s.rz()) * 1.2 + 2;
        if (x0 + 16 < s.x() - reach || x0 > s.x() + reach || z0 + 16 < s.z() - reach || z0 > s.z() + reach) return any;
        any |= garden(level, s, x0, z0, alive, host);
        any |= roosts(level, s, x0, z0, alive, r);
        if (in(s.x(), s.z(), x0, z0)) {
            niche(level, s, r);
            DRESSED.addFirst(new BlockPos(s.x(), s.floor(), s.z()));
            while (DRESSED.size() > 16) DRESSED.pollLast();
        }
        return any;
    }

    /** The chorus garden under the flue: a Chorus Litter patch with chorus plants (alive) or fallen litter (quiet). */
    private static boolean garden(WorldGenLevel level, CaveSites.Site s, int x0, int z0, boolean alive, EndZones.Zone host) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x6A7D3E11L));
        int lo = UnderConfig.gardenRadiusMin(), gr = lo + r.nextInt(UnderConfig.gardenRadiusMax() - lo + 1);
        double[] a = CaveSites.axis(s, s.floor());
        int gx = (int) Math.floor(a[0]), gz = (int) Math.floor(a[1]);
        BlockState litterBlock = ModChorus.PLAIN_LITTER_SET.block().get().defaultBlockState(), litter = ModChorusWood.CHORUS_LITTER.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int x = Math.max(x0, gx - gr); x <= Math.min(x0 + 15, gx + gr); x++)
            for (int z = Math.max(z0, gz - gr); z <= Math.min(z0 + 15, gz + gr); z++) {
                double d = Math.hypot(x - gx, z - gz);
                long h = mix(s.seed() ^ ((long) x << 32) ^ (z & 0xFFFFFFFFL));
                if (d > gr - (h & 3) * 0.4) continue;
                int y = floorAt(level, m, x, s.floor(), z);
                if (y == Integer.MIN_VALUE) continue;
                level.setBlock(m.set(x, y, z), litterBlock, Block.UPDATE_CLIENTS);
                if (!alive && (h >>> 8 & 3) == 0 && level.getBlockState(m.set(x, y + 1, z)).isAir() && litter.canSurvive(level, m))
                    level.setBlock(m, litter, Block.UPDATE_CLIENTS);
                any = true;
            }
        if (!alive) return any;
        int plo = UnderConfig.gardenPlantsMin(), n = plo + r.nextInt(UnderConfig.gardenPlantsMax() - plo + 1);
        RandomSource grow = RandomSource.create(mix(s.seed() ^ 0x1C0FFEEL));
        for (int i = 0; i < n; i++) {
            double t = r.nextDouble() * Math.PI * 2, d = 1.5 + r.nextDouble() * (gr - 2);
            int x = gx + (int) Math.round(Math.cos(t) * d), z = gz + (int) Math.round(Math.sin(t) * d);
            if (!in(x, z, x0, z0)) continue;
            int y = floorAt(level, m, x, s.floor(), z);
            if (y == Integer.MIN_VALUE) continue;
            level.setBlock(m.set(x, y, z), Blocks.END_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            ChorusFlowerBlock.generatePlant(level, m.set(x, y + 1, z), grow, 6);
        }
        if (host == EndZones.Zone.GROVE && in(gx, gz, x0, z0)) {
            int y = floorAt(level, m, gx, s.floor(), gz);
            BlockState f = ModChorus.UNSTABLE_CHORUS_FLOWER.get().defaultBlockState();
            if (y != Integer.MIN_VALUE) {
                level.setBlock(m.set(gx, y, gz), Blocks.END_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (f.canSurvive(level, m.set(gx, y + 1, gz))) level.setBlock(m, f, Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }

    /** The top solid block under the chamber's open floor at (x, z), or MIN_VALUE where the chamber was not cut. */
    private static int floorAt(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int floor, int z) {
        if (!level.getBlockState(m.set(x, floor + 1, z)).isAir()) return Integer.MIN_VALUE;
        for (int y = floor; y > floor - 4; y--) if (!level.getBlockState(m.set(x, y, z)).isAir()) return y;
        return Integer.MIN_VALUE;
    }

    /** {@code roostsMin..Max} Moth Roosts hung under the ceiling, never over the flue. */
    private static boolean roosts(WorldGenLevel level, CaveSites.Site s, int x0, int z0, boolean alive, RandomSource rr) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x2005751L));
        int lo = UnderConfig.roostsMin(), n = lo + r.nextInt(UnderConfig.roostsMax() - lo + 1), cap = UnderConfig.roostCapacity();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        int crawlers = 0;
        for (int i = 0; i < n; i++) {
            double t = r.nextDouble() * Math.PI * 2, d = 0.2 + r.nextDouble() * 0.6;
            int x = s.x() + (int) Math.round(Math.cos(t) * s.rx() * d), z = s.z() + (int) Math.round(Math.sin(t) * s.rz() * d);
            boolean quietOne = r.nextDouble() < UnderConfig.lanternQuietShare();
            if (!in(x, z, x0, z0)) continue;
            int roof = (int) Math.floor(CaveSites.roofAt(s, x, z));
            if (CaveSites.inShaft(s, x, roof + 1, z, 1)) continue;
            int y = roof + 2;
            while (y > s.floor() + 4 && !level.getBlockState(m.set(x, y, z)).isAir()) y--;
            if (y <= s.floor() + 4 || level.getBlockState(m.set(x, y + 1, z)).isAir()) continue;
            int moths = alive ? cap : quietOne ? 1 : 0;
            level.setBlock(m.set(x, y, z), ModUnder.MOTH_ROOST.get().defaultBlockState().setValue(MothRoostBlock.MOTHS, moths), Block.UPDATE_CLIENTS);
            // World gen never calls onPlace, which starts a placed roost's clock: start it here, or a grown roost never
            // lets its moths up the flue at night nor hatches (the tick is saved with the chunk).
            level.scheduleTick(m.immutable(), ModUnder.MOTH_ROOST.get(), 1 + rr.nextInt(Math.max(1, UnderConfig.roostTickInterval())));
            any = true;
            if (!alive && moths == 0 && crawlers < UnderConfig.lanternQuietCrawlers()) {
                var c = ModCaves.SEAM_CRAWLER.get().create(level.getLevel());
                if (c == null) continue;
                c.moveTo(x + 0.5, y - 1.0, z + 0.5, rr.nextFloat() * 360, 0);
                c.finalizeSpawn(level, level.getCurrentDifficultyAt(c.blockPosition()), MobSpawnType.STRUCTURE, null);
                c.setPersistenceRequired();
                level.addFreshEntityWithPassengers(c);
                crawlers++;
            }
        }
        return any;
    }

    /** The niche cache: behind a Chorus Litter Bricks mark in the first rock outward from the middle at floor height, at the site's seeded angle. */
    private static void niche(WorldGenLevel level, CaveSites.Site s, RandomSource r) {
        double a = ((s.seed() >>> 16) & 0xFFFF) / 65536.0 * Math.PI * 2;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int y = s.floor() + 1;
        Direction out = Direction.getNearest(Math.cos(a), 0, Math.sin(a));
        for (int d = 1; d < s.rx() * 1.3; d++) {
            int x = s.x() + (int) Math.round(Math.cos(a) * d), z = s.z() + (int) Math.round(Math.sin(a) * d);
            if ((x >> 4) != (s.x() >> 4) || (z >> 4) != (s.z() >> 4)) return;
            if (level.getBlockState(m.set(x, y, z)).isAir()) continue;
            BlockPos mark = m.immutable(), pot = mark.relative(out);
            if ((pot.getX() >> 4) != (s.x() >> 4) || (pot.getZ() >> 4) != (s.z() >> 4) || !SeamCaches.sealable(level, pot, mark)) return;
            level.setBlock(mark, ModChorus.PLAIN_LITTER_SET.bricks().get().defaultBlockState(), Block.UPDATE_CLIENTS);
            SeamCaches.seal(level, pot, out.getOpposite(), r, NICHE);
            return;
        }
    }

    /**
     * The flue's mouth on the island top: its lip edged raggedly with Chorus Litter (lit Duskcaps in the Duskcap Forest),
     * the moths' extra chorus within {@code mouthChorusRange}, and vines hanging down the flue's walls from the lip.
     */
    private static boolean mouth(WorldGenLevel level, CaveSites.Site s, int x0, int z0, EndZones.Zone host) {
        int range = UnderConfig.mouthChorusRange();
        double mr = s.kind().mouthR();
        double[] a = CaveSites.axis(s, s.top() + 20);
        int ax = (int) Math.floor(a[0]), az = (int) Math.floor(a[1]), rr = (int) Math.ceil(mr + 2 + range);
        if (x0 + 16 < ax - rr || x0 > ax + rr || z0 + 16 < az - rr || z0 > az + rr) return false;
        BlockState rim = host == EndZones.Zone.MUSHROOM ? ModPatchBiomes.DUSKCAP.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.patchbiome.DuskcapBlock.LIT, true)
                : ModChorus.PLAIN_LITTER_SET.block().get().defaultBlockState();
        double share = UnderConfig.mouthLitterShare();
        int vine = UnderConfig.flueVineLength();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                if (top <= s.top() + 4) continue;
                long h = mix(s.seed() ^ 0x11BL ^ ((long) x << 32) ^ (z & 0xFFFFFFFFL));
                boolean open = CaveSites.inShaft(s, x, top, z, 0);
                if (open) continue;
                // the lip: solid ground just outside the flue
                if (CaveSites.inShaft(s, x, top, z, 2.2) && (h & 1023) / 1024.0 < share && level.getBlockState(m.set(x, top, z)).isSolidRender(level, m)) {
                    level.setBlock(m, rim, Block.UPDATE_CLIENTS);
                    any = true;
                }
                // vines down the flue's wall from this lip column, on the face toward the flue
                if (vine > 0 && CaveSites.inShaft(s, x, top - 1, z, 1.2))
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int nx = x + d.getStepX(), nz = z + d.getStepZ();
                        if (!in(nx, nz, x0, z0) || (h >>> 12 & 1) == 0) continue;
                        int len = 1 + (int) ((h >>> 16) % vine);
                        for (int y = top - 1, k = 0; k < len; y--, k++) {
                            if (!level.getBlockState(m.set(nx, y, nz)).isAir() || !level.getBlockState(new BlockPos(x, y, z)).isSolidRender(level, new BlockPos(x, y, z))) break;
                            level.setBlock(m, Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(d.getOpposite()), true), Block.UPDATE_CLIENTS);
                            any = true;
                        }
                        break;
                    }
            }
        // the moths' extra chorus round the mouth
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x40C7L));
        RandomSource grow = RandomSource.create(mix(s.seed() ^ 0x40C8L));
        int n = UnderConfig.mouthChorusPlants();
        for (int i = 0; i < n; i++) {
            double t = r.nextDouble() * Math.PI * 2, d = mr + 2 + r.nextDouble() * range;
            int x = ax + (int) Math.round(Math.cos(t) * d), z = az + (int) Math.round(Math.sin(t) * d);
            if (!in(x, z, x0, z0)) continue;
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            if (top <= s.top() + 4 || !level.getBlockState(m.set(x, top, z)).is(Blocks.END_STONE) || !level.getBlockState(m.set(x, top + 1, z)).isAir()) continue;
            ChorusFlowerBlock.generatePlant(level, m.set(x, top + 1, z), grow, 6);
            any = true;
        }
        return any;
    }
}
