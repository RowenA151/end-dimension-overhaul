package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * The rock a Deep Breach adds to the End's noise ({@code endoverhaul:deep_breach}; the router takes the max of it and
 * the rest, after the cave biomes are cut): the forced keel round the Throat and the landing slab under it
 * ({@link CaveSites#inKeel}, {@link CaveSites#inSlab}). Never solid inside the shaft or the Throat.
 *
 * <p>Thread safe: pure site maths, cached per lattice. Never touches a level.
 */
public final class BreachRockDensity implements DensityFunction.SimpleFunction {
    public static final BreachRockDensity INSTANCE = new BreachRockDensity();
    public static final MapCodec<BreachRockDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<BreachRockDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private BreachRockDensity() {}

    @Override
    public double compute(FunctionContext ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return -1;
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.kindIndex(sites, UnderBiomes.DEEP_BREACH);
        if (k < 0) return -1;
        int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
        CaveSites.Site s = sites.near(k, x, z);
        if (s == null || s.kind().breach() == null) return -1;
        return CaveSites.inKeel(s, x, y, z) || CaveSites.inSlab(s, x, y, z) ? 1 : -1;
    }

    @Override
    public double minValue() {
        return -1;
    }

    @Override
    public double maxValue() {
        return 1;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
