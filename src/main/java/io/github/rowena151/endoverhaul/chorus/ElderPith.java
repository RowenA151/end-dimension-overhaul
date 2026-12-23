package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.city.LiftBeams;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.GroveConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import io.github.rowena151.endoverhaul.worldgen.EyrieGen;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Where the Chorus Grove's trees stand (change plan Dec 20; the Parasol shapes, {@link ParasolTree}, from 2026-12-22).
 * <ul>
 *   <li>The <b>Elder Pith</b>: one giant Parasol per pocket, in the chunk whose pocket depth is the deepest of all the
 *   chunks {@code elderSpacingChunks} round it. A geode hollow is always in its foot, and its top is a crown Wyrms favour
 *   ({@code elderEggPreference}).</li>
 *   <li>The <b>Pith Canopy</b>: deeper than {@code canopyMinDepth} into a pocket, one pith tree per {@code treeSpacing}
 *   cell, with {@code treeGapShare} of the cells left open.</li>
 * </ul>
 * Placement is pure seed and pocket maths (cached per chunk), and trees stay inside the region being decorated (see
 * {@link ParasolTree}), so this is safe on any world-gen thread.
 */
public final class ElderPith {
    private ElderPith() {}

    /** Forgets what is cached ({@link io.github.rowena151.endoverhaul.worldgen.WorldGenCaches}). */
    public static void clearCaches() {
        DEPTH.clear();
    }

    /** Pocket depth at chunk centres, by seed: the Elder test asks each chunk's neighbours, so many chunks ask the same ones. */
    private static final Map<Long, Double> DEPTH = new ConcurrentHashMap<>();
    private static volatile long depthSeed;

    private static double depth(ClusterLattice l, int cx, int cz) {
        if (depthSeed != l.seed()) {
            DEPTH.clear();
            depthSeed = l.seed();
        }
        if (DEPTH.size() > 200_000) DEPTH.clear();
        long k = ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
        Double d = DEPTH.get(k);
        if (d == null) {
            d = EndBiomes.groveDepth(l, cx * 16 + 8.0, cz * 16 + 8.0);
            // Only land holds the Elder (biomes follow noise, so a pocket may lie mostly over the sea, Dec 21): a chunk
            // over the void counts as no pocket, and the deepest land chunk of the pocket holds it.
            if (d > 0 && io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity.height(l, cx * 16 + 8, cz * 16 + 8) < io.github.rowena151.endoverhaul.config.GroveConfig.elderMinIsland())
                d = 0.0;
            DEPTH.put(k, d);
        }
        return d;
    }

    /** Whether chunk (cx, cz) holds its pocket's Elder: deep enough, and the deepest chunk within {@code elderSpacingChunks} (ties by a seeded roll). */
    public static boolean holdsElder(ClusterLattice l, int cx, int cz) {
        double d = depth(l, cx, cz);
        if (d < GroveConfig.elderMinDepth() || d <= 0) return false;
        int s = GroveConfig.elderSpacing();
        double tie = roll(l.seed(), cx, cz, 91);
        for (int i = -s; i <= s; i++)
            for (int j = -s; j <= s; j++) {
                if (i == 0 && j == 0) continue;
                double o = depth(l, cx + i, cz + j);
                if (o > d || o == d && roll(l.seed(), cx + i, cz + j, 91) > tie) return false;
            }
        return true;
    }

    /** End (x, z) of the Elder's trunk in chunk (cx, cz), or null where the chunk holds none: the chunk's middle, up to 2 off. */
    public static int[] site(ClusterLattice l, int cx, int cz) {
        if (!GroveConfig.elder() || !holdsElder(l, cx, cz)) return null;
        long seed = l.seed();
        return new int[] {cx * 16 + 6 + (int) (roll(seed, cx, cz, 92) * 5), cz * 16 + 6 + (int) (roll(seed, cx, cz, 93) * 5)};
    }

    /** Grows the Elder of chunk (cx, cz), if it holds one and there is ground for it. */
    public static boolean place(WorldGenLevel level, ClusterLattice l, int cx, int cz, RandomSource r) {
        int[] s = site(l, cx, cz);
        if (s == null || EyrieGen.inSpire(level.getSeed(), s[0], s[1], ParasolTree.ELDER_REACH) || !EyrieGen.clearForChorus(level.getSeed(), s[0], s[1], ParasolTree.ELDER_REACH)) return false;
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, s[0], s[1]);
        // down through what grows on the ground (chorus, litter, sprouts: the trunk takes their place) to the ground itself
        while (y > level.getMinBuildHeight() + 2 && ChorusTreeFeature.open(level.getBlockState(new BlockPos(s[0], y - 1, s[1])))) y--;
        BlockPos base = new BlockPos(s[0], y, s[1]);
        if (y <= level.getMinBuildHeight() + 1 || !level.getBlockState(base.below()).is(Blocks.END_STONE) && !level.getBlockState(base.below()).is(io.github.rowena151.endoverhaul.registry.ModGround.END_GROUND))
            return false;
        if (LiftBeams.meets(LiftBeams.near(level, cx, cz), s[0], y, s[1], ParasolTree.ELDER_REACH, ParasolTree.TALLEST)) return false;
        int lo = GroveConfig.elderHeightMin();
        ChorusType type = ChorusTreeFeature.typeAt(l, s[0] + 0.5, s[1] + 0.5, r.nextDouble());
        if (type == ChorusType.STABLE) type = ChorusType.PLAIN; // the landmark keeps the grove's own purple
        return ParasolTree.elder(level, base, r, lo + r.nextInt(GroveConfig.elderHeightMax() - lo + 1), type);
    }

    /** The Elders whose trunks stand in the 3x3 chunks round (cx, cz). */
    private static List<int[]> eldersAround(ClusterLattice l, int cx, int cz) {
        List<int[]> out = new ArrayList<>(1);
        if (!GroveConfig.elder()) return out;
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                int[] s = site(l, cx + i, cz + j);
                if (s != null) out.add(s);
            }
        return out;
    }

    private static boolean nearElder(List<int[]> elders, int x, int z) {
        int clear = GroveConfig.elderClearing();
        for (int[] e : elders) if ((x - e[0]) * (x - e[0]) + (z - e[1]) * (z - e[1]) < clear * clear) return true;
        return false;
    }

    /**
     * Whether a lone tree may stand at End (x, z), outside the cells of {@link #canopy}: too shallow in the pocket for
     * those (so it never fills a gap left open there) and clear of an Elder.
     */
    static boolean sparse(ClusterLattice l, int x, int z) {
        if (GroveConfig.canopy() && EndBiomes.groveDepth(l, x + 0.5, z + 0.5) >= Math.max(0.001, GroveConfig.canopyMinDepth())) return false;
        return !nearElder(eldersAround(l, x >> 4, z >> 4), x, z);
    }

    /** Whether tree cell (i, j) is left open, so light and leaping Vaulters get through. */
    static boolean gap(long seed, int i, int j) {
        return roll(seed, i, j, 94) < GroveConfig.treeGapShare();
    }

    /**
     * Grows the grove's trees whose trunks stand in chunk (cx, cz): one per {@code treeSpacing} cell deep enough in a
     * pocket, not a gap, clear of an Elder. The cells are world aligned and each trunk's place in its cell is a seeded
     * roll, so exactly one chunk owns each tree whichever is decorated first.
     */
    public static boolean canopy(WorldGenLevel level, ClusterLattice l, int cx, int cz, RandomSource r) {
        long seed = level.getSeed();
        int cell = GroveConfig.treeSpacing(), jitter = Math.min(GroveConfig.treeJitter(), (cell - 1) / 2);
        double minDepth = Math.max(0.001, GroveConfig.canopyMinDepth());
        List<int[]> elders = eldersAround(l, cx, cz);
        int x0 = cx << 4, z0 = cz << 4;
        boolean any = false;
        var beams = LiftBeams.near(level, cx, cz);
        for (int i = Math.floorDiv(x0, cell); i <= Math.floorDiv(x0 + 15, cell); i++)
            for (int j = Math.floorDiv(z0, cell); j <= Math.floorDiv(z0 + 15, cell); j++) {
                int x = i * cell + cell / 2 - jitter + (int) (roll(seed, i, j, 95) * (2 * jitter + 1));
                int z = j * cell + cell / 2 - jitter + (int) (roll(seed, i, j, 96) * (2 * jitter + 1));
                if (x >> 4 != cx || z >> 4 != cz || gap(seed, i, j) || EndBiomes.groveDepth(l, x + 0.5, z + 0.5) < minDepth) continue;
                if (nearElder(elders, x, z) || EndBiomes.zone(l, x + 0.5, z + 0.5) != EndZones.Zone.GROVE) continue;
                if (EyrieGen.inSpire(seed, x, z, ParasolTree.REACH) || !EyrieGen.clearForChorus(seed, x, z, ParasolTree.REACH)) continue;
                if (io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.roofsMouth(l, x, z, ParasolTree.REACH)) continue;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                if (y <= level.getMinBuildHeight() + 1 || LiftBeams.meets(beams, x, y, z, ParasolTree.REACH, ParasolTree.TALLEST)) continue;
                BlockPos base = new BlockPos(x, y, z);
                if (!level.getBlockState(base.below()).is(Blocks.END_STONE) || !ChorusTreeFeature.footing(level, base)) continue;
                ChorusType type = ChorusTreeFeature.typeAt(l, x + 0.5, z + 0.5, r.nextDouble());
                if (!ChorusTreeFeature.grow(level, base, r, type, ChorusTreeFeature.Shape.roll(r), true)) continue;
                any = true;
                if (r.nextDouble() < EndOverhaulConfig.crawlerTrunkNestChance()) io.github.rowena151.endoverhaul.crawler.ChorusNestFeature.inTrunk(level, base, r);
            }
        return any;
    }

    /** A stable roll in [0, 1) per (x, z) and salt. */
    static double roll(long seed, int x, int z, int salt) {
        return io.github.rowena151.endoverhaul.city.CityState.roll(seed, x, 0, z, salt);
    }
}
