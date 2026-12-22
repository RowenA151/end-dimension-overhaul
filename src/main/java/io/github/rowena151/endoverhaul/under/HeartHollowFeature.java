package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.chorus.Driftvine;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.SplittableRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Dresses a Heart Hollow (plan Dec 21) inside the chamber {@link CaveSites} cut: the Heart Tree (a Heartvein trunk floor
 * to roof, thicker at foot and crown, roots over the floor and branches across the roof) with its cradle low in it ({@code cradleHeight}) (a
 * basket of corner ribs on lamp-lit feet and a lamp-lit lintel, open on all four sides and underneath, holding a natural
 * Dragon Heart on a one-block stem so it shows from the chamber floor)
 * and Pulse Pods on its trunk, a sealed tear pool with
 * Tear Frogs, Breathblooms on the floor, Driftvines from the roof, and Heartvein arches round the vent's mouth.
 *
 * <p>Every piece comes from the site's seed and each chunk writes only its own columns. Thread safe.
 */
public class HeartHollowFeature extends Feature<NoneFeatureConfiguration> {
    /** Hollows dressed so far, by their cradle (smoke diagnostics; never read by world gen). */
    public static final java.util.concurrent.ConcurrentLinkedDeque<BlockPos> DRESSED = new java.util.concurrent.ConcurrentLinkedDeque<>();

    public HeartHollowFeature() {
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
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.HEART_HOLLOW);
        if (k < 0) return false;
        Set<CaveSites.Site> here = new LinkedHashSet<>();
        for (int[] c : new int[][] {{x0, z0}, {x0 + 15, z0}, {x0, z0 + 15}, {x0 + 15, z0 + 15}}) {
            CaveSites.Site s = sites.near(k, c[0], c[1]);
            if (s != null) here.add(s);
        }
        boolean any = false;
        for (CaveSites.Site s : here) any |= dress(level, s, x0, z0, ctx.random());
        return any;
    }

    private static BlockState vein(Direction.Axis axis) {
        return HeartveinBlock.living(ModUnder.HEARTVEIN.get()).setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static boolean dress(WorldGenLevel level, CaveSites.Site s, int x0, int z0, RandomSource r) {
        boolean any = arches(level, s, x0, z0);
        double reach = Math.max(s.rx(), s.rz()) * 1.2 + 4;
        if (x0 + 16 < s.x() - reach || x0 > s.x() + reach || z0 + 16 < s.z() - reach || z0 > s.z() + reach) return any;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        CaveWalls.paint(level, s, x0, z0);
        if (in(s.x(), s.z(), x0, z0) && CaveBiomeDensity.openFloor(level, s, s.x(), s.z(), m) == Integer.MIN_VALUE) return any; // not cut here
        tree(level, s, x0, z0, m);
        pods(level, s, x0, z0, m);
        pool(level, s, x0, z0, r, m);
        blooms(level, s, x0, z0, m);
        vines(level, s, x0, z0, r, m);
        return true;
    }

    /** The top open y under the roof in column (x, z), from the floor up, or MIN_VALUE. */
    private static int under(WorldGenLevel level, CaveSites.Site s, int x, int z, BlockPos.MutableBlockPos m) {
        int y = CaveBiomeDensity.openFloor(level, s, x, z, m);
        if (y == Integer.MIN_VALUE) return y;
        while (y < s.top() + 2 && level.getBlockState(m.set(x, y + 1, z)).isAir()) y++;
        return y >= s.top() + 2 ? Integer.MIN_VALUE : y;
    }

    /** The Heart Tree: trunk, cradle, roots and branches. */
    private static void tree(WorldGenLevel level, CaveSites.Site s, int x0, int z0, BlockPos.MutableBlockPos m) {
        BlockPos cradle = HeartHollows.cradle(s);
        int yc = cradle.getY();
        double R = UnderConfig.heartTrunkRadius();
        BlockState up = vein(Direction.Axis.Y), lamp = ModTearPond.VIOLET_FROGLIGHT.get().defaultBlockState();
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++) {
                int x = s.x() + dx, z = s.z() + dz;
                if (!in(x, z, x0, z0)) continue;
                int f = CaveBiomeDensity.openFloor(level, s, x, z, m);
                if (f == Integer.MIN_VALUE) continue;
                // where the floor rises over the cradle's foot the tree is set into it: the cradle keeps its planned height
                int base = Math.min(f, yc - 1);
                int roof = under(level, s, x, z, m);
                if (roof == Integer.MIN_VALUE) roof = s.top(); // under the vent's foot: the trunk stops at the dome's top
                double d = Math.hypot(dx, dz);
                for (int y = base; y <= roof; y++) {
                    double foot = Math.max(0, 1 - (y - f) / 4.0), crown = Math.max(0, 1 - (roof - y) / 4.0);
                    double r = R * (1 + 0.9 * foot + 0.9 * crown);
                    boolean ring = Math.max(Math.abs(dx), Math.abs(dz)) == 2 && d <= 2.9;
                    boolean basket = y >= yc && y <= yc + 3;
                    if (basket) {
                        // The cradle: a basket open on all four sides (three-wide windows three high), four corner ribs and a
                        // lintel ring over it, so the Heart shows from anywhere on the floor; lamps at the lintel's corners.
                        boolean inner = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                        boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                        if (inner) {
                            if (dx == 0 && dz == 0 && y == yc) level.setBlock(m.set(x, y, z), ModDomain.DRAGON_HEART.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                            // a pale lamp hung from the trunk right over the Heart: the dark Heart reads against it from below
                            else if (dx == 0 && dz == 0 && y == yc + 3 && UnderConfig.cradleLamps())
                                level.setBlock(m.set(x, y, z), ModTearPond.PALE_FROGLIGHT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                            else level.setBlock(m.set(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                            continue;
                        }
                        if (ring && y == yc + 3)
                            level.setBlock(m.set(x, y, z), corner && UnderConfig.cradleLamps() ? lamp : up, Block.UPDATE_CLIENTS);
                        else if (corner) level.setBlock(m.set(x, y, z), up, Block.UPDATE_CLIENTS);
                        else if (d <= 2.9) level.setBlock(m.set(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        continue;
                    }
                    if (y == yc - 1) {
                        // Under the basket: just the 3x3 plate the Heart needs (HeartHollows.cradled), with no rim round it
                        // to hide the Heart from the floor below; the corner ribs rise from lamp-lit feet.
                        boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                        if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) level.setBlock(m.set(x, y, z), up, Block.UPDATE_CLIENTS);
                        else if (corner) level.setBlock(m.set(x, y, z), UnderConfig.cradleLamps() ? lamp : up, Block.UPDATE_CLIENTS);
                        else if (d <= 2.9) level.setBlock(m.set(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        continue;
                    }
                    if (d <= r) level.setBlock(m.set(x, y, z), up, Block.UPDATE_CLIENTS);
                }
            }
        if (in(cradle.getX(), cradle.getZ(), x0, z0)) {
            DRESSED.addFirst(cradle);
            while (DRESSED.size() > 16) DRESSED.pollLast();
        }
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x4EA27EEL));
        int lo = UnderConfig.heartRootMin(), hi = UnderConfig.heartRootMax();
        int roots = UnderConfig.heartRoots(), branches = UnderConfig.heartBranches();
        for (int i = 0; i < roots + branches; i++) {
            boolean root = i < roots;
            int n = root ? roots : branches, j = root ? i : i - roots;
            double a = (j + 0.3 * r.nextDouble()) * Math.PI * 2 / Math.max(1, n) + s.ph() + (root ? 0 : 0.5);
            int len = lo + r.nextInt(hi - lo + 1);
            for (int kk = 2; kk <= len; kk++) {
                int x = s.x() + (int) Math.round(Math.cos(a) * kk), z = s.z() + (int) Math.round(Math.sin(a) * kk);
                if (!in(x, z, x0, z0)) continue;
                Direction.Axis ax = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? Direction.Axis.X : Direction.Axis.Z;
                if (root) {
                    int f = CaveBiomeDensity.openFloor(level, s, x, z, m);
                    if (f != Integer.MIN_VALUE && !level.getBlockState(m.set(x, f - 1, z)).isAir() && !level.getBlockState(m).is(ModUnder.HEARTVEIN.get()))
                        level.setBlock(m.set(x, f, z), vein(ax), Block.UPDATE_CLIENTS);
                } else {
                    int y = under(level, s, x, z, m);
                    if (y != Integer.MIN_VALUE && y > yc + 4) level.setBlock(m.set(x, y, z), vein(ax), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /**
     * {@code pulsePodsMin..Max} Pulse Pods on the trunk, ripe and unripe, at seeded heights and bearings clear of the cradle:
     * each hangs on the first open side found walking out from the trunk's middle (a pod whose vein lies in the next chunk
     * is left for the tree to sprout later).
     */
    private static void pods(WorldGenLevel level, CaveSites.Site s, int x0, int z0, BlockPos.MutableBlockPos m) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x9D1E5E0DL));
        int lo = UnderConfig.pulsePodsMin(), n = lo + r.nextInt(UnderConfig.pulsePodsMax() - lo + 1);
        int yc = HeartHollows.cradle(s).getY();
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            int y = s.floor() + 2 + r.nextInt(Math.max(1, s.h() - 6));
            int age = r.nextInt(3) == 0 ? 1 : PulsePodBlock.MAX_AGE;
            if (y >= yc - 2 && y <= yc + 4) continue; // the cradle stays clear
            int px = s.x(), pz = s.z();
            for (double d = 0.5; d < 6; d += 0.5) {
                int x = s.x() + (int) Math.round(Math.cos(a) * d), z = s.z() + (int) Math.round(Math.sin(a) * d);
                if (x == px && z == pz) continue;
                BlockState here = level.getBlockState(m.set(x, y, z));
                if (!here.is(ModUnder.HEARTVEIN.get())) {
                    if (here.isAir() && in(x, z, x0, z0) && in(px, pz, x0, z0) && level.getBlockState(m.set(px, y, pz)).is(ModUnder.HEARTVEIN.get())) {
                        Direction toVein = Direction.getNearest(px - x, 0, pz - z);
                        if (toVein.getAxis().isHorizontal() && level.getBlockState(new BlockPos(x, y, z).relative(toVein)).is(ModUnder.HEARTVEIN.get()))
                            level.setBlock(m.set(x, y, z), PulsePodBlock.pod(toVein, age), Block.UPDATE_CLIENTS);
                    }
                    break;
                }
                px = x;
                pz = z;
            }
        }
    }

    /** A sealed tear pool, one deep on Void Slate, with Tear Frogs. */
    private static void pool(WorldGenLevel level, CaveSites.Site s, int x0, int z0, RandomSource rr, BlockPos.MutableBlockPos m) {
        int w = UnderConfig.heartPoolWidth();
        if (w <= 0) return;
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x9001AL));
        // on the low side of the bowl, clear of its ledges
        int[] at = CaveSites.flat(s, r, 0.5, 0.7, (int) Math.ceil(w / 2.0) + 1);
        if (at == null) return;
        int px = at[0], pz = at[1];
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState(), tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        double half = w / 2.0;
        for (int x = px - w; x <= px + w; x++)
            for (int z = pz - w; z <= pz + w; z++) {
                if (!in(x, z, x0, z0) || !level.getBlockState(m.set(x, s.floor(), z)).isAir() || !CaveSites.inChamber(s, x, s.floor() + 1, z, 0)) continue;
                double dd = Math.hypot(x - px, z - pz);
                if (dd > half + 1) continue;
                level.setBlock(m.set(x, s.floor() - 2, z), slate, Block.UPDATE_CLIENTS);
                level.setBlock(m.set(x, s.floor() - 1, z), dd <= half ? tears : slate, Block.UPDATE_CLIENTS);
            }
        if (in(px, pz, x0, z0) && level.getBlockState(m.set(px, s.floor(), pz)).isAir()) { // not into a raised floor
            int lo = UnderConfig.heartFrogsMin(), n = lo + rr.nextInt(UnderConfig.heartFrogsMax() - lo + 1);
            for (int i = 0; i < n; i++) {
                TearFrog f = ModTearPond.TEAR_FROG.get().create(level.getLevel());
                if (f == null) continue;
                f.moveTo(px + 0.5, s.floor() + 0.2, pz + 0.5, rr.nextFloat() * 360, 0);
                f.finalizeSpawn(level, level.getCurrentDifficultyAt(f.blockPosition()), MobSpawnType.STRUCTURE, null);
                f.setColour(TearFrog.Colour.PALE);
                f.setPersistenceRequired();
                level.addFreshEntityWithPassengers(f);
            }
        }
    }

    /** Breathblooms on the floor. */
    private static void blooms(WorldGenLevel level, CaveSites.Site s, int x0, int z0, BlockPos.MutableBlockPos m) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0xB100L));
        int lo = UnderConfig.heartBloomsMin(), n = lo + r.nextInt(UnderConfig.heartBloomsMax() - lo + 1);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 0.25 + r.nextDouble() * 0.55;
            int x = s.x() + (int) Math.round(Math.cos(a) * s.rx() * d), z = s.z() + (int) Math.round(Math.sin(a) * s.rz() * d);
            if (!in(x, z, x0, z0)) continue;
            int f = CaveBiomeDensity.openFloor(level, s, x, z, m);
            if (f == Integer.MIN_VALUE || !level.getBlockState(m.set(x, f - 1, z)).isSolidRender(level, m) || level.getBlockState(m).is(ModUnder.HEARTVEIN.get())) continue; // the floor, not a root
            level.setBlock(m.set(x, f, z), ModBloom.BREATHBLOOM.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Driftvine strands from the roof. */
    private static void vines(WorldGenLevel level, CaveSites.Site s, int x0, int z0, RandomSource rr, BlockPos.MutableBlockPos m) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0xD71F7L));
        int lo = UnderConfig.heartVinesMin(), n = lo + r.nextInt(UnderConfig.heartVinesMax() - lo + 1);
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 0.3 + r.nextDouble() * 0.5;
            int x = s.x() + (int) Math.round(Math.cos(a) * s.rx() * d), z = s.z() + (int) Math.round(Math.sin(a) * s.rz() * d);
            int len = 4 + r.nextInt(8);
            if (!in(x, z, x0, z0)) continue;
            int y = under(level, s, x, z, m);
            if (y == Integer.MIN_VALUE) continue;
            Driftvine.hang(level, new BlockPos(x, y + 1, z), len, rr);
        }
    }

    /** {@code crownArches} Heartvein arches round the vent's mouth on the island top. */
    private static boolean arches(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        int n = UnderConfig.heartArches();
        if (n <= 0) return false;
        double[] a0 = CaveSites.axis(s, s.top() + 30);
        double rr = s.kind().mouthR() + 2.5;
        if (x0 + 16 < a0[0] - rr - 4 || x0 > a0[0] + rr + 4 || z0 + 16 < a0[1] - rr - 4 || z0 > a0[1] + rr + 4) return false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int i = 0; i < n; i++) {
            double t = i * Math.PI * 2 / n + s.ph();
            int[][] feet = new int[2][];
            for (int f = 0; f < 2; f++) {
                double tt = t + (f == 0 ? -0.22 : 0.22);
                feet[f] = new int[] {(int) Math.floor(a0[0] + Math.cos(tt) * rr), (int) Math.floor(a0[1] + Math.sin(tt) * rr)};
            }
            int hgt = 3 + (i & 1);
            for (int f = 0; f < 2; f++) {
                int x = feet[f][0], z = feet[f][1];
                if (!in(x, z, x0, z0)) continue;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                if (y <= s.top() + 4) continue;
                for (int j = 0; j < hgt; j++) level.setBlock(m.set(x, y + j, z), vein(Direction.Axis.Y), Block.UPDATE_CLIENTS);
                // the lintel: from each foot's top toward the other
                int mx = (feet[0][0] + feet[1][0]) / 2, mz = (feet[0][1] + feet[1][1]) / 2;
                if (in(mx, mz, x0, z0) && level.getBlockState(m.set(mx, y + hgt, mz)).isAir())
                    level.setBlock(m, vein(Math.abs(feet[0][0] - feet[1][0]) > Math.abs(feet[0][1] - feet[1][1]) ? Direction.Axis.X : Direction.Axis.Z), Block.UPDATE_CLIENTS);
                any = true;
            }
        }
        return any;
    }
}
