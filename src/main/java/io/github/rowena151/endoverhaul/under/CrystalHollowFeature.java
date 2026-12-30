package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.crawler.SeamCaches;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Dresses a Crystal Hollow (plan Dec 21) inside the chamber {@link CaveSites} cut: the Choir Tree (a 2x2 Amethyst Block
 * trunk floor to roof on a Calcite root flare, a crown of branches along the roof hung with clusters, a sealed seam cache
 * at its foot), giant crystals leaning out of floor and roof ({@link #crystals}), Calcite over part of the floor, nest pods (Calcite and amethyst shells holding two
 * Chime Nests and cobwebs), maybe a small sealed tear pool (Tear Frogs when alive), and the Chime Vent: amethyst
 * clusters on its lip, buds on its walls, cobwebs at its foot to catch the drop. Quiet hollows: cobwebs by the trunk.
 * Crystals ignore life otherwise.
 *
 * <p>Every piece comes from the site's seed and each chunk writes only its own columns. Thread safe.
 */
public class CrystalHollowFeature extends Feature<NoneFeatureConfiguration> {
    /** Hollows dressed so far (smoke diagnostics; never read by world gen). */
    public static final java.util.concurrent.ConcurrentLinkedDeque<BlockPos> DRESSED = new java.util.concurrent.ConcurrentLinkedDeque<>();

    /** Grown Chime Crawlers set in hollows so far (smoke diagnostics). */
    public static final java.util.concurrent.ConcurrentLinkedDeque<BlockPos> SETTLED = new java.util.concurrent.ConcurrentLinkedDeque<>();

    public CrystalHollowFeature() {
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

    private static double frac(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return false;
        WorldGenLevel level = ctx.level();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.CRYSTAL_HOLLOW);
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
        boolean alive = EndBiomes.potential(l, s.x(), s.z()) >= UnderConfig.crystalAlivePotential();
        boolean any = vent(level, s, x0, z0);
        double reach = Math.max(s.rx(), s.rz()) * 1.2 + 4;
        if (x0 + 16 < s.x() - reach || x0 > s.x() + reach || z0 + 16 < s.z() - reach || z0 > s.z() + reach) return any;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        CaveWalls.paint(level, s, x0, z0);
        // the floor: Calcite over part of it, whole prisms at a time
        double calcite = UnderConfig.calciteCover();
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                int f = CaveBiomeDensity.openFloor(level, s, x, z, m); // the floor rises where the island's underside does
                if (f == Integer.MIN_VALUE) continue;
                if (frac(mix(CaveSites.prism(s, x, z) ^ 0xCA1C17EL)) < calcite && !level.getBlockState(m.set(x, f - 1, z)).isAir())
                    level.setBlock(m, Blocks.CALCITE.defaultBlockState(), Block.UPDATE_CLIENTS);
                any = true;
            }
        if (!any) return false;
        choir(level, s, x0, z0, alive, m);
        crystals(level, s, x0, z0, m);
        pods(level, s, x0, z0, m);
        dwellers(level, s, x0, z0, r);
        pool(level, s, x0, z0, alive, r, m);
        if (in(s.x(), s.z(), x0, z0)) {
            cache(level, s, r);
            DRESSED.addFirst(new BlockPos(s.x(), s.floor(), s.z()));
            while (DRESSED.size() > 16) DRESSED.pollLast();
        }
        return true;
    }

    private static BlockState cluster(Direction facing) {
        return Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, facing);
    }

    /** The top open y under the roof in column (x, z), from the floor up, or MIN_VALUE. */
    private static int under(WorldGenLevel level, CaveSites.Site s, int x, int z, BlockPos.MutableBlockPos m) {
        int y = CaveBiomeDensity.openFloor(level, s, x, z, m);
        if (y == Integer.MIN_VALUE) return y;
        while (y < s.top() + 2 && level.getBlockState(m.set(x, y + 1, z)).isAir()) y++;
        return y >= s.top() + 2 ? Integer.MIN_VALUE : y;
    }

    /** The Choir Tree: a 2x2 trunk at the middle, a Calcite root flare, a crown of boughs arching to the roof, hung with clusters. */
    private static void choir(WorldGenLevel level, CaveSites.Site s, int x0, int z0, boolean alive, BlockPos.MutableBlockPos m) {
        BlockState am = Blocks.AMETHYST_BLOCK.defaultBlockState(), calcite = Blocks.CALCITE.defaultBlockState();
        for (int dx = -3; dx <= 4; dx++)
            for (int dz = -3; dz <= 4; dz++) {
                int x = s.x() + dx, z = s.z() + dz;
                if (!in(x, z, x0, z0)) continue;
                int f = CaveBiomeDensity.openFloor(level, s, x, z, m);
                if (f == Integer.MIN_VALUE) continue;
                boolean trunk = dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1;
                double d = Math.hypot(dx - 0.5, dz - 0.5);
                long h = mix(s.seed() ^ 0xC401L ^ ((long) x << 32) ^ (z & 0xFFFFFFFFL));
                if (trunk) {
                    // up to the roof, or short of the way in where that comes down over it
                    for (int y = f; y <= s.top() + 2 && !CaveSites.inShaft(s, x, y, z, 1) && level.getBlockState(m.set(x, y, z)).isAir(); y++) level.setBlock(m, am, Block.UPDATE_CLIENTS);
                } else if (d < 2.6) {
                    int hgt = 1 + (int) (h & 1) + (d < 1.8 ? 1 : 0);
                    for (int y = f; y < f + hgt && level.getBlockState(m.set(x, y, z)).isAir(); y++) level.setBlock(m, calcite, Block.UPDATE_CLIENTS);
                } else if (!alive) {
                    int top = Math.min(s.floor() + 6, s.top());
                    for (int y = s.floor(); y <= top; y++)
                        if (level.getBlockState(m.set(x, y, z)).isAir() && frac(mix(h ^ y)) < UnderConfig.crystalQuietCobwebs() * 6)
                            level.setBlock(m, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        // the crown: boughs leave the trunk over head height, arch out and meet the roof, a cluster hung from each now and then
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0xB4A7C4L));
        int n = UnderConfig.choirBranches(), lo = UnderConfig.choirBranchMin();
        for (int i = 0; i < n; i++) {
            double a = (i + 0.4 * r.nextDouble()) * Math.PI * 2 / Math.max(1, n) + s.ph(), len = lo + r.nextInt(UnderConfig.choirBranchMax() - lo + 1);
            double cx = s.x() + 1, cz = s.z() + 1, x = cx + Math.cos(a) * len, z = cz + Math.sin(a) * len;
            double roof = CaveSites.roofAt(s, (int) Math.floor(x), (int) Math.floor(z)) + 1, from = s.floor() + s.h() * (0.62 + 0.18 * r.nextDouble());
            if (roof < s.floor() + 6) continue;
            double[] foot = {cx, Math.min(from, roof - 1), cz}, over = {cx + Math.cos(a) * len * 0.6, Math.min(from + 1, roof - 1), cz + Math.sin(a) * len * 0.6}, tip = {x, roof, z};
            CaveShapes.limb(foot, over, tip, t -> 0.8 - 0.35 * t, x0, z0, (bx, by, bz, t, d) -> {
                if (!CaveSites.inShaft(s, bx, by, bz, 1) && level.getBlockState(m.set(bx, by, bz)).isAir()) level.setBlock(m, am, Block.UPDATE_CLIENTS);
            });
            for (double t : new double[] {0.5, 0.85}) {
                double[] p = CaveShapes.bend(foot, over, tip, t);
                int bx = (int) Math.floor(p[0]), by = (int) Math.floor(p[1]), bz = (int) Math.floor(p[2]);
                if (!in(bx, bz, x0, z0) || !level.getBlockState(m.set(bx, by, bz)).is(Blocks.AMETHYST_BLOCK)) continue;
                while (level.getBlockState(m.set(bx, by - 1, bz)).is(Blocks.AMETHYST_BLOCK)) by--;
                if (level.getBlockState(m.set(bx, by - 1, bz)).isAir()) level.setBlock(m, cluster(Direction.DOWN), Block.UPDATE_CLIENTS);
            }
        }
    }

    /**
     * The hollow's {@code crystalsMin..Max} giant crystals, planned from its seed: six-sided prisms leaning in from the
     * foot of the walls, some long enough to cross the room, {@code crystalHangShare} of them down from the roof. They keep off
     * the Choir Tree and the drop in from the vent.
     */
    public static java.util.List<CaveShapes.Crystal> crystals(CaveSites.Site s) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x7EEE5L));
        int lo = UnderConfig.crystalsMin(), n = lo + r.nextInt(UnderConfig.crystalsMax() - lo + 1);
        double llo = UnderConfig.crystalLengthMin(), lhi = UnderConfig.crystalLengthMax(), rlo = UnderConfig.crystalRadiusMin(), rhi = UnderConfig.crystalRadiusMax();
        double tilt0 = Math.toRadians(UnderConfig.crystalLeanMin()), tilt1 = Math.toRadians(UnderConfig.crystalLeanMax());
        java.util.List<CaveShapes.Crystal> out = new java.util.ArrayList<>();
        for (int i = 0; i < n * 40 && out.size() < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 0.5 + 0.4 * r.nextDouble(), size = Math.pow(r.nextDouble(), 1.4);
            double x = s.x() + 0.5 + Math.cos(a) * s.rx() * d, z = s.z() + 0.5 + Math.sin(a) * s.rz() * d;
            int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
            double roof = CaveSites.roofAt(s, bx, bz);
            boolean hangs = r.nextDouble() < UnderConfig.crystalHangShare();
            double tilt = tilt0 + (tilt1 - tilt0) * r.nextDouble(), way = a + Math.PI + (r.nextDouble() - 0.5) * 2.2; // in over the room, never into the wall behind it
            double len = llo + (lhi - llo) * size, rad = rlo + (rhi - rlo) * size, spin = r.nextDouble() * Math.PI;
            if (hangs) len = Math.min(len, (roof - s.floor()) * 0.55); // head room under it
            if (roof - s.floor() < 6 || len < llo * 0.6) continue;
            double up = hangs ? -1 : 1, y = hangs ? roof + 1.5 : s.floor() + CaveSites.rise(s, bx, bz) - 1.5;
            var c = new CaveShapes.Crystal(x, y, z, Math.sin(tilt) * Math.cos(way), Math.cos(tilt) * up, Math.sin(tilt) * Math.sin(way), len + 1.5, rad, spin);
            if (c.clearOf(s.x() + 1, s.z() + 1) < rad + 3.5 || c.clearOf(s.sx() + 0.5, s.sz() + 0.5) < rad + s.kind().shaftR() + 1.5) continue;
            boolean apart = true;
            for (var o : out) apart &= Math.hypot(o.x() - x, o.z() - z) > (o.radius() + rad) + 3;
            if (apart) out.add(c);
        }
        return out;
    }

    /** The giant crystals' blocks in this chunk: Amethyst out of a Calcite collar, clusters sprouting from their faces and points. */
    private static void crystals(WorldGenLevel level, CaveSites.Site s, int x0, int z0, BlockPos.MutableBlockPos m) {
        BlockState am = Blocks.AMETHYST_BLOCK.defaultBlockState(), calcite = Blocks.CALCITE.defaultBlockState();
        double share = UnderConfig.crystalFaceClusters();
        var all = crystals(s);
        for (var c : all) {
            double collar = 3.2 / c.length();
            c.visit(1, x0, z0, (x, y, z, t, d) -> {
                if (!level.getBlockState(m.set(x, y, z)).isAir()) return;
                if (d <= 0) level.setBlock(m, am, Block.UPDATE_CLIENTS);
                else if (t < collar * (0.6 + 0.8 * frac(mix(s.seed() ^ x * 31L ^ z * 17L))) && !(c.uy() > 0 && level.getBlockState(m.set(x, y - 1, z)).isAir()))
                    level.setBlock(m.set(x, y, z), calcite, Block.UPDATE_CLIENTS);
            });
        }
        for (var c : all)
            c.visit(1, x0, z0, (x, y, z, t, d) -> {
                if (d <= 0 || t < 0.2 || !level.getBlockState(m.set(x, y, z)).isAir()) return;
                long h = mix(s.seed() ^ ((long) x << 40) ^ ((long) y << 20) ^ (z & 0xFFFFFL));
                if (frac(h) >= share) return;
                for (Direction dir : Direction.values()) {
                    int bx = x - dir.getStepX(), bz = z - dir.getStepZ();
                    if (!in(bx, bz, x0, z0) || !level.getBlockState(m.set(bx, y - dir.getStepY(), bz)).is(Blocks.AMETHYST_BLOCK)) continue;
                    level.setBlock(m.set(x, y, z), (h & 3) == 0 ? Blocks.LARGE_AMETHYST_BUD.defaultBlockState().setValue(AmethystClusterBlock.FACING, dir) : cluster(dir), Block.UPDATE_CLIENTS);
                    return;
                }
            });
    }

    /** Whether a nest pod, or anything as wide, with its middle at (x, y, z) stands clear of every giant crystal. */
    public static boolean clear(java.util.List<CaveShapes.Crystal> crystals, double x, double y, double z) {
        for (var c : crystals)
            for (double t = 0; t <= c.length(); t += 0.5) {
                double dx = c.x() + c.ux() * t - x - 0.5, dy = c.y() + c.uy() * t - y, dz = c.z() + c.uz() * t - z - 0.5;
                if (Math.sqrt(dx * dx + dy * dy + dz * dz) < c.radius() + 3.2) return false;
            }
        return true;
    }

    /** A nest pod: its middle column, the side its way out is on, and its own seed. */
    public record Pod(int x, int z, Direction door, long seed) {}

    /** The hollow's {@code nestsMin..Max} nest pods, planned from its seed. */
    public static java.util.List<Pod> podsOf(CaveSites.Site s) {
        java.util.List<Pod> out = new java.util.ArrayList<>();
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x9E575L));
        var crystals = crystals(s);
        int lo = UnderConfig.crystalNestsMin(), n = lo + r.nextInt(UnderConfig.crystalNestsMax() - lo + 1);
        for (int i = 0; i < n; i++) {
            int px = 0, pz = 0;
            for (int k = 0; k < 24; k++) { // off the giant crystals' feet: a pod would hollow them out
                double a = r.nextDouble() * Math.PI * 2, d = 0.45 + r.nextDouble() * 0.35;
                px = s.x() + (int) Math.round(Math.cos(a) * s.rx() * d);
                pz = s.z() + (int) Math.round(Math.sin(a) * s.rz() * d);
                if (clear(crystals, px, s.floor() + CaveSites.rise(s, px, pz) + 1.5, pz)) break;
            }
            out.add(new Pod(px, pz, Direction.from2DDataValue(r.nextInt(4)), r.nextLong()));
        }
        return out;
    }

    /** The nest pods on the floor: a Calcite and amethyst shell, a dark room with two Chime Nests and cobwebs, one way out. */
    private static void pods(WorldGenLevel level, CaveSites.Site s, int x0, int z0, BlockPos.MutableBlockPos m) {
        for (Pod pod : podsOf(s)) {
            int px = pod.x, pz = pod.z;
            Direction door = pod.door;
            long seed = pod.seed;
            int pf = s.floor() + CaveSites.rise(s, px, pz); // the pod stands on the prism at its middle
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    int x = px + dx, z = pz + dz;
                    if (!in(x, z, x0, z0) || !CaveSites.inChamber(s, x, pf + 3, z, 0)) continue;
                    for (int dy = 0; dy <= 3; dy++) {
                        double q = (dx * dx + dz * dz) / 6.25 + (dy - 1.0) * (dy - 1.0) / 6.25;
                        if (q > 1) continue;
                        boolean inside = Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && dy >= 0 && dy <= 1;
                        boolean doorway = dy <= 1 && dx == door.getStepX() * 2 && dz == door.getStepZ() * 2 || dy <= 1 && dx == door.getStepX() && dz == door.getStepZ();
                        long h = mix(seed ^ ((long) dx * 31 + dz) * 17 + dy);
                        BlockState b;
                        if (inside || doorway) {
                            b = Blocks.AIR.defaultBlockState();
                            if (inside && dy == 0 && (dx == -door.getStepX() && dz == -door.getStepZ() || dx == door.getStepZ() && dz == -door.getStepX()))
                                b = ModUnder.CHIME_NEST.get().defaultBlockState();
                            else if (inside && !doorway && (h & 3) == 0) b = Blocks.COBWEB.defaultBlockState();
                        } else b = (h & 3) == 0 ? Blocks.AMETHYST_BLOCK.defaultBlockState() : Blocks.CALCITE.defaultBlockState();
                        level.setBlock(m.set(x, pf + dy, z), b, Block.UPDATE_CLIENTS);
                    }
                }
        }
    }

    /** The grown Chime Crawlers of each pod, before its door (too big for the way in): the hollow is theirs from the first visit on. */
    private static void dwellers(WorldGenLevel level, CaveSites.Site s, int x0, int z0, RandomSource r) {
        for (Pod pod : podsOf(s)) {
            int px = pod.x + pod.door.getStepX() * 5, pz = pod.z + pod.door.getStepZ() * 5;
            if (!in(px, pz, x0, z0)) continue; // one chunk sees to a pod's own
            SplittableRandom own = new SplittableRandom(mix(pod.seed ^ 0xD3E11L));
            int n = UnderConfig.crystalDwellersMin() + own.nextInt(UnderConfig.crystalDwellersMax() - UnderConfig.crystalDwellersMin() + 1);
            for (int t = 0; t < 24 && n > 0; t++) {
                int x = px + own.nextInt(7) - 3, z = pz + own.nextInt(7) - 3;
                if (in(x, z, x0, z0) && settle(level, s, x, z, r)) n--;
            }
        }
    }

    /** Puts one grown Chime Crawler on the floor at (x, z), to stay; false without room for it. */
    private static boolean settle(WorldGenLevel level, CaveSites.Site s, int x, int z, RandomSource r) {
        int y = s.floor() + CaveSites.rise(s, x, z);
        if (!CaveSites.inChamber(s, x, y + 1, z, 0)) return false;
        ChimeCrawler c = ModUnder.CHIME_CRAWLER.get().create(level.getLevel());
        if (c == null) return false;
        for (int up = 0; up <= 2; up++) {
            c.moveTo(x + 0.5, y + up, z + 0.5, r.nextFloat() * 360, 0);
            // two blocks wide on a floor of steps: whichever step is highest under it bears it, not always the middle one
            if (!level.noCollision(c) || level.noCollision(c, c.getBoundingBox().move(0, -0.1, 0))) continue;
            c.finalizeSpawn(level, level.getCurrentDifficultyAt(c.blockPosition()), MobSpawnType.STRUCTURE, null);
            c.setPersistenceRequired();
            SETTLED.addFirst(c.blockPosition());
            while (SETTLED.size() > 64) SETTLED.pollLast();
            level.addFreshEntityWithPassengers(c);
            return true;
        }
        return false;
    }

    /** Maybe one small tear pool, one deep, sealed on Void Slate; Tear Frogs come to it when the hollow is alive. */
    private static void pool(WorldGenLevel level, CaveSites.Site s, int x0, int z0, boolean alive, RandomSource rr, BlockPos.MutableBlockPos m) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x9001L));
        if (r.nextDouble() >= UnderConfig.crystalPoolChance()) return;
        int[] at = CaveSites.basin(s);
        int px = at[0], pz = at[1];
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState(), tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        for (int x = px - 3; x <= px + 3; x++)
            for (int z = pz - 3; z <= pz + 3; z++) {
                if (!in(x, z, x0, z0) || !level.getBlockState(m.set(x, s.floor(), z)).isAir() || !CaveSites.inChamber(s, x, s.floor() + 1, z, 0)) continue;
                double dd = Math.hypot(x - px, z - pz);
                if (dd > 3.2) continue;
                level.setBlock(m.set(x, s.floor() - 2, z), slate, Block.UPDATE_CLIENTS);
                level.setBlock(m.set(x, s.floor() - 1, z), dd <= 2.2 ? tears : slate, Block.UPDATE_CLIENTS);
            }
        if (alive && in(px, pz, x0, z0) && level.getBlockState(m.set(px, s.floor(), pz)).isAir()) { // not into a raised floor
            int n = 1 + rr.nextInt(2);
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

    /** The Choir Tree's sealed seam cache, set into the floor at the trunk's foot (breaking it rings the tree: the nests hatch). */
    private static void cache(WorldGenLevel level, CaveSites.Site s, RandomSource r) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int[] o : new int[][] {{-1, 0}, {2, 1}, {0, -1}, {1, 2}}) {
            int x = s.x() + o[0], z = s.z() + o[1];
            if ((x >> 4) != (s.x() >> 4) || (z >> 4) != (s.z() >> 4)) continue;
            BlockPos pot = new BlockPos(x, s.floor() - 1, z), mark = pot.above();
            if (!level.getBlockState(mark).isAir() && !level.getBlockState(mark).is(Blocks.CALCITE)) continue;
            level.setBlock(mark, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (!SeamCaches.sealable(level, pot, mark)) continue;
            SeamCaches.seal(level, pot, Direction.NORTH, r);
            return;
        }
    }

    /** The Chime Vent: amethyst clusters on its lip, buds on its walls, cobwebs at its foot. */
    private static boolean vent(WorldGenLevel level, CaveSites.Site s, int x0, int z0) {
        double[] a = CaveSites.axis(s, s.top() + 10);
        int ax = (int) Math.floor(a[0]), az = (int) Math.floor(a[1]);
        int wide = (int) Math.ceil(s.kind().mouthR() * 1.3), far = wide + 6;
        if (x0 + 16 < ax - far || x0 > ax + far || z0 + 16 < az - far || z0 > az + far) return CaveLandmarks.place(level, s, x0, z0); // a tall crystal leans out farther
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = CaveWalls.crags(level, s, x0, z0, Blocks.AMETHYST_BLOCK.defaultBlockState(), cluster(Direction.UP));
        any |= CaveLandmarks.place(level, s, x0, z0);
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x7E47L));
        int lo = UnderConfig.ventClustersMin(), n = lo + r.nextInt(UnderConfig.ventClustersMax() - lo + 1);
        for (int i = 0; i < n; i++) {
            double t = r.nextDouble() * Math.PI * 2, d = CaveSites.shaftRadius(s, s.top() + 20, t) + 1 + r.nextDouble() * 2.5;
            int x = ax + (int) Math.round(Math.cos(t) * d), z = az + (int) Math.round(Math.sin(t) * d);
            if (!in(x, z, x0, z0)) continue;
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (top <= s.top() + 4 || !level.getBlockState(m.set(x, top - 1, z)).isSolidRender(level, m) || !level.getBlockState(m.set(x, top, z)).isAir()) continue;
            level.setBlock(m, cluster(Direction.UP), Block.UPDATE_CLIENTS);
            any = true;
        }
        // buds on the walls: open shaft cells next to rock
        for (int x = Math.max(x0, ax - wide - 2); x < Math.min(x0 + 16, ax + wide + 3); x++)
            for (int z = Math.max(z0, az - wide - 2); z < Math.min(z0 + 16, az + wide + 3); z++) {
                int surf = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                for (int y = s.top(); y < Math.min(surf, s.top() + 40); y++) {
                    if (!CaveSites.inShaft(s, x, y, z, 0) || !level.getBlockState(m.set(x, y, z)).isAir()) continue;
                    long h = mix(s.seed() ^ ((long) x << 40) ^ ((long) y << 20) ^ z);
                    if ((h & 15) != 0) continue;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        BlockPos q = new BlockPos(x, y, z).relative(d);
                        if (!level.getBlockState(q).isSolidRender(level, q)) continue;
                        level.setBlock(m.set(x, y, z), ((h >>> 8 & 1) == 0 ? Blocks.SMALL_AMETHYST_BUD : Blocks.MEDIUM_AMETHYST_BUD).defaultBlockState()
                                .setValue(AmethystClusterBlock.FACING, d.getOpposite()), Block.UPDATE_CLIENTS);
                        any = true;
                        break;
                    }
                }
            }
        // cobwebs at the foot to catch the drop
        double[] f = CaveSites.axis(s, s.floor());
        int fx = (int) Math.floor(f[0]), fz = (int) Math.floor(f[1]);
        int wlo = UnderConfig.ventCobwebsMin(), webs = wlo + r.nextInt(UnderConfig.ventCobwebsMax() - wlo + 1);
        int[][] spots = {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};
        for (int i = 0; i < Math.min(webs, spots.length); i++) {
            int x = fx + spots[i][0], z = fz + spots[i][1];
            if (!in(x, z, x0, z0)) continue;
            for (int y = s.floor(); y < s.floor() + 4; y++)
                if (level.getBlockState(m.set(x, y, z)).isAir() && !level.getBlockState(m.set(x, y - 1, z)).isAir()) {
                    level.setBlock(m.set(x, y, z), Blocks.COBWEB.defaultBlockState(), Block.UPDATE_CLIENTS);
                    any = true;
                    break;
                }
        }
        return any;
    }
}
