package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.chorus.Driftvine;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.crawler.SeamCaches;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.terrain.MossPatches;
import io.github.rowena151.endoverhaul.terrain.Simplex;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Dresses a Deep Breach (plan Dec 21) round the hole {@link CaveSites} cut: cracks of Void Slate and Breathing Slate shards
 * round the mouth, Void Slate strata in the shaft's walls from {@code slateStrataBelowY} (solid below
 * {@code slateSolidBelowY}) with doubled Hoard Crystal veins, a natural Breathing Slate vent and Driftvines on every rest
 * ledge (Abyss Moss below {@code mossBelowY}), a sealed cache on the midway ledge (Crawler Sacs beside it when quiet),
 * the Throat's Void Slate fangs tipped with Abyss Moss and moss on its walls, and the landing slab: Void Slate, Abyss
 * Moss under the lip, a sealed Void Tears catch pool in its middle (Tear Frogs when alive), and the Drowned Reliquary
 * sunk into the slab's rim ({@link DrownedReliquary}).
 *
 * <p>Every piece comes from the site's seed and the pure shape, and each chunk writes only its own columns. Thread safe.
 */
public class DeepBreachFeature extends Feature<NoneFeatureConfiguration> {
    /** Breaches dressed so far, by their landing pool (smoke diagnostics; never read by world gen). */
    public static final java.util.concurrent.ConcurrentLinkedDeque<BlockPos> DRESSED = new java.util.concurrent.ConcurrentLinkedDeque<>();

    /** Drowned Reliquaries built so far, by their Trial Core (smoke diagnostics; never read by world gen). */
    public static final java.util.concurrent.ConcurrentLinkedDeque<BlockPos> RELIQUARIES = new java.util.concurrent.ConcurrentLinkedDeque<>();

    public DeepBreachFeature() {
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

    private static long hash(long seed, int x, int y, int z) {
        return mix(seed ^ ((long) x << 40) ^ ((long) (y & 0xFFFFF) << 20) ^ (z & 0xFFFFF));
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return false;
        WorldGenLevel level = ctx.level();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.DEEP_BREACH);
        if (k < 0) return false;
        Set<CaveSites.Site> here = new LinkedHashSet<>();
        for (int[] c : new int[][] {{x0, z0}, {x0 + 15, z0}, {x0, z0 + 15}, {x0 + 15, z0 + 15}}) {
            CaveSites.Site s = sites.near(k, c[0], c[1]);
            if (s != null && s.kind().breach() != null) here.add(s);
        }
        boolean any = false;
        for (CaveSites.Site s : here) {
            any |= io.github.rowena151.endoverhaul.stray.StrayDoors.passage(level, s, x0, z0);
            any |= dress(level, l, s, x0, z0, ctx.random());
        }
        any |= DrownedReliquary.place(level, l, x0, z0); // it reaches past the breach's own cell
        for (CaveSites.Site s : here) {
            any |= io.github.rowena151.endoverhaul.stray.StrayDoors.place(level, s, x0, z0);
        }
        return any;
    }

    private static boolean dress(WorldGenLevel level, ClusterLattice l, CaveSites.Site s, int x0, int z0, RandomSource r) {
        boolean alive = EndBiomes.potential(l, s.x(), s.z()) >= UnderConfig.breachAlivePotential();
        double reach = s.kind().reach();
        if (x0 + 16 < s.x() - reach || x0 > s.x() + reach || z0 + 16 < s.z() - reach || z0 > s.z() + reach)
            return false;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        boolean any = walls(level, s, x0, z0, m);
        any |= rim(level, s, x0, z0, m);
        any |= CaveLandmarks.place(level, s, x0, z0);
        any |= ledges(level, s, x0, z0, alive, r, m);
        any |= fangs(level, s, x0, z0, m);
        any |= slab(level, s, x0, z0, alive, r, m);
        hoard(level, s, x0, z0, r, m);
        return any;
    }

    /**
     * The shaft's and the Throat's walls: rolling Void Slate strata that thicken on the way down to solid slate, moss in patches on the Throat's faces. Up the shaft a
     * rib of slate winds from ledge to ledge, and Abyss Moss grows on the wall round each vent and in cushions along the rib:
     * a trail of light that shows the way from one ledge to the next.
     */
    private static boolean walls(WorldGenLevel level, CaveSites.Site s, int x0, int z0, BlockPos.MutableBlockPos m) {
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState(), moss = io.github.rowena151.endoverhaul.life.LifeRules.deepLook(ModUnder.ABYSS_MOSS.get().defaultBlockState(), potential(s));
        int strata = UnderConfig.breachStrataBelowY(), solid = UnderConfig.breachSolidBelowY(), mossBelow = UnderConfig.breachMossBelowY();
        double throatMoss = UnderConfig.breachThroatMoss();
        double rib = UnderConfig.breachRibWidth() / 2, tufts = UnderConfig.breachRibMoss(), ring = UnderConfig.breachVentMoss();
        // patches, not single blocks: a wall reads as grown and laid down, never as confetti
        Simplex beds = new Simplex(s.seed() ^ 0x57A7AL);
        MossPatches bell = new MossPatches(s.seed(), throatMoss, 7), cushions = new MossPatches(s.seed() ^ 0x71BL, tufts, 5);
        int step = s.kind().ledgeStep();
        java.util.List<BlockPos> vents = new java.util.ArrayList<>();
        if (step > 0) for (int i = 1; i <= ventCount(s); i++) vents.add(ventSpot(s, s.top() + i * step));
        boolean any = false;
        int top = Math.min(level.getMaxBuildHeight() - 1, Math.max(s.kind().breach().mouthFromY() + 8, Math.max(strata, solid) + 1));
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++)
                for (int y = s.floor(); y < top; y++) {
                    boolean nearThroat = CaveSites.inThroat(s, x, y, z, 3), nearShaft = !nearThroat && CaveSites.inShaft(s, x, y, z, 3);
                    if (!nearThroat && !nearShaft) continue;
                    BlockState b = level.getBlockState(m.set(x, y, z));
                    if (!b.is(Blocks.END_STONE)) continue;
                    long h = hash(s.seed(), x, y, z);
                    boolean ledge = nearShaft && CaveSites.inShaft(s, x, y, z, 1) && !CaveSites.inShaft(s, x, y, z, 0) && y >= s.top();
                    BlockState put = null;
                    if (y < solid || y < strata && bed(beds, x, y, z, (strata - y) / (double) Math.max(1, strata - solid))) put = slate;
                    if (nearShaft && y >= s.top() && CaveSites.inShaft(s, x, y, z, 1.5) && open(level, x, y, z)) {
                        double[] a = CaveSites.axis(s, y);
                        double t = Math.atan2(z + 0.5 - a[1], x + 0.5 - a[0]), mid = step <= 0 ? 0 : (y - s.top()) / (double) step * 2.1 + s.ph();
                        if (step > 0 && Math.abs(Math.atan2(Math.sin(t - mid), Math.cos(t - mid))) * CaveSites.shaftWidth(s, y) <= rib) put = cushions.mossed(x + y, z - y, 0) ? moss : slate;
                        for (BlockPos v : vents) {
                            double d = Math.sqrt(v.distToCenterSqr(x + 0.5, y + 0.5, z + 0.5));
                            if (d < ring && frac(mix(h)) > d / ring - 0.35) put = moss;
                        }
                    }
                    if (ledge && y < mossBelow) put = moss;
                    else if (nearThroat && CaveSites.inThroat(s, x, y, z, 1.5) && bell.mossed(x + y, z - y, 0) && open(level, x, y, z)) put = moss;
                    // the ground round the mouth stays pale up to its edge: dark on dark, the hole looked like a patch of slate
                    if (put != null && y >= s.kind().breach().mouthFromY() && !CaveSites.inShaft(s, x, y, z, 1) && level.getBlockState(m.set(x, y + 1, z)).isAir()) put = null;
                    if (put != null) {
                        level.setBlock(m.set(x, y, z), put, Block.UPDATE_CLIENTS);
                        any = true;
                    }
                }
        return any;
    }

    /** Whether a slate stratum runs through a block: beds of uneven depth that roll with the ground, {@code deep} (0 to 1) of the way down to solid slate. */
    private static boolean bed(Simplex n, int x, int y, int z, double deep) {
        double h = y + 2.2 * n.noise(x / 17.0, z / 17.0) + 0.7 * n.noise(x / 6.0 + 50, z / 6.0 - 50);
        return n.noise(h * 0.19, 7.5) < -0.55 + 1.5 * deep;
    }

    private static boolean open(WorldGenLevel level, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        for (Direction d : Direction.values()) if (level.getBlockState(p.relative(d)).isAir()) return true;
        return false;
    }

    /**
     * The mouth: pale ground up to its very edge, so the dark of the shaft shows as a hole, with cracks of Void Slate that
     * run out from it and a few Breathing Slate shards set in.
     */
    private static boolean rim(WorldGenLevel level, CaveSites.Site s, int x0, int z0, BlockPos.MutableBlockPos m) {
        int width = UnderConfig.breachRimCracks();
        double far = s.kind().mouthR() * 1.3 + width + s.kind().breach().wander() + 2;
        double[] a0 = CaveSites.axis(s, s.kind().breach().mouthFromY() + 10);
        if (x0 + 16 < a0[0] - far || x0 > a0[0] + far || z0 + 16 < a0[1] - far || z0 > a0[1] + far) return false;
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState();
        boolean any = false;
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                if (y < s.kind().breach().mouthFromY() - 4) continue;
                if (CaveSites.inShaft(s, x, y, z, 0) || !CaveSites.inShaft(s, x, y, z, width + 0.5) || !cracked(s, x, y, z)) continue;
                BlockState b = level.getBlockState(m.set(x, y, z));
                if (b.isAir() || !b.isSolidRender(level, m)) continue;
                level.setBlock(m, slate, Block.UPDATE_CLIENTS);
                any = true;
            }
        for (int[] c : rimSpots(s)) {
            int x = c[0], z = c[1];
            if (!in(x, z, x0, z0)) continue;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            if (y < s.kind().breach().mouthFromY() - 4 || CaveSites.inShaft(s, x, y, z, 0) || !level.getBlockState(m.set(x, y, z)).isSolidRender(level, m)) continue;
            level.setBlock(m, io.github.rowena151.endoverhaul.life.LifeRules.deepLook(natural(), potential(s)), Block.UPDATE_CLIENTS);
        }
        return any;
    }

    /** How many cracks run out from a mouth. */
    private static final int CRACKS = 9;

    /** Whether one of the mouth's cracks runs through a block beside it: each has a length of its own, bends, and thins to nothing. */
    private static boolean cracked(CaveSites.Site s, int x, int y, int z) {
        double[] a = CaveSites.axis(s, y);
        double dx = x + 0.5 - a[0], dz = z + 0.5 - a[1], t = Math.atan2(dz, dx), d = Math.sqrt(dx * dx + dz * dz), out = d - CaveSites.shaftRadius(s, y, t);
        double turn = (t + 0.09 * Math.sin(out * 0.9 + s.ph())) / (Math.PI * 2) * CRACKS + s.ph();
        long i = Math.floorMod((long) Math.floor(turn), (long) CRACKS);
        double length = UnderConfig.breachRimCracks() * (0.35 + 0.65 * frac(mix(s.seed() ^ 0xC2ACCL ^ i)));
        if (out > length) return false;
        double aside = Math.abs(turn - Math.floor(turn) - 0.5) / CRACKS * Math.PI * 2 * d;
        return aside < 0.5 + 0.7 * (1 - Math.max(0, out) / length);
    }

    /** The columns {x, z} its rim's Breathing Slate shards are set in. */
    static java.util.List<int[]> rimSpots(CaveSites.Site s) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x51A7EL));
        int shards = UnderConfig.breachRimShards();
        double[] a = CaveSites.axis(s, s.kind().breach().mouthFromY() + 8);
        double d = s.kind().mouthR() + 1;
        java.util.List<int[]> out = new java.util.ArrayList<>();
        for (int i = 0; i < shards; i++) {
            double t = (i + r.nextDouble() * 0.6) / shards * Math.PI * 2;
            out.add(new int[] {(int) Math.floor(a[0] + Math.cos(t) * d), (int) Math.floor(a[1] + Math.sin(t) * d)});
        }
        return out;
    }

    /** The seeded life over a breach, for the quiet look its moss and vents are born with (life catch-up's rule). */
    private static double potential(CaveSites.Site s) {
        ClusterLattice l = EndLattice.activeOrNull();
        return l == null ? 1 : EndBiomes.potential(l, s.x(), s.z());
    }

    private static BlockState natural() {
        return ModUnder.BREATHING_SLATE.get().defaultBlockState().setValue(BreathingSlateBlock.NATURAL, true);
    }

    /** Every ledge's height, from the Throat's top up while the shaft stays in rock. */
    static int ledgeCount(CaveSites.Site s) {
        int step = Math.max(1, s.kind().ledgeStep());
        return Math.max(0, (s.kind().breach().mouthFromY() - s.top()) / step);
    }

    /** How far over {@code mouthFromY} the ground round a mouth may lie, and so a ledge with a vent. */
    private static final int HIGHEST = 40;

    /** The same up to where the highest island's mouth opens: each has its vent, so the drafts carry all the way out. One over the ground has no rock and gets none. */
    static int ventCount(CaveSites.Site s) {
        return ledgeCount(s) + HIGHEST / Math.max(1, s.kind().ledgeStep());
    }

    /** A spot on ledge {@code y}: bearing {@code off} from its middle, {@code in} blocks in from the shaft's wall. */
    static BlockPos ledgeSpot(CaveSites.Site s, int y, double off, double in) {
        double[] a = CaveSites.axis(s, y);
        double t = CaveSites.ledgeAngle(s, y) + off;
        double d = CaveSites.shaftRadius(s, y, t) - in;
        return BlockPos.containing(a[0] + Math.cos(t) * d, y, a[1] + Math.sin(t) * d);
    }

    /** The vent on ledge {@code y}: toward the next ledge's end, so its draft rises beside the next ledge up. */
    public static BlockPos ventSpot(CaveSites.Site s, int y) {
        return ledgeSpot(s, y, 0.4, 1.0);
    }

    /** Each ledge: its vent, its Driftvines; the midway ledge's sealed cache. */
    private static boolean ledges(WorldGenLevel level, CaveSites.Site s, int x0, int z0, boolean alive, RandomSource rr, BlockPos.MutableBlockPos m) {
        int step = Math.max(1, s.kind().ledgeStep()), n = ledgeCount(s);
        if (s.kind().ledgeStep() <= 0) return false;
        double far = s.kind().shaftR() * 1.3 + s.kind().breach().wander() + 4;
        if (x0 + 16 < s.sx() - far || x0 > s.sx() + far || z0 + 16 < s.sz() - far || z0 > s.sz() + far) return false;
        boolean any = false;
        int vines = UnderConfig.breachVinesPerLedge(), vlo = UnderConfig.breachVineMin(), vhi = UnderConfig.breachVineMax();
        for (int i = 1; i <= ventCount(s); i++) { // the first ledge is one step over the Throat (its top is open)
            int y = s.top() + i * step;
            SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0x1ED6EL ^ y));
            BlockPos vent = ventSpot(s, y);
            if (in(vent.getX(), vent.getZ(), x0, z0) && !level.getBlockState(vent).isAir() && level.getBlockState(vent.above()).isAir()) {
                level.setBlock(vent, io.github.rowena151.endoverhaul.life.LifeRules.deepLook(natural(), potential(s)), Block.UPDATE_CLIENTS);
                any = true;
            }
            for (int v = 0; v < vines; v++) {
                double off = (v % 2 == 0 ? -1 : 1) * (0.3 + 0.5 * r.nextDouble());
                BlockPos lip = ledgeSpot(s, y, off, s.kind().breach().ledgeWidth() - 0.6);
                int len = vlo + r.nextInt(vhi - vlo + 1);
                if (in(lip.getX(), lip.getZ(), x0, z0) && !level.getBlockState(lip).isAir() && level.getBlockState(lip.below()).isAir())
                    any |= Driftvine.hang(level, lip, len, rr) > 0;
            }
            if (i == (n + 1) / 2) any |= cache(level, s, y, x0, z0, alive, rr);
        }
        return any;
    }

    /** The sealed cache on the midway ledge: a pot in the wall just over the ledge, facing the shaft; Crawler Sacs beside it when quiet. */
    private static boolean cache(WorldGenLevel level, CaveSites.Site s, int y, int x0, int z0, boolean alive, RandomSource r) {
        for (double off : new double[] {-0.2, 0.2, -0.5, 0.5, 0}) {
            BlockPos pot = ledgeSpot(s, y + 1, off - CaveSites.ledgeAngle(s, y + 1) + CaveSites.ledgeAngle(s, y), -0.6);
            if (!in(pot.getX(), pot.getZ(), x0, z0)) continue;
            double[] a = CaveSites.axis(s, y + 1);
            Direction facing = Direction.getNearest(a[0] - pot.getX() - 0.5, 0, a[1] - pot.getZ() - 0.5);
            BlockPos mark = pot.relative(facing);
            if (!level.getBlockState(mark).isAir() || !SeamCaches.sealable(level, pot, mark)) continue;
            SeamCaches.seal(level, pot, facing, r);
            if (!alive) {
                int set = 0;
                for (Direction d : new Direction[] {facing.getClockWise(), facing.getCounterClockWise(), Direction.UP}) {
                    if (set >= UnderConfig.breachQuietSacs()) break;
                    BlockPos q = pot.relative(d);
                    if (!in(q.getX(), q.getZ(), x0, z0) || !level.getBlockState(q).isSolidRender(level, q)) continue;
                    level.setBlock(q, ModCaves.CRAWLER_SAC.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                    set++;
                }
            }
            return true;
        }
        return false;
    }

    /** {@code fangsMin..Max} Void Slate fangs hanging under the forced keel round the Throat's lip, tipped with Abyss Moss. */
    private static boolean fangs(WorldGenLevel level, CaveSites.Site s, int x0, int z0, BlockPos.MutableBlockPos m) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0xFA265L));
        int lo = UnderConfig.breachFangsMin(), n = lo + r.nextInt(UnderConfig.breachFangsMax() - lo + 1);
        int llo = UnderConfig.breachFangLengthMin(), lhi = UnderConfig.breachFangLengthMax();
        double[] a = CaveSites.axis(s, s.floor());
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState(), moss = io.github.rowena151.endoverhaul.life.LifeRules.deepLook(ModUnder.ABYSS_MOSS.get().defaultBlockState(), potential(s));
        boolean any = false;
        for (int i = 0; i < n; i++) {
            double t = (i + 0.2 + r.nextDouble() * 0.6) / Math.max(1, n) * Math.PI * 2;
            double d = CaveSites.throatRadius(s, s.floor()) * (1 + 0.12 * Math.sin(3 * t + s.ph()) + 0.06 * Math.sin(7 * t + 2 * s.ph())) + 1.2 + r.nextDouble();
            int len = llo + r.nextInt(lhi - llo + 1);
            int x = (int) Math.floor(a[0] + Math.cos(t) * d), z = (int) Math.floor(a[1] + Math.sin(t) * d);
            if (!in(x, z, x0, z0)) continue;
            int y = s.floor();
            if (level.getBlockState(m.set(x, y, z)).isAir()) continue;
            for (int j = 1; j <= len; j++) {
                if (!level.getBlockState(m.set(x, y - j, z)).isAir()) break;
                level.setBlock(m, j == len ? moss : slate, Block.UPDATE_CLIENTS);
                any = true;
            }
        }
        return any;
    }

    /** The landing slab: Void Slate, Abyss Moss under the lip, the catch pool in its middle, frogs when alive. */
    private static boolean slab(WorldGenLevel level, CaveSites.Site s, int x0, int z0, boolean alive, RandomSource r, BlockPos.MutableBlockPos m) {
        int top = CaveSites.slabTop(s);
        double[] c = CaveSites.slabCentre(s);
        double R = CaveSites.slabRadius(s) * 1.25;
        if (x0 + 16 < c[0] - R || x0 > c[0] + R || z0 + 16 < c[1] - R || z0 > c[1] + R) return false;
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState(), moss = io.github.rowena151.endoverhaul.life.LifeRules.deepLook(ModUnder.ABYSS_MOSS.get().defaultBlockState(), potential(s)),
                tears = ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        int pr = UnderConfig.breachPoolRadius(), depth = UnderConfig.breachPoolDepth();
        double lip = s.rx();
        boolean any = false;
        int deep = (int) Math.ceil(s.kind().breach().slabThick()) + 1;
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                if (!CaveSites.inSlab(s, x, top, z)) continue;
                double d = Math.hypot(x + 0.5 - c[0], z + 0.5 - c[1]);
                for (int y = top; y >= top - deep; y--)
                    if (level.getBlockState(m.set(x, y, z)).is(Blocks.END_STONE)) level.setBlock(m, slate, Block.UPDATE_CLIENTS);
                if (d <= pr + 0.5) {
                    for (int y = top - depth + 1; y <= top; y++) level.setBlock(m.set(x, y, z), tears, Block.UPDATE_CLIENTS);
                    level.setBlock(m.set(x, top - depth, z), slate, Block.UPDATE_CLIENTS);
                } else if (d <= pr + 1.6) {
                    for (int y = top - depth; y <= top; y++) level.setBlock(m.set(x, y, z), slate, Block.UPDATE_CLIENTS);
                } else {
                    // moss in ragged patches where the light and the drip come down the Throat, thinning out under the lip; slate shows through
                    double damp = 0.5 + 0.7 * CaveWalls.n(s, x, 0, z, 6, 1) + 0.25 * CaveWalls.n(s, x, 0, z, 2.2, 2);
                    if (damp < UnderConfig.breachSlabMoss() * 1.6 * (1 - d / (lip * 1.25))) level.setBlock(m.set(x, top, z), moss, Block.UPDATE_CLIENTS);
                    else if (CaveWalls.n(s, x, 0, z, 5, 3) > 0.45) level.setBlock(m.set(x, top, z), ModGround.COBBLED_VOID_SLATE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                any = true;
            }
        any |= fallen(level, s, x0, z0, top, c, m);
        int px = (int) Math.floor(c[0]), pz = (int) Math.floor(c[1]);
        if (in(px, pz, x0, z0)) {
            if (alive) {
                int n = 1 + r.nextInt(Math.max(1, UnderConfig.breachAliveFrogs()));
                for (int i = 0; i < n && UnderConfig.breachAliveFrogs() > 0; i++) {
                    TearFrog f = ModTearPond.TEAR_FROG.get().create(level.getLevel());
                    if (f == null) continue;
                    f.moveTo(px + 0.5 + pr + 1, top + 1.1, pz + 0.5, r.nextFloat() * 360, 0);
                    f.finalizeSpawn(level, level.getCurrentDifficultyAt(f.blockPosition()), MobSpawnType.STRUCTURE, null);
                    f.setColour(TearFrog.Colour.PALE);
                    f.setPersistenceRequired();
                    level.addFreshEntityWithPassengers(f);
                }
            }
            BlockPos pool = new BlockPos(px, top, pz);
            DRESSED.addFirst(pool);
            while (DRESSED.size() > 16) DRESSED.pollLast();
        }
        return any;
    }

    /**
     * {@code fallenFangsMin..Max} fangs that dropped from the lip and stuck in the landing slab: slate spikes standing round
     * the catch pool, a few snapped short, moss on some of their tips. They keep clear of the way into the Reliquary.
     */
    private static boolean fallen(WorldGenLevel level, CaveSites.Site s, int x0, int z0, int top, double[] c, BlockPos.MutableBlockPos m) {
        SplittableRandom r = new SplittableRandom(mix(s.seed() ^ 0xFA11E4L));
        int lo = UnderConfig.breachFallenMin(), n = lo + r.nextInt(UnderConfig.breachFallenMax() - lo + 1);
        double near = UnderConfig.breachPoolRadius() + 3.5, far = Math.max(near + 1, CaveSites.slabRadius(s) * 0.85);
        BlockState slate = ModGround.VOID_SLATE.get().defaultBlockState(), broken = ModGround.COBBLED_VOID_SLATE.get().defaultBlockState();
        BlockState moss = io.github.rowena151.endoverhaul.life.LifeRules.deepLook(ModUnder.ABYSS_MOSS.get().defaultBlockState(), potential(s));
        boolean any = false;
        for (int i = 0; i < n; i++) {
            double t = (i + 0.7 * r.nextDouble()) * Math.PI * 2 / n + s.ph(), d = near + (far - near) * r.nextDouble(), w = 1.1 + (UnderConfig.breachFallenWidth() - 1.1) * r.nextDouble();
            int tall = 2 + r.nextInt(UnderConfig.breachFallenHeight()), cx = (int) Math.floor(c[0] + Math.cos(t) * d), cz = (int) Math.floor(c[1] + Math.sin(t) * d);
            boolean snapped = r.nextInt(3) == 0, mossy = r.nextInt(3) != 0;
            if (DrownedReliquary.crowds(s, cx, cz, w)) continue;
            int k = (int) Math.ceil(w);
            for (int x = Math.max(x0, cx - k); x <= Math.min(x0 + 15, cx + k); x++)
                for (int z = Math.max(z0, cz - k); z <= Math.min(z0 + 15, cz + k); z++) {
                    if (!CaveSites.inSlab(s, x, top, z) || !level.getBlockState(m.set(x, top, z)).isSolidRender(level, m)) continue;
                    int h = CaveShapes.cone(Math.hypot(x - cx, z - cz), w, tall + 1);
                    if (snapped) h = Math.min(h, 1 + tall / 3);
                    for (int y = 1; y <= h && level.getBlockState(m.set(x, top + y, z)).isAir(); y++)
                        level.setBlock(m, y == h && h > 1 && mossy ? moss : snapped && y == h ? broken : slate, Block.UPDATE_CLIENTS);
                    any |= h > 0;
                }
        }
        return any;
    }

    /** Hoard Crystal veins in the shaft's slate walls, {@code hoardVeinMultiplier} times the island cores' chance. */
    private static void hoard(WorldGenLevel level, CaveSites.Site s, int x0, int z0, RandomSource r, BlockPos.MutableBlockPos m) {
        double chance = EndOverhaulConfig.hoardCrystalChance() * UnderConfig.breachHoardMultiplier();
        int tries = UnderConfig.breachHoardTries(), hi = s.kind().breach().mouthFromY(); // not in the cracks and fangs round the mouth
        for (int i = 0; i < tries; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = s.floor() + r.nextInt(Math.max(1, hi - s.floor()));
            if (r.nextDouble() >= chance) continue;
            if (!CaveSites.inShaft(s, x, y, z, 3) && !CaveSites.inThroat(s, x, y, z, 3)) continue;
            if (!level.getBlockState(m.set(x, y, z)).is(ModGround.VOID_SLATE.get())) continue;
            level.setBlock(m, HoardCrystalBlock.natural(level.getSeed(), m), Block.UPDATE_CLIENTS);
            for (Direction d : Direction.values()) {
                BlockPos q = m.relative(d);
                if (in(q.getX(), q.getZ(), x0, z0) && r.nextDouble() < 0.4 && level.getBlockState(q).is(ModGround.VOID_SLATE.get()))
                    level.setBlock(q, HoardCrystalBlock.natural(level.getSeed(), q), Block.UPDATE_CLIENTS);
            }
        }
    }
}
