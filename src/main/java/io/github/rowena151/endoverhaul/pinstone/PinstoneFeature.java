package io.github.rowena151.endoverhaul.pinstone;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModPinstone;
import io.github.rowena151.endoverhaul.worldgen.EndBiomes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Pinstone veins in the End caves (docs/19): {@code pinstone.veinTries} tries a chunk, each setting with a chance by the
 * chunk's distance from its nearest domain's centre ({@link PinstoneMath#chance}): thickest under the dragon's own
 * island, thinner to the domain's edge, rare in the Wastes, none in the deep Wastes. A try that sets finds open cave air
 * inside an island (as the cave decoration does: under {@code caves.roofThickness} of rock with a roof close overhead),
 * then a wall, floor or roof of End Stone beside it, and grows a vein of {@code pinstone.veinMin..veinMax} blocks through
 * that End Stone. The distance comes from the lattice's pure maths and the seed, fixed at world creation, never from
 * the live domain; it reads and writes only its own chunk. Thread safe (C2ME), and no ServerLevel.
 * Runs in the underground decoration step, before the Void Slate pass, which leaves Pinstone alone.
 */
public class PinstoneFeature extends Feature<NoneFeatureConfiguration> {
    /** Blocks placed so far this run (the smoke test logs it). */
    public static final java.util.concurrent.atomic.AtomicLong PLACED = new java.util.concurrent.atomic.AtomicLong();

    public PinstoneFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        int tries = EndOverhaulConfig.pinstoneVeinTries();
        if (tries <= 0 || !EndOverhaulConfig.cavesEnabled()) return false;
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        int x0 = ctx.origin().getX() & ~15, z0 = ctx.origin().getZ() & ~15;
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        double mx = x0 + 8.5, mz = z0 + 8.5;
        boolean deep = EndBiomes.zone(l, mx, mz) == EndZones.Zone.DEEP;
        double chance = PinstoneMath.chance(EndBiomes.domainFraction(l, mx, mz), deep, EndOverhaulConfig.pinstoneChanceCentre(),
                EndOverhaulConfig.pinstoneChanceEdge(), EndOverhaulConfig.pinstoneChanceWastes());
        if (chance <= 0) return false;
        int minY = EndOverhaulConfig.cavesMinY(), maxY = EndOverhaulConfig.cavesMaxY();
        BlockState pin = ModPinstone.PINSTONE.get().defaultBlockState();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (int t = 0; t < tries; t++) {
            if (r.nextDouble() >= chance) continue;
            BlockPos seed = null;
            for (int a = 0; a < 8 && seed == null; a++) {
                int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
                int y = minY + r.nextInt(Math.max(1, maxY - minY + 1));
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                if (top - y < EndOverhaulConfig.cavesRoof() || !level.getBlockState(m.set(x, y, z)).isAir()) continue;
                if (!io.github.rowena151.endoverhaul.crawler.SeamCrawlerSpawner.roofWithin(level, m, EndOverhaulConfig.cavesRoofReach())) continue;
                Direction d = Direction.getRandom(r);
                for (int i = 1; i <= 4; i++) {
                    int bx = x + d.getStepX() * i, by = y + d.getStepY() * i, bz = z + d.getStepZ() * i;
                    if (!inChunk(bx, bz, x0, z0)) break;
                    BlockState s = level.getBlockState(m.set(bx, by, bz));
                    if (s.is(Blocks.END_STONE)) {
                        seed = m.immutable();
                        break;
                    }
                    if (!s.isAir()) break;
                }
            }
            if (seed != null) placed += vein(level, r, seed, x0, z0, pin);
        }
        if (placed > 0) PLACED.addAndGet(placed);
        return placed > 0;
    }

    /** A vein grown from {@code start} through End Stone in this chunk; how many blocks it set. */
    private static int vein(WorldGenLevel level, RandomSource r, BlockPos start, int x0, int z0, BlockState pin) {
        int size = PinstoneMath.veinSize(EndOverhaulConfig.pinstoneVeinMin(), EndOverhaulConfig.pinstoneVeinMax(), r.nextDouble());
        List<BlockPos> vein = new ArrayList<>();
        level.setBlock(start, pin, 2);
        vein.add(start);
        for (int a = 0; a < size * 8 && vein.size() < size; a++) {
            BlockPos p = vein.get(r.nextInt(vein.size())).relative(Direction.getRandom(r));
            if (!inChunk(p.getX(), p.getZ(), x0, z0) || !level.getBlockState(p).is(Blocks.END_STONE)) continue;
            level.setBlock(p, pin, 2);
            vein.add(p);
        }
        return vein.size();
    }

    private static boolean inChunk(int x, int z, int x0, int z0) {
        return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16;
    }
}
