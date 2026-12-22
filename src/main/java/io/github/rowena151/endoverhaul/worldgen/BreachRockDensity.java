package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * The rock a Deep Breach adds to the End's noise ({@code endoverhaul:deep_breach}; the router takes the max of it and
 * the rest, after the cave biomes are cut): the forced keel round the Throat and the landing slab under it
 * ({@link CaveSites#inKeel}, {@link CaveSites#inSlab}). Never solid inside the shaft or the Throat.
 *
 * <p>Thread safe: pure site maths, cached per lattice. Never touches a level.
 */
public final class BreachRockDensity implements DensityFunction.SimpleFunction, CellFold {
    public static final BreachRockDensity INSTANCE = new BreachRockDensity();
    public static final MapCodec<BreachRockDensity> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final KeyDispatchDataCodec<BreachRockDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private BreachRockDensity() {}

    @Override
    public double compute(FunctionContext ctx) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return -1;
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.breachIndex(l);
        if (k < 0) return -1;
        int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
        // no breach's keel or landing slab reaches outside its kind's y band (checked before the per-thread look-ups)
        CaveSites.Kind kind = sites.kinds().get(k);
        if (y < kind.breachMinY() || y > kind.breachMaxY()) return -1;
        CaveSites.Site[] near = CaveBiomeDensity.Columns.near(CaveBiomeDensity.COLUMNS.get(), sites, x, z);
        CaveSites.Site s = near == null ? null : near[k];
        if (s == null || s.kind().breach() == null) return -1;
        return CaveSites.inKeel(s, x, y, z) || CaveSites.inSlab(s, x, y, z) ? 1 : -1;
    }

    @Override
    public boolean foldsMax() {
        return true;
    }

    @Override
    public void fold(double[] a, Cell cell) {
        ClusterLattice l = EndLattice.activeOrNull();
        if (l == null) return;
        CaveSites sites = CaveBiomeDensity.sites(l);
        int k = CaveBiomeDensity.breachIndex(l);
        if (k < 0) return;
        CaveSites.Kind kind = sites.kinds().get(k);
        if (cell.yTop() < kind.breachMinY() || cell.y0 > kind.breachMaxY()) return;
        CaveBiomeDensity.Columns columns = CaveBiomeDensity.COLUMNS.get();
        for (int dx = 0; dx < cell.w; dx++)
            for (int dz = 0; dz < cell.w; dz++) {
                int x = cell.x0 + dx, z = cell.z0 + dz;
                CaveSites.Site[] near = CaveBiomeDensity.Columns.near(columns, sites, x, z);
                CaveSites.Site s = near == null ? null : near[k];
                if (s == null || s.kind().breach() == null) continue;
                for (int dy = 0; dy < cell.h; dy++) {
                    int y = cell.y0 + dy;
                    if (y >= kind.breachMinY() && y <= kind.breachMaxY() && (CaveSites.inKeel(s, x, y, z) || CaveSites.inSlab(s, x, y, z)))
                        a[cell.index(dx, dy, dz)] = Math.max(a[cell.index(dx, dy, dz)], 1);
                }
            }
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
