package io.github.rowena151.endoverhaul.bloom;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.DomainLife;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.worldgen.ChainPostFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Breathblooms on Chorus Grove floors, in small patches, likelier toward the Eyrie, each set into a block of Breath Moss. Writes only inside its own chunk
 * and reads only lattice maths and that chunk, so it is safe on any world-gen thread.
 */
public class BreathbloomFeature extends Feature<NoneFeatureConfiguration> {
    public BreathbloomFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int x0 = o.getX() & ~15, z0 = o.getZ() & ~15;
        ClusterLattice l = EndLattice.forSeed(level.getSeed());
        if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.zone(l, x0 + 8.5, z0 + 8.5) != EndZones.Zone.GROVE) return false;
        int e = l.settings().endScale();
        double x = (x0 + 8.5) / e, z = (z0 + 8.5) / e;
        io.github.rowena151.endoverhaul.lattice.Domain c = l.nearestEdgeDomain(x, z); // main or wild, as Domains.livingAt sees it
        double d = Math.min(1.0, c.distance(x, z) / Math.max(1, c.radius()));
        // The Enhanced Grove (T13): denser on the Eyrie's own island.
        double chance = io.github.rowena151.endoverhaul.worldgen.EyrieGen.decorationFactor(level.getSeed(), x0 + 8.5, z0 + 8.5) * ChainPostFeature.chance(d, EndOverhaulConfig.bloomPatchChanceCenter(), EndOverhaulConfig.bloomPatchChanceEdge());
        if (r.nextDouble() >= Math.min(1.0, chance)) return false;
        // World gen places the potential (V1-D): the buds stand open with the power of where they stand, never
        // reading the live state; their first check (scheduled below) shuts them where the dragon is dead.
        BlockState bud = ModBloom.BREATHBLOOM.get().defaultBlockState();
        int cx = x0 + 3 + r.nextInt(10), cz = z0 + 3 + r.nextInt(10), placed = 0;
        if (io.github.rowena151.endoverhaul.worldgen.EndBiomes.groveDepth(l, cx, cz) <= 0) return false; // in the pocket itself
        // A patch brings one bed of moss with it, not a block under each bloom (Dec 23).
        for (int bx = cx - 2; bx <= cx + 2; bx++)
            for (int bz = cz - 2; bz <= cz + 2; bz++) {
                if (Math.hypot(bx - cx, bz - cz) > 1.3 + r.nextDouble() || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(level.getSeed(), bx, bz)) continue;
                BlockPos g = new BlockPos(bx, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, bx, bz) - 1, bz);
                if (level.getBlockState(g.above()).isAir() && level.getBlockState(g).is(io.github.rowena151.endoverhaul.registry.ModGround.BREATH_MOSS_REPLACEABLE))
                    level.setBlock(g, ModBloom.BREATH_MOSS.get().defaultBlockState(), 2);
            }
        for (int i = 0; i < EndOverhaulConfig.bloomPatchTries(); i++) {
            int bx = cx + r.nextInt(5) - 2, bz = cz + r.nextInt(5) - 2;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, bx, bz);
            if (y <= level.getMinBuildHeight() + 1) continue;
            BlockPos p = new BlockPos(bx, y, bz);
            if (!level.getBlockState(p).isAir() || !io.github.rowena151.endoverhaul.worldgen.EyrieGen.clear(level.getSeed(), bx, bz)) continue;
            // Blooms root only in Breath Moss: on the bed.
            if (!bud.canSurvive(level, p)) continue;
            int power = DomainLife.bloomPower(c.distance((bx + 0.5) / e, (bz + 0.5) / e), c.radius());
            level.setBlock(p, power > 0 ? bud.setValue(BreathbloomBlock.OPEN, true).setValue(BreathbloomBlock.POWER, power) : bud, 2);
            if (power > 0) level.scheduleTick(p, bud.getBlock(), EndOverhaulConfig.bloomRecheckTicks() + r.nextInt(40));
            placed++;
        }
        return placed > 0;
    }
}
