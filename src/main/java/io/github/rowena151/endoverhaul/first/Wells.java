package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.config.WellEntryConfig;
import io.github.rowena151.endoverhaul.lattice.WellRoute;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
        return nearest(level, x, z, ignoreWithin, s -> true);
    }

    private static Optional<FirstWellSites.Site> nearest(ServerLevel level, double x, double z, double ignoreWithin, Predicate<FirstWellSites.Site> want) {
        for (FirstWellSites.Site s : EndLattice.wells(level.getSeed()).near(x, z, EndOverhaulConfig.wellWayfinderRange()))
            if (s.distance(x, z) >= ignoreWithin && want.test(s) && stands(level, s)) return Optional.of(s);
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
     * What the dragon's reward aims at (a Drifting Ender Eye; an unaimed Sealed First Liquid with no road): the nearest
     * standing well within {@code firstWells.wayfinderRange} as {@link #nearest}, else, deep in a domain where none is
     * that near (w5: the wells stand past every domain's edge, 7-8 km from an Eyrie), the nearest found in widening
     * rings out to {@code firstWells.locateFar}. Seeded sites only, filtered by {@link #stands}: no chunk is loaded or
     * generated, so it is safe on the server thread once per use.
     */
    public static Optional<FirstWellSites.Site> locateFar(ServerLevel level, double x, double z, double ignoreWithin) {
        return locateFar(level, x, z, ignoreWithin, s -> true);
    }

    /** As {@link #locateFar(ServerLevel, double, double, double)}, among the wells {@code want} lets through. */
    public static Optional<FirstWellSites.Site> locateFar(ServerLevel level, double x, double z, double ignoreWithin, Predicate<FirstWellSites.Site> want) {
        Optional<FirstWellSites.Site> near = nearest(level, x, z, ignoreWithin, want);
        if (near.isPresent()) return near;
        double max = EndOverhaulConfig.wellLocateFar(), r = Math.max(64, EndOverhaulConfig.wellWayfinderRange());
        FirstWellSites wells = EndLattice.wells(level.getSeed());
        java.util.Set<FirstWellSites.Site> fallen = new java.util.HashSet<>(); // sites already found not standing
        while (r < max) {
            // A standing well found within r is the nearest: every nearer site has been looked at in this ring.
            r = Math.min(max, r * 1.5);
            for (FirstWellSites.Site s : wells.near(x, z, r)) {
                if (s.distance(x, z) < ignoreWithin || fallen.contains(s)) continue;
                if (want.test(s) && stands(level, s)) return Optional.of(s);
                fallen.add(s);
            }
        }
        return Optional.empty();
    }

    /** Whether {@code s} lies past {@code firstWells.wayfinderRange} from End (x, z): a locator then says the First are far. */
    public static boolean far(FirstWellSites.Site s, double x, double z) {
        return s.distance(x, z) > EndOverhaulConfig.wellWayfinderRange();
    }

    /**
     * Where the well road from End (x, z) leads a traveller facing {@code yaw} who last came out of {@code lastFrom}
     * (null: none): {@link WellRoute#pick} over the standing wells within {@code firstWells.roadMaxHop}, else (none at
     * least {@code ignoreWithin} there) the nearest standing well within {@code firstWells.wayfinderRange}. Seeded sites only.
     */
    public static Optional<WellRoute.Point> road(ServerLevel level, double x, double z, double yaw, WellRoute.Point lastFrom, double ignoreWithin) {
        return road(level, x, z, yaw, lastFrom, ignoreWithin, s -> true);
    }

    /** As {@link #road(ServerLevel, double, double, double, WellRoute.Point, double)}, among the wells {@code want} lets through. */
    public static Optional<WellRoute.Point> road(ServerLevel level, double x, double z, double yaw, WellRoute.Point lastFrom, double ignoreWithin,
            Predicate<FirstWellSites.Site> want) {
        List<WellRoute.Point> standing = new ArrayList<>();
        for (FirstWellSites.Site s : EndLattice.wells(level.getSeed()).near(x, z, WellEntryConfig.roadMaxHop()))
            if (s.distance(x, z) >= ignoreWithin && want.test(s) && stands(level, s)) standing.add(new WellRoute.Point(s.x(), s.z()));
        var cfg = new WellRoute.Settings(WellEntryConfig.roadMinHop(), WellEntryConfig.roadMaxHop(), WellEntryConfig.roadConeDegrees(),
                WellEntryConfig.roadSkipLast(), ignoreWithin);
        Optional<WellRoute.Point> to = WellRoute.pick(standing, x, z, yaw, lastFrom, cfg);
        if (to.isPresent()) return to;
        return nearest(level, x, z, Math.max(ignoreWithin, WellEntryConfig.roadMaxHop()), want).map(s -> new WellRoute.Point(s.x(), s.z()));
    }

    /**
     * The well {@code p} has stood at that lies nearest to where they face from End (x, z), however far, at least
     * {@code firstWells.roadMinHop} away if they know one so far (docs/07). Empty if they know no other well.
     */
    public static Optional<WellRoute.Point> known(ServerPlayer p, double x, double z, double yaw) {
        List<WellRoute.Point> mine = new ArrayList<>();
        for (int[] w : KnownWells.of(p).places()) mine.add(new WellRoute.Point(w[0], w[1]));
        return WellRoute.pick(mine, x, z, yaw, null, new WellRoute.Settings(WellEntryConfig.roadMinHop(), Double.MAX_VALUE, 180, false,
                EndOverhaulConfig.sealedDrinkIgnoreWithin()));
    }
}
