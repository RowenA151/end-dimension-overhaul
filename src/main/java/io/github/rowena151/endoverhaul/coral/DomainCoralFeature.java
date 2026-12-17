package io.github.rowena151.endoverhaul.coral;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import io.github.rowena151.endoverhaul.worldgen.ChainPostFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Patches of Domain Coral on the End Stone of domain land, likelier toward the Eyrie (every domain starts alive). Uses
 * only the seed's lattice and the chunk being decorated, so it is safe on any world-gen thread.
 */
public class DomainCoralFeature extends Feature<NoneFeatureConfiguration> {
    public DomainCoralFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Whether chunk (cx, cz) holds a coral patch: a fixed roll per chunk, likelier toward the Eyrie. */
    public static boolean holdsPatch(long seed, ClusterLattice l, int cx, int cz) {
        int e = l.settings().endScale();
        double x = (cx * 16 + 8.0) / e, z = (cz * 16 + 8.0) / e;
        // Any dragon's domain, main or wild (V1-D), by the seeded nests: never the live state.
        var dom = l.domainAt(x, z);
        if (dom.isEmpty()) return false;
        double d = dom.get().distance(x, z) / Math.max(1, dom.get().radius());
        return io.github.rowena151.endoverhaul.city.CityState.roll(seed, cx, 0, cz, 11)
                < io.github.rowena151.endoverhaul.worldgen.EyrieGen.decorationFactor(seed, cx * 16 + 8.0, cz * 16 + 8.0) * ChainPostFeature.chance(d, EndOverhaulConfig.coralChanceCenter(), EndOverhaulConfig.coralChanceEdge());
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int cx = o.getX() >> 4, cz = o.getZ() >> 4;
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        if (!holdsPatch(level.getSeed(), l, cx, cz)) return false;
        int e = l.settings().endScale();
        BlockState coral = ModCoral.DOMAIN_CORAL.get().defaultBlockState();
        int placed = 0, size = EndOverhaulConfig.coralPatchSize();
        for (int t = 0; t < 4 && placed == 0; t++) {
            // A patch centre a little inside the chunk, so the patch stays in the chunks this feature may write.
            int px = (cx << 4) + 3 + r.nextInt(10), pz = (cz << 4) + 3 + r.nextInt(10);
            for (int i = 0; i < size * 3 && placed < size; i++) {
                int x = px + r.nextInt(7) - 3, z = pz + r.nextInt(7) - 3;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                if (y <= level.getMinBuildHeight() + 1) continue;
                BlockPos at = new BlockPos(x, y, z);
                if (!level.getBlockState(at).isAir() || !DomainCoralBlock.ground(level.getBlockState(at.below())) || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(level.getSeed(), x, z)) continue;
                // Each coral inside the domain itself, or it would bleach at its first tick.
                double bx = (x + 0.5) / e, bz = (z + 0.5) / e;
                if (l.domainAt(bx, bz).isEmpty()) continue;
                level.setBlock(at, coral, Block.UPDATE_CLIENTS);
                placed++;
                if (r.nextDouble() < EndOverhaulConfig.coralFanGenChance()) fanBeside(level, at, r, l, e);
            }
            if (placed > 0) wallFans(level, px, pz, r, l, e);
        }
        return placed > 0;
    }

    /** A floor fan in a free spot beside {@code at}, on End Stone, inside this chunk and the domain. */
    private static void fanBeside(WorldGenLevel level, BlockPos at, RandomSource r, ClusterLattice l, int e) {
        Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        BlockPos q = at.relative(d);
        if (!sameChunk(q, at) || !inDomain(l, e, q)) return;
        if (level.getBlockState(q).isAir() && DomainCoralBlock.ground(level.getBlockState(q.below())))
            level.setBlock(q, ModCoral.DOMAIN_CORAL_FAN.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Wall fans on bare End Stone sides near the patch centre: the first air block beside a sturdy End Stone face. */
    private static void wallFans(WorldGenLevel level, int px, int pz, RandomSource r, ClusterLattice l, int e) {
        BlockState wall = ModCoral.DOMAIN_CORAL_WALL_FAN.get().defaultBlockState();
        BlockPos centre = new BlockPos(px, 0, pz);
        for (int i = 0; i < EndOverhaulConfig.coralWallFanTries(); i++) {
            int x = px + r.nextInt(7) - 3, z = pz + r.nextInt(7) - 3;
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            BlockPos at = new BlockPos(x, top - 1 - r.nextInt(4), z);
            if (!sameChunk(at, centre) || !level.getBlockState(at).isAir() || !inDomain(l, e, at) || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(level.getSeed(), x, z)) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState s = wall.setValue(DomainCoralWallFanBlock.FACING, d);
                if (sameChunk(at.relative(d.getOpposite()), centre) && s.canSurvive(level, at)) {
                    level.setBlock(at, s, Block.UPDATE_CLIENTS);
                    break;
                }
            }
        }
    }

    private static boolean sameChunk(BlockPos a, BlockPos b) {
        return a.getX() >> 4 == b.getX() >> 4 && a.getZ() >> 4 == b.getZ() >> 4;
    }

    private static boolean inDomain(ClusterLattice l, int e, BlockPos p) {
        double bx = (p.getX() + 0.5) / e, bz = (p.getZ() + 0.5) / e;
        return l.domainAt(bx, bz).isPresent();
    }
}
