package io.github.rowena151.endoverhaul.patchbiome;

import io.github.rowena151.endoverhaul.chorus.Driftvine;
import io.github.rowena151.endoverhaul.chorus.DriftvineBlock;
import io.github.rowena151.endoverhaul.config.InvertedShelfConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * What hangs from the Inverted Shelf's undersides (docs/11, 1.0.0). The hanging rock itself is terrain (the spires,
 * shelves and terraces of {@link io.github.rowena151.endoverhaul.terrain.InvertedShelf}); this feature dresses its
 * downward faces: Driftvine (thick where the seeded life is high, {@code vineQuiet} to {@code vineAlive}, ripe in
 * {@code berryShare} of it at full life), End Rod lanterns on the spires' needle tips ({@code lanternQuiet} to
 * {@code lanternAlive}) and rare small Shelf Crystal Buds pointing down. World gen reads only the seeded life, never the
 * live state; the live life shows in the upfall motes on the client ({@code client/PatchBiomeAmbience}).
 *
 * <p>Reads and writes only the chunk being decorated (a needle tip's neighbours may be read one block into the next
 * chunk, which the region allows), with the seed and the lattice's pure maths: thread safe. Leaves chunks with a
 * structure on or by them alone.
 */
public class InvertedShelfFeature extends Feature<NoneFeatureConfiguration> {
    public InvertedShelfFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        if (!PatchLand.free(level, x0 >> 4, z0 >> 4)) return false;
        var l = EndLattice.forSeed(level.getSeed());
        double life = EndBiomes.potential(l, x0 + 8, z0 + 8);
        double vine = lerp(InvertedShelfConfig.vineQuiet(), InvertedShelfConfig.vineAlive(), life);
        double lantern = lerp(InvertedShelfConfig.lanternQuiet(), InvertedShelfConfig.lanternAlive(), life);
        double berries = InvertedShelfConfig.berryShare() * life;
        double crystal = InvertedShelfConfig.crystalChance();
        int vineMax = Math.max(1, InvertedShelfConfig.vineMaxLength()), vineMin = Math.max(1, InvertedShelfConfig.vineMinLength());
        Growth g = new Growth(vine, vineMin, vineMax, InvertedShelfConfig.vineTipAgeMin(), InvertedShelfConfig.vineTipAgeMax(), berries, lantern, crystal,
                InvertedShelfConfig.mediumCrystalShare());
        // nothing hangs below the range's floor: start the scan just under it, not at the bottom of the world
        int minY = Math.max(level.getMinBuildHeight() + 2, (int) Math.floor(InvertedShelfConfig.shape().floor()) - 1);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(), n = new BlockPos.MutableBlockPos();
        byte[] in = new byte[16]; // 0 not asked, 1 in the biome, 2 not
        boolean changed = false;
        for (int i = 0; i < 256; i++) {
            int lx = i & 15, lz = i >> 4, x = x0 + lx, z = z0 + lz;
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            if (top <= minY) continue;
            int q = (lx >> 2) + (lz >> 2) * 4;
            if (in[q] == 0) in[q] = (byte) (level.getBiome(m.set(x, top, z)).is(ModPatchBiomes.INVERTED_SHELF) ? 1 : 2);
            if (in[q] != 1) continue;
            // walk up from the bottom: every rock block with open air under it is an underside
            boolean airBelow = level.getBlockState(m.set(x, minY - 1, z)).isAir();
            for (int y = minY; y <= top; y++) {
                BlockState st = level.getBlockState(m.set(x, y, z));
                boolean air = st.isAir();
                if (!air && airBelow && rock(st)) changed |= dress(level, r, m.immutable(), n, g);
                airBelow = air;
            }
        }
        return changed;
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * Math.max(0, Math.min(1, t));
    }

    private static boolean rock(BlockState s) {
        return s.is(Blocks.END_STONE);
    }

    /** What a chunk's undersides grow (its config values, with the seeded life already applied). */
    private record Growth(double vine, int vineMin, int vineMax, int ageMin, int ageMax, double berries, double lantern, double crystal, double mediumBud) {}

    /** Dresses one underside block at {@code at}: a lantern on a needle tip, else maybe a vine or a crystal bud. */
    private static boolean dress(WorldGenLevel level, RandomSource r, BlockPos at, BlockPos.MutableBlockPos n, Growth g) {
        BlockPos below = at.below();
        if (!level.getBlockState(below).isAir()) return false;
        boolean needle = true;
        for (Direction d : Direction.Plane.HORIZONTAL)
            if (!level.getBlockState(n.setWithOffset(at, d)).isAir()) {
                needle = false;
                break;
            }
        if (needle) {
            if (r.nextDouble() >= g.lantern()) return false;
            level.setBlock(below, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN), Block.UPDATE_CLIENTS);
            return true;
        }
        double roll = r.nextDouble();
        if (roll < g.vine()) {
            int len = g.vineMin() + r.nextInt(Math.max(1, g.vineMax() - g.vineMin() + 1));
            return hang(level, r, at, len, g.ageMin(), g.ageMax(), g.berries()) > 0;
        }
        if (roll < g.vine() + g.crystal()) {
            BlockState bud = (r.nextDouble() < g.mediumBud() ? ModShelf.MEDIUM_SHELF_CRYSTAL_BUD.get() : ModShelf.SMALL_SHELF_CRYSTAL_BUD.get()).defaultBlockState()
                    .setValue(AmethystClusterBlock.FACING, Direction.DOWN);
            level.setBlock(below, bud, Block.UPDATE_CLIENTS);
            return true;
        }
        return false;
    }

    /** Hangs up to {@code length} Driftvine segments under {@code from}, stopping at anything not air; ripe in {@code berries} of them. */
    static int hang(WorldGenLevel level, RandomSource r, BlockPos from, int length, int ageMin, int ageMax, double berries) {
        int k = 0;
        while (k < length && level.isEmptyBlock(from.below(k + 1)) && from.below(k + 1).getY() > level.getMinBuildHeight() + 1) k++;
        if (k == 0) return 0;
        for (int i = 1; i <= k; i++) {
            boolean tip = i == k;
            BlockState s = (tip ? ModChorus.DRIFTVINE.get().defaultBlockState().setValue(DriftvineBlock.AGE, Math.min(25, ageMin + r.nextInt(Math.max(1, ageMax - ageMin + 1))))
                    : ModChorus.DRIFTVINE_PLANT.get().defaultBlockState()).setValue(Driftvine.BERRIES, r.nextDouble() < berries);
            level.setBlock(from.below(i), s, Block.UPDATE_CLIENTS);
        }
        return k;
    }
}
