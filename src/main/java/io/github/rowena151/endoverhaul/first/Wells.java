package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.config.WellEntryConfig;
import io.github.rowena151.endoverhaul.lattice.WellRoute;
import java.util.ArrayList;
import java.util.List;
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
     * {@code ignoreWithin} away: the nearest standing well within {@code firstWells.wayfinderRange}. Seeded sites
     * only: no chunk is loaded or generated.
     */
    public static Optional<FirstWellSites.Site> locate(ServerLevel level, double x, double z, double ignoreWithin) {
        return nearest(level, x, z, ignoreWithin);
    }

    /**
     * Where the well road from End (x, z) leads a traveller facing {@code yaw} who last came out of {@code lastFrom}
     * (null: none): {@link WellRoute#pick} over the standing wells within {@code firstWells.roadMaxHop}, else (none at
     * least {@code ignoreWithin} there) the nearest standing well within {@code firstWells.wayfinderRange}. Seeded sites only.
     */
    public static Optional<WellRoute.Point> road(ServerLevel level, double x, double z, double yaw, WellRoute.Point lastFrom, double ignoreWithin) {
        List<WellRoute.Point> standing = new ArrayList<>();
        for (FirstWellSites.Site s : EndLattice.wells(level.getSeed()).near(x, z, WellEntryConfig.roadMaxHop()))
            if (s.distance(x, z) >= ignoreWithin && stands(level, s)) standing.add(new WellRoute.Point(s.x(), s.z()));
        var cfg = new WellRoute.Settings(WellEntryConfig.roadMinHop(), WellEntryConfig.roadMaxHop(), WellEntryConfig.roadConeDegrees(),
                WellEntryConfig.roadSkipLast(), ignoreWithin);
        Optional<WellRoute.Point> to = WellRoute.pick(standing, x, z, yaw, lastFrom, cfg);
        if (to.isPresent()) return to;
        return nearest(level, x, z, Math.max(ignoreWithin, WellEntryConfig.roadMaxHop())).map(s -> new WellRoute.Point(s.x(), s.z()));
    }
}
