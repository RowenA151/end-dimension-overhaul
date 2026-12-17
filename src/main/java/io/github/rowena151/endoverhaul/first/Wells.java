package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;

/**
 * The First's wells in a running world: the pure sites ({@link FirstWellSites}, {@code EndLattice.wells}) less any an
 * End City kept off (the well set's exclusion zone). No chunk is loaded or generated to answer.
 */
public final class Wells {
    private Wells() {}

    /** Whether a well really stands at site {@code s} of {@code level} (the End): no End City kept it off. */
    public static boolean stands(ServerLevel level, FirstWellSites.Site s) {
        var cities = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getHolder(BuiltinStructureSets.END_CITIES);
        return cities.isEmpty() || !level.getChunkSource().getGeneratorState().hasStructureChunkInRange(cities.get(), s.chunkX(), s.chunkZ(), 3);
    }

    /** The nearest standing well to (x, z) within {@code firstWells.wayfinderRange}, at least {@code ignoreWithin} away. */
    public static Optional<FirstWellSites.Site> nearest(ServerLevel level, double x, double z, double ignoreWithin) {
        for (FirstWellSites.Site s : EndLattice.wells(level.getSeed()).near(x, z, EndOverhaulConfig.wellWayfinderRange()))
            if (s.distance(x, z) >= ignoreWithin && stands(level, s)) return Optional.of(s);
        return Optional.empty();
    }

    /**
     * What a locator (a Drifting Ender Eye, an End Rod on a Wayfinder stone) at (x, z) of the End aims at, at least
     * {@code ignoreWithin} away: the nearest unsealed Lattice Gate while {@code latticeGates.travel} is on, else the
     * nearest standing well. Seeded sites only: no chunk is loaded or generated.
     */
    public static Optional<io.github.rowena151.endoverhaul.lattice.Locators.Target> locate(ServerLevel level, double x, double z, double ignoreWithin) {
        var seals = io.github.rowena151.endoverhaul.travel.LatticeSeals.get(level.getServer());
        return io.github.rowena151.endoverhaul.lattice.Locators.nearest(EndOverhaulConfig.latticeTravel(), x, z, ignoreWithin,
                EndLattice.gates(level.getSeed()), EndOverhaulConfig.driftRange(), g -> !seals.sealed(g.x(), g.z()),
                EndLattice.wells(level.getSeed()), EndOverhaulConfig.wellWayfinderRange(), s -> stands(level, s));
    }
}
