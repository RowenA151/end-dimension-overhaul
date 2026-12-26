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
        for (CaveSites.Site s : here) {
            any |= io.github.rowena151.endoverhaul.stray.StrayDoors.passage(level, s, x0, z0);
            var door = io.github.rowena151.endoverhaul.stray.StrayDoors.find(level, s, x0, z0); // on the bare floor, before anything grows on it
            any |= dress(level, l, s, x0, z0, ctx.random());
            any |= io.github.rowena151.endoverhaul.stray.StrayDoors.build(level, s, door);
        }
        return any;
    }

    private static boolean dress(WorldGenLevel level, ClusterLattice l, CaveSites.Site s, int x0, int z0, RandomSource r) {
        boolean alive = EndBiomes.potential(l, s.x(), s.z()) >= UnderConfig.lanternAlivePotential();
        EndZones.Zone host = EndBiomes.zone(l, s.x(), s.z());
        boolean any = mouth(level, s, x0, z0, host) | CaveLandmarks.place(level, s, x0, z0);
        double reach = Math.max(s.rx(), s.rz()) * 1.2 + 2;
        if (x0 + 16 < s.x() - reach || x0 > s.x() + reach || z0 + 16 < s.z() - reach || z0 > s.z() + reach) return any;
        CaveWalls.paint(level, s, x0, z0);
        any |= garden(level, s, x0, z0, alive, host);
        any |= roots(level, s, x0, z0);
        any |= roosts(level, s, x0, z0, alive, r);
        any |= rootlets(level, s, x0, z0);
        any |= sacs(level, s, x0, z0, alive ? UnderConfig.lanternAliveSacs() : UnderConfig.lanternQuietSacs());
        any |= cocoons(level, s, x0, z0, alive);
        BlockPos niche = nichePoint(s);
        if (in(niche.getX(), niche.getZ(), x0, z0)) any |= niche(level, s, r);
        if (UnderConfig.flueVine() && in(s.sx(), s.sz(), x0, z0)) any |= FlueVine.place(level, s, r);
        if (in(s.x(), s.z(), x0, z0)) {
            DRESSED.addFirst(new BlockPos(s.x(), s.floor(), s.z()));
            while (DRESSED.size() > 16) DRESSED.pollLast();
        }
        return any;
    }

    /**
     * The chorus garden under the flue, spread over the floor: a ragged Chorus Litter bed out to {@code gardenFloorShare}
     * of the dome (at least {@code gardenRadiusMin..Max}) with a broken fringe, fallen litter strewn over it, chorus plants
     * spaced through it and a few small litter patches with a plant each out toward the walls (lit Duskcaps among it,
     * most in the Duskcap Forest). Quiet, the plants are gone and the litter lies thicker.
     */
    private static boolean garden(WorldGenLevel level, CaveSites.Site s, int x0, int z0, boolean alive, EndZones.Zone host) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x6A7D3E11L));
        int lo = UnderConfig.gardenRadiusMin(), roll = lo + r.nextInt(UnderConfig.gardenRadiusMax() - lo + 1);
        double gr = Math.max(roll, UnderConfig.gardenFloorShare() * Math.min(s.rx(), s.rz()));
        double[] a = CaveSites.axis(s, s.floor());
        int gx = (int) Math.floor(a[0]), gz = (int) Math.floor(a[1]);
        BlockState litterBlock = ModChorus.PLAIN_LITTER_SET.block().get().defaultBlockState(), litter = ModChorusWood.CHORUS_LITTER.get().defaultBlockState();
        double strew = UnderConfig.gardenLitterShare() * (alive ? 1 : 2);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        // the patches out on the floor: {x, z, radius}
        int plo = UnderConfig.gardenPatchesMin(), np = plo + r.nextInt(UnderConfig.gardenPatchesMax() - plo + 1);
        int[][] patches = new int[np][];
        for (int i = 0; i < np; i++) {
            double t = (i + 0.2 + r.nextDouble() * 0.6) * Math.PI * 2 / Math.max(1, np) + s.ph(), d = gr + 2.5 + r.nextDouble() * Math.max(1, s.rx() * 0.75 - gr - 2.5);
            patches[i] = new int[] {s.x() + (int) Math.round(Math.cos(t) * d), s.z() + (int) Math.round(Math.sin(t) * d), 2 + r.nextInt(2)};
        }
        int reach = (int) Math.ceil(Math.max(s.rx(), s.rz()) * 1.1);
        for (int x = Math.max(x0, s.x() - reach); x <= Math.min(x0 + 15, s.x() + reach); x++)
            for (int z = Math.max(z0, s.z() - reach); z <= Math.min(z0 + 15, s.z() + reach); z++) {
                long h = mix(s.seed() ^ ((long) x << 32) ^ (z & 0xFFFFFFFFL));
                double t = Math.atan2(z - gz, x - gx);
                double edge = gr * (1 + 0.16 * Math.sin(3 * t + s.ph()) + 0.09 * Math.sin(7 * t + 2 * s.ph())) - (h & 3) * 0.35;
                double d = Math.hypot(x - gx, z - gz);
                boolean bed = d <= edge, fringe = !bed && d <= edge + 2.2 && ((h >>> 4) & 3) < (d <= edge + 1.1 ? 2 : 1);
                for (int[] p : patches)
                    if (!bed && Math.hypot(x - p[0], z - p[1]) <= p[2] - ((h >>> 6) & 1) * 0.6) bed = true;
                if (!bed && !fringe) continue;
                int y = floorAt(level, m, x, s.floor(), z);
                if (y == Integer.MIN_VALUE || ofNiche(level.getBlockState(m.set(x, y, z)))) continue;
                level.setBlock(m.set(x, y, z), litterBlock, Block.UPDATE_CLIENTS);
                any = true;
                if (((h >>> 10) & 1023) / 1024.0 < strew && level.getBlockState(m.set(x, y + 1, z)).isAir() && litter.canSurvive(level, m))
                    level.setBlock(m, litter, Block.UPDATE_CLIENTS);
                else if ((h >>> 20 & 1023) / 1024.0 < UnderConfig.gardenDuskcapShare() * (host == EndZones.Zone.MUSHROOM ? 2 : 1) && level.getBlockState(m.set(x, y + 1, z)).isAir()) {
                    BlockState cap = ModPatchBiomes.DUSKCAP.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.patchbiome.DuskcapBlock.LIT, true);
                    if (cap.canSurvive(level, m)) level.setBlock(m, cap, Block.UPDATE_CLIENTS);
                }
            }
        if (!alive) return any;
        // chorus plants: spaced through the bed, then one on each patch
        int lop = UnderConfig.gardenPlantsMin(), n = lop + r.nextInt(UnderConfig.gardenPlantsMax() - lop + 1), gap = UnderConfig.gardenPlantSpacing();
        RandomSource grow = RandomSource.create(mix(s.seed() ^ 0x1C0FFEEL));
        java.util.List<int[]> spots = new java.util.ArrayList<>();
        for (int i = 0; i < n * 6 && spots.size() < n; i++) {
            double t = r.nextDouble() * Math.PI * 2, d = 1.5 + Math.sqrt(r.nextDouble()) * Math.max(0.5, gr - 2);
            int x = gx + (int) Math.round(Math.cos(t) * d), z = gz + (int) Math.round(Math.sin(t) * d);
            boolean clear = true;
            for (int[] q : spots) if (Math.abs(q[0] - x) < gap && Math.abs(q[1] - z) < gap) clear = false;
            if (clear) spots.add(new int[] {x, z});
        }
        for (int[] p : patches) spots.add(new int[] {p[0], p[1]});
        int fx = gx; // the Grove's own flower, in the middle but beside the vine
        while (FlueVine.near(s, fx, gz)) fx += fx < s.sx() ? -1 : 1;
        if (host == EndZones.Zone.GROVE) for (int[] q : java.util.List.copyOf(spots)) if (Math.abs(q[0] - fx) <= 1 && Math.abs(q[1] - gz) <= 1) spots.remove(q);
        java.util.Map<BlockPos, BlockState> hung = hung(level, s, x0, z0, m);
        for (int[] q : spots) {
            int x = q[0], z = q[1];
            if (!in(x, z, x0, z0) || FlueVine.near(s, x, z)) continue;
            int y = floorAt(level, m, x, s.floor(), z);
            if (y == Integer.MIN_VALUE) continue;
            level.setBlock(m.set(x, y, z), Blocks.END_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (!level.getBlockState(m.set(x, y + 1, z)).isAir()) level.setBlock(m, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            ChorusFlowerBlock.generatePlant(level, m.set(x, y + 1, z), grow, 6);
            hung.forEach((at, roost) -> {
                if (level.getBlockState(at) != roost) level.setBlock(at, roost, Block.UPDATE_CLIENTS);
            });
            if (UnderConfig.gardenOpenFlowers()) open(level, x, y + 1, z, m);
        }
        if (host == EndZones.Zone.GROVE && in(fx, gz, x0, z0)) {
            int y = floorAt(level, m, fx, s.floor(), gz);
            BlockState f = ModChorus.UNSTABLE_CHORUS_FLOWER.get().defaultBlockState();
            if (y != Integer.MIN_VALUE) {
                level.setBlock(m.set(fx, y, gz), Blocks.END_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (f.canSurvive(level, m.set(fx, y + 1, gz))) level.setBlock(m, f, Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }

    /**
     * {@code rootsMin..Max} great chorus roots, broken through the roof round the flue and arching down along the dome to
     * grip the floor by the walls, some forking.
     */
    private static boolean roots(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x4007500L));
        int lo = UnderConfig.lanternRootsMin(), n = lo + r.nextInt(UnderConfig.lanternRootsMax() - lo + 1);
        double thick = UnderConfig.lanternRootThickness(), cx = s.x() + 0.5, cz = s.z() + 0.5;
        BlockState wood = ModChorusWood.CHORUS_WOOD.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean[] any = {false};
        CaveShapes.Visitor put = (x, y, z, t, d) -> {
            if (CaveSites.inShaft(s, x, y, z, 1) || !level.getBlockState(m.set(x, y, z)).isAir()) return;
            level.setBlock(m, wood, Block.UPDATE_CLIENTS);
            any[0] = true;
        };
        for (int i = 0; i < n; i++) {
            double a = (i + 0.5 * r.nextDouble()) * Math.PI * 2 / n + s.ph(), b = a + (r.nextDouble() - 0.5) * 0.7, in = 0.35 + 0.2 * r.nextDouble();
            double[] top = at(s, a, in, 1), foot = {cx + Math.cos(b) * s.rx() * 0.92, s.floor() + CaveSites.rise(s, (int) Math.floor(cx + Math.cos(b) * s.rx() * 0.92), (int) Math.floor(cz + Math.sin(b) * s.rz() * 0.92)) - 1, cz + Math.sin(b) * s.rz() * 0.92};
            double[] bow = {cx + Math.cos(b) * s.rx() * (0.72 + 0.12 * r.nextDouble()), s.floor() + s.h() * (0.55 + 0.25 * r.nextDouble()), cz + Math.sin(b) * s.rz() * 0.78};
            double w = thick * (0.75 + 0.5 * r.nextDouble());
            CaveShapes.limb(top, bow, foot, t -> w * (1.05 - 0.5 * t + (t > 0.85 ? (t - 0.85) * 3 : 0)), x0, z0, put);
            if (r.nextInt(3) != 0) { // a fork off its middle, to the floor nearer in
                double fa = b + (r.nextBoolean() ? 0.4 : -0.4), fd = 0.7 + 0.15 * r.nextDouble();
                double[] from = CaveShapes.bend(top, bow, foot, 0.5), to = {cx + Math.cos(fa) * s.rx() * fd, s.floor() - 1, cz + Math.sin(fa) * s.rz() * fd};
                CaveShapes.limb(from, new double[] {(from[0] + to[0]) / 2, from[1] - 1, (from[2] + to[2]) / 2}, to, t -> w * 0.6 * (1 - 0.3 * t), x0, z0, put);
            }
        }
        return any[0];
    }

    /** Thin rootlets hanging from the roof between the great roots: after the roosts, and never in a roost's column. */
    private static boolean rootlets(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x4007501L));
        double cx = s.x() + 0.5, cz = s.z() + 0.5;
        BlockState twig = ModChorusWood.CHORUS_FENCE.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int i = 0, k = UnderConfig.lanternRootlets(); i < k; i++) {
            double t = r.nextDouble() * Math.PI * 2, d = 0.15 + 0.6 * r.nextDouble();
            int x = (int) Math.floor(cx + Math.cos(t) * s.rx() * d), z = (int) Math.floor(cz + Math.sin(t) * s.rz() * d), len = 1 + r.nextInt(4);
            if (!in(x, z, x0, z0) || CaveSites.inShaft(s, x, s.top(), z, 2)) continue;
            int y = ceiling(level, s, x, z, m);
            if (y == Integer.MIN_VALUE || y - len < s.floor() + 7) continue;
            BlockState over = level.getBlockState(m.set(x, y + 1, z));
            if (over.is(ModUnder.MOTH_ROOST.get()) || over.is(twig.getBlock())) continue;
            for (int j = 0; j < len && level.getBlockState(m.set(x, y - j, z)).isAir(); j++) level.setBlock(m, twig, Block.UPDATE_CLIENTS);
            any = true;
        }
        return any;
    }

    /** A point on the dome's roof, {@code far} of the way out at bearing {@code a}, {@code in} blocks into the rock. */
    private static double[] at(CaveSites.Site s, double a, double far, double in) {
        double x = s.x() + 0.5 + Math.cos(a) * s.rx() * far, z = s.z() + 0.5 + Math.sin(a) * s.rz() * far;
        return new double[] {x, CaveSites.roofAt(s, (int) Math.floor(x), (int) Math.floor(z)) + in, z};
    }

    /** The age a garden's flowers are set at: their last bloom, which {@link #onCropGrow} holds. */
    private static final int BLOOM = 4;

    /** Opens the flowers of the plant just grown at (x, y, z): vanilla world gen sets them all withered (age 5). */
    private static void open(WorldGenLevel level, int x, int y, int z, BlockPos.MutableBlockPos m) {
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -6; dz <= 6; dz++)
                for (int dy = 0; dy <= 14; dy++) {
                    BlockState b = level.getBlockState(m.set(x + dx, y + dy, z + dz));
                    if (b.is(Blocks.CHORUS_FLOWER) && b.getValue(ChorusFlowerBlock.AGE) == ChorusFlowerBlock.DEAD_AGE)
                        level.setBlock(m, b.setValue(ChorusFlowerBlock.AGE, BLOOM), Block.UPDATE_CLIENTS);
                }
    }

    /** A chorus flower in its last bloom inside a Lantern Hollow neither grows nor withers: the moths keep it open. */
    public static void onCropGrow(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre e) {
        BlockState b = e.getState();
        if (!b.is(Blocks.CHORUS_FLOWER) || b.getValue(ChorusFlowerBlock.AGE) != BLOOM || !UnderConfig.gardenOpenFlowers()) return;
        if (e.getLevel().getBiome(e.getPos()).is(HOLLOW)) e.setResult(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.DO_NOT_GROW);
    }

    private static final ResourceKey<net.minecraft.world.level.biome.Biome> HOLLOW = ResourceKey.create(Registries.BIOME, EndOverhaul.id("lantern_hollow"));

    /** The top solid block under the chamber's open floor at (x, z), or MIN_VALUE where the chamber was not cut. */
    private static int floorAt(WorldGenLevel level, BlockPos.MutableBlockPos m, int x, int floor, int z) {
        // the floor rises a little where the island's underside does (CaveBiomeDensity): look a few blocks over the plan too
        for (int y = floor + CaveSites.Form.MAX_RISE + 1; y > floor - 4; y--)
            if (!level.getBlockState(m.set(x, y, z)).isAir()) return level.getBlockState(m.set(x, y + 1, z)).isAir() ? y : Integer.MIN_VALUE;
        return Integer.MIN_VALUE;
    }

    /**
     * Where a hollow's {@code roostsMin..Max} Moth Roosts hang ({x, z} columns): drawn from the site's seed and kept only
     * where the pure dome says there is ceiling to hang from (never over the flue, at least 7 over the floor, inside the
     * dome) and {@code roostSpacing} from the others, so every chunk agrees on the same full set without reading its
     * neighbours.
     */
    public static java.util.List<int[]> roostSpots(ClusterLattice l, CaveSites.Site s) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x2005751L));
        int lo = UnderConfig.roostsMin(), n = lo + r.nextInt(UnderConfig.roostsMax() - lo + 1), gap = UnderConfig.roostSpacing();
        java.util.List<int[]> out = new java.util.ArrayList<>();
        for (int i = 0; i < n * 12 && out.size() < n; i++) {
            // within 0.75 of the radius: toward the rim the island under the dome thins and the density keeps the
            // chamber solid there (CaveBiomeDensity), so a roost planned out there never hung (Dec 21: 5 of 6, seed 1)
            double t = r.nextDouble() * Math.PI * 2, d = 0.2 + r.nextDouble() * 0.55;
            int x = s.x() + (int) Math.round(Math.cos(t) * s.rx() * d), z = s.z() + (int) Math.round(Math.sin(t) * s.rz() * d);
            int roof = (int) Math.floor(CaveSites.roofAt(s, x, z));
            if (roof - s.floor() - CaveSites.rise(s, x, z) < 7 || !CaveSites.inChamber(s, x, roof - 1, z, 0)) continue;
            if (CaveSites.inShaft(s, x, roof + 1, z, 2) || CaveSites.inShaft(s, x, s.top() - 2, z, 2)) continue;
            // only where the chamber is cut high enough to hang in: under a thin island the floor rises with the
            // island's underside (CaveBiomeDensity), and a roost planned where it nears the roof never hung (Dec 21:
            // 2 of 9 on seed -42). The island's bottom by its height value, as the vanilla shape has it.
            if (l != null) {
                double bottom = io.github.rowena151.endoverhaul.terrain.TallTerrain.vanillaBottom(io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, x, z));
                if (Double.isNaN(bottom) || Math.max(s.floor() + CaveSites.rise(s, x, z), bottom + UnderConfig.caveFloorThickness()) + 7 > roof) continue;
            }
            boolean clear = true;
            for (int[] q : out) if ((q[0] - x) * (q[0] - x) + (q[1] - z) * (q[1] - z) < gap * gap) clear = false;
            if (clear) out.add(new int[] {x, z});
        }
        return out;
    }

    /**
     * Where the roost of planned spot {@code spot} may hang, in order: the spot, then {@code roostPullSteps} points a
     * quarter of the way nearer the hollow's middle each.
     */
    public static java.util.List<int[]> roostCandidates(CaveSites.Site s, int[] spot) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        int steps = UnderConfig.roostPullSteps();
        for (int k = 0; k <= steps; k++) {
            double t = 1 - k * 0.25;
            out.add(new int[] {s.x() + (int) Math.round((spot[0] - s.x()) * t), s.z() + (int) Math.round((spot[1] - s.z()) * t)});
        }
        return out;
    }

    /** The roosts the neighbouring chunks have hung already, with their twigs: a chorus plant's top grows into whatever is over it (Dec 22, seed 77: one took a roost's place). */
    private static java.util.Map<BlockPos, BlockState> hung(WorldGenLevel level, CaveSites.Site s, int x0, int z0, BlockPos.MutableBlockPos m) {
        java.util.Map<BlockPos, BlockState> out = new java.util.HashMap<>();
        for (int[] spot : roostSpots(EndLattice.activeOrNull(), s))
            for (int[] c : roostCandidates(s, spot)) {
                if (Math.abs((c[0] >> 4) - (x0 >> 4)) > 1 || Math.abs((c[1] >> 4) - (z0 >> 4)) > 1) continue;
                for (int y = s.floor(); y <= s.top() + 8; y++) {
                    BlockState b = level.getBlockState(m.set(c[0], y, c[1]));
                    if (b.is(ModUnder.MOTH_ROOST.get()) || b.is(ModChorusWood.CHORUS_FENCE.get())) out.put(m.immutable(), b);
                }
            }
        return out;
    }

    /** The real ceiling over column (x, z): the lowest air with rock over it, looking down from a little over the dome's maths; MIN_VALUE where uncut. */
    private static int ceiling(WorldGenLevel level, CaveSites.Site s, int x, int z, BlockPos.MutableBlockPos m) {
        return ceiling(level, s, x, z, m, false);
    }

    /** The same, looking through the great roots where {@code rootless}. */
    private static int ceiling(WorldGenLevel level, CaveSites.Site s, int x, int z, BlockPos.MutableBlockPos m, boolean rootless) {
        int roof = (int) Math.floor(CaveSites.roofAt(s, x, z));
        for (int yy = Math.min(roof + 6, s.top() + 3); yy > s.floor() + 4; yy--)
            if (open(level.getBlockState(m.set(x, yy, z)), rootless) && !open(level.getBlockState(m.set(x, yy + 1, z)), rootless)) return yy;
        return Integer.MIN_VALUE;
    }

    private static boolean open(BlockState b, boolean rootless) {
        return b.isAir() || rootless && b.is(ModChorusWood.CHORUS_WOOD.get());
    }

    /** The hollow's Moth Roosts ({@link #roostSpots}) in this chunk, each hung from the first ceiling over open air. */
    private static boolean roosts(WorldGenLevel level, CaveSites.Site s, int x0, int z0, boolean alive, RandomSource rr) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x2005752L));
        int cap = UnderConfig.roostCapacity();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        int crawlers = 0;
        for (int[] spot : roostSpots(EndLattice.activeOrNull(), s)) {
            boolean quietOne = r.nextDouble() < UnderConfig.lanternQuietShare();
            // The spot, or where the dome is left uncut over it (the island's real underside lies a few blocks over the
            // estimate roostSpots plans by: Dec 21, seed -42), the first candidate toward the middle under a cut ceiling.
            // An earlier candidate in a neighbouring chunk is read there (features see their neighbours' noise); the
            // chunk holding the first cut candidate hangs it, so each roost is hung once.
            int x = 0, z = 0, y = Integer.MIN_VALUE;
            boolean mine = false;
            for (int[] c : roostCandidates(s, spot)) {
                if (Math.abs((c[0] >> 4) - (x0 >> 4)) > 1 || Math.abs((c[1] >> 4) - (z0 >> 4)) > 1) break; // out of sight: not this chunk's
                // chosen as if no root were there, since a neighbour's may not be yet; hung from what really is over it
                if (ceiling(level, s, c[0], c[1], m, true) == Integer.MIN_VALUE) continue;
                int cy = ceiling(level, s, c[0], c[1], m);
                mine = in(c[0], c[1], x0, z0) && cy != Integer.MIN_VALUE;
                x = c[0];
                z = c[1];
                y = cy;
                break;
            }
            BlockState over = mine ? level.getBlockState(m.set(x, y + 1, z)) : null;
            if (!mine || over.is(ModUnder.MOTH_ROOST.get()) || over.is(ModChorusWood.CHORUS_FENCE.get())) continue; // two spots pulled to one column hang one
            int moths = alive ? cap : quietOne ? 1 : 0;
            // hung on a twig, each at its own height, never nearer the floor than 5
            long hh = mix(s.seed() ^ ((long) x << 32) ^ (z & 0xFFFFFFFFL) ^ 0xD709L);
            int drop = (int) Math.round(UnderConfig.roostDropMax() * (0.2 + 0.8 * ((hh >>> 8 & 1023) / 1023.0))), low = s.floor() + CaveSites.rise(s, x, z) + 5;
            BlockState twig = ModChorusWood.CHORUS_FENCE.get().defaultBlockState();
            for (; drop > 0 && y - 1 >= low && level.getBlockState(m.set(x, y - 1, z)).isAir(); drop--, y--) level.setBlock(m.set(x, y, z), twig, Block.UPDATE_CLIENTS);
            level.setBlock(m.set(x, y, z), ModUnder.MOTH_ROOST.get().defaultBlockState().setValue(MothRoostBlock.MOTHS, moths), Block.UPDATE_CLIENTS);
            // World gen never calls onPlace, which starts a placed roost's clock: start it here, or a grown roost never
            // lets its moths up the flue at night nor hatches (the tick is saved with the chunk).
            level.scheduleTick(m.immutable(), ModUnder.MOTH_ROOST.get(), 1 + rr.nextInt(Math.max(1, UnderConfig.roostTickInterval())));
            any = true;
            if (moths > 0 && (hh >>> 32 & 1023) / 1024.0 < UnderConfig.roostFlutterShare()) flutter(level, new BlockPos(x, y, z), rr);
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

    /**
     * {@code n} Crawler Sacs in the walls, a few blocks over the floor at seeded angles spread round the dome: where the
     * hollow's Seam Crawlers hatch from. Each is the first solid block outward past open air, set by the chunk that holds it.
     */
    private static boolean sacs(WorldGenLevel level, CaveSites.Site s, int x0, int z0, int n) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x5AC5L));
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        double start = r.nextDouble();
        boolean any = false;
        for (int i = 0; i < n; i++) {
            double t = (start + (i + 0.6 * r.nextDouble()) / n) * Math.PI * 2, far = Math.max(s.rx(), s.rz()) * 1.3;
            int y = s.floor() + 2 + r.nextInt(UnderConfig.lanternSacHeight());
            boolean open = false; // only a face onto the room: not a sac buried in a hummock of the floor
            for (double d = Math.min(s.rx(), s.rz()) * 0.5; d < far; d += 0.5) {
                int x = s.x() + (int) Math.floor(Math.cos(t) * d), z = s.z() + (int) Math.floor(Math.sin(t) * d);
                if (Math.abs((x >> 4) - (x0 >> 4)) > 1 || Math.abs((z >> 4) - (z0 >> 4)) > 1) {
                    if (!CaveSites.inChamber(s, x, y, z, 0)) break;
                    open = true; // out of sight: open by the dome's maths
                    continue;
                }
                BlockState b = level.getBlockState(m.set(x, y, z));
                if (b.is(ModCaves.CRAWLER_SAC.get()) || ofNiche(b)) break;
                if (!b.isSolidRender(level, m) || b.is(ModChorusWood.CHORUS_WOOD.get())) { // past a great root: a neighbour's may not be there yet
                    open = true;
                    continue;
                }
                if (!open) continue;
                if (in(x, z, x0, z0)) {
                    level.setBlock(m, ModCaves.CRAWLER_SAC.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                    any = true;
                }
                break;
            }
        }
        return any;
    }

    /** A cocoon planned on the wall {@code out} of the middle, {@code side} blocks to the side of it, at height {@code y}. */
    public record CocoonSpot(Direction out, int side, int y, int stage) {}

    /** The hollow's cocoons as its seed plans them. */
    public static java.util.List<CocoonSpot> cocoonSpots(CaveSites.Site s) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0xC0C0L));
        java.util.List<CocoonSpot> out = new java.util.ArrayList<>();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            boolean here = r.nextDouble() < io.github.rowena151.endoverhaul.config.CocoonConfig.hollowChance();
            CocoonSpot c = new CocoonSpot(d, r.nextInt(-3, 4), s.floor() + 3 + r.nextInt(3), r.nextInt(2));
            if (here) out.add(c);
        }
        return out;
    }

    /**
     * Cocoons the hollow's moths have spun: on each of its four sides, with {@code cocoon.hollowChance}, one on the first
     * wall outward from the middle, a stage or two grown and glowing where there is life. A player who finds one learns
     * what a well-fed moth turns into.
     */
    private static boolean cocoons(WorldGenLevel level, CaveSites.Site s, int x0, int z0, boolean alive) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (CocoonSpot c : cocoonSpots(s)) {
            Direction d = c.out();
            int y = c.y(), side = c.side(), stage = alive ? c.stage() : 0;
            boolean open = false;
            for (int i = 2; i < Math.max(s.rx(), s.rz()) * 1.3 + 2; i++) {
                int x = s.x() + d.getStepX() * i + d.getStepZ() * side, z = s.z() + d.getStepZ() * i + d.getStepX() * side;
                if (Math.abs((x >> 4) - (x0 >> 4)) > 1 || Math.abs((z >> 4) - (z0 >> 4)) > 1) continue; // another chunk's to look at
                if (level.getBlockState(m.set(x, y, z)).isAir()) {
                    open = true;
                    continue;
                }
                boolean wall = level.getBlockState(m).isFaceSturdy(level, m, d.getOpposite());
                BlockPos at = m.relative(d.getOpposite());
                if (open && wall && in(at.getX(), at.getZ(), x0, z0) && level.getBlockState(at.below()).isAir()) {
                    level.setBlock(at, ModUnder.MOTH_COCOON.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.moth.MothCocoonBlock.FACING, d.getOpposite())
                            .setValue(io.github.rowena151.endoverhaul.moth.MothCocoonBlock.STAGE, stage)
                            .setValue(io.github.rowena151.endoverhaul.moth.MothCocoonBlock.LIT, alive), Block.UPDATE_CLIENTS);
                    any = true;
                }
                if (wall) break; // past a stem or a vine, on to the wall
            }
        }
        return any;
    }

    /** A moth out and about by its roost: it stays (nothing else lights the garden's life by day). */
    private static void flutter(WorldGenLevel level, BlockPos roost, RandomSource r) {
        BlockPos at = roost.below(3); // a stem of the garden may stand there
        while (at.getY() < roost.getY() && !level.getBlockState(at).getCollisionShape(level, at).isEmpty()) at = at.above();
        var moth = at.equals(roost) ? null : io.github.rowena151.endoverhaul.registry.ModPrey.CHORUS_MOTH.get().create(level.getLevel());
        if (moth == null) return;
        moth.moveTo(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, r.nextFloat() * 360, 0);
        moth.finalizeSpawn(level, level.getCurrentDifficultyAt(roost), MobSpawnType.STRUCTURE, null);
        MothFlights.setHome(moth, roost);
        moth.setPersistenceRequired();
        level.addFreshEntityWithPassengers(moth);
    }

    /** The niche's mark or urn, which a neighbouring chunk may have set already. */
    private static boolean ofNiche(BlockState b) {
        return b.is(ModChorus.PLAIN_LITTER_SET.bricks().get()) || b.is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get());
    }

    /** Where the wall of the hollow stands that its niche is planned in (pure: every chunk agrees), at the site's seeded angle. */
    public static BlockPos nichePoint(CaveSites.Site s) {
        double a = nicheAngle(s);
        int d = 1;
        while (d < s.rx() * 1.3 && CaveSites.inChamber(s, nicheX(s, a, d), s.floor() + 2, nicheZ(s, a, d), 0)) d++;
        return new BlockPos(nicheX(s, a, d), s.floor() + 1, nicheZ(s, a, d));
    }

    private static double nicheAngle(CaveSites.Site s) {
        return ((s.seed() >>> 16) & 0xFFFF) / 65536.0 * Math.PI * 2;
    }

    private static int nicheX(CaveSites.Site s, double a, int d) {
        return s.x() + (int) Math.round(Math.cos(a) * d);
    }

    private static int nicheZ(CaveSites.Site s, double a, int d) {
        return s.z() + (int) Math.round(Math.sin(a) * d);
    }

    /** How far from its planned point the niche may lie: a feature may write no further than its neighbouring chunks. */
    public static final int NICHE_REACH = 12;

    /**
     * The niche cache: behind a Chorus Litter Bricks mark in the wall, a block or two over the floor, in the first rock
     * that takes it near the planned point (set by that point's chunk).
     */
    private static boolean niche(WorldGenLevel level, CaveSites.Site s, RandomSource r) {
        BlockPos plan = nichePoint(s);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        double wall = Math.hypot(plan.getX() - s.x(), plan.getZ() - s.z());
        for (int i = 0; i < 9; i++) {
            double a = nicheAngle(s) + (i + 1) / 2 * (i % 2 == 0 ? -0.08 : 0.08);
            Direction out = Direction.getNearest(Math.cos(a), 0, Math.sin(a));
            for (int d = (int) wall + 3; d > wall - NICHE_REACH && d > 3; d--) {
                int x = nicheX(s, a, d), z = nicheZ(s, a, d);
                if (Math.max(Math.abs(x - plan.getX()), Math.abs(z - plan.getZ())) > NICHE_REACH) continue;
                int y = floorAt(level, m, x, s.floor(), z);
                if (y == Integer.MIN_VALUE) continue;
                for (int up = 2; up > 0; up--) {
                    BlockPos mark = new BlockPos(x, y + up, z).relative(out), pot = mark.relative(out);
                    if (!level.getBlockState(m.set(x, y + up, z)).isAir() || !SeamCaches.stone(level, mark) || !SeamCaches.sealable(level, pot, mark)) continue;
                    level.setBlock(mark, ModChorus.PLAIN_LITTER_SET.bricks().get().defaultBlockState(), Block.UPDATE_CLIENTS);
                    SeamCaches.seal(level, pot, out.getOpposite(), r, NICHE);
                    return true;
                }
            }
        }
        return false;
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
