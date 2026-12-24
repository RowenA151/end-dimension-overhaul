package io.github.rowena151.endoverhaul.dungeon;

import io.github.rowena151.endoverhaul.dungeon.TrialHalls.Chamber;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls.Kind;
import java.util.List;

/**
 * What each trial dungeon was made for and who lives in it now (Rowen 2026-12-23: "These aren't just boxes to kill creatures.
 * Something at some point in time must have made these and or still inhabits these"; the briefs are docs/23). Its side rooms and
 * Trial chambers are the ones that use needed; its work room and den are built by {@code structure.HallsWork} and
 * {@code structure.HallsDen}. Pure: no Minecraft types.
 */
public enum HallsPurpose {
    /** The First grafted chorus here until it stayed where it grew. */
    GRAFTING(ArenaStyle.HOLLOW_PITH, Dweller.CRAWLERS, Dweller.ENDERMEN, List.of(Kind.STORE), List.of(Kind.POOL, Kind.FALLEN), List.of(Chamber.TERRACE, Chamber.PIT, Chamber.CAVERN)),
    /** The First let their own liquid settle here before it went to the wells. */
    SETTLING(ArenaStyle.DROWNED_CISTERN, Dweller.TEAR_CUBES, Dweller.ENDERMEN, List.of(Kind.STORE, Kind.SHRINE), List.of(Kind.POOL, Kind.FALLEN), List.of(Chamber.PIT, Chamber.ROTUNDA, Chamber.PLATFORM)),
    /** The First grew their light here: duskcaps on racks, in the dark. */
    RACKS(ArenaStyle.SPOREHALL, Dweller.CRAWLERS, Dweller.CRAWLERS, List.of(Kind.STORE), List.of(Kind.POOL, Kind.FALLEN), List.of(Chamber.TERRACE, Chamber.CROSSING, Chamber.CAVERN)),
    /** The footing and guardroom of a city's tower, which came down into it. */
    FOOTING(ArenaStyle.FALLEN_SPIRE, Dweller.CITY, Dweller.CITY, List.of(Kind.STORE), List.of(Kind.FALLEN), List.of(Chamber.CAVERN, Chamber.CROSSING, Chamber.PLATFORM)),
    /** The Overworld's builders made the Threshold Keepers here. */
    FORGE(ArenaStyle.CHAIN_FORGE, Dweller.KEEPERS_OWN, Dweller.CHAINBOUND, List.of(Kind.CELLS, Kind.STORE), List.of(Kind.POOL), List.of(Chamber.PIT, Chamber.PLATFORM, Chamber.CROSSING)),
    /** A halt on the First's road between two wells. */
    HALT(ArenaStyle.LONG_ROAD, Dweller.ENDERMEN, Dweller.ENDERMEN, List.of(Kind.STORE, Kind.SHRINE), List.of(Kind.POOL, Kind.FALLEN), List.of(Chamber.NAVE, Chamber.CROSSING, Chamber.TERRACE)),
    /** The Overworld's builders' survey shelter. */
    SURVEY(ArenaStyle.WAYFARER, Dweller.SHELLLESS, Dweller.CRAWLERS, List.of(Kind.STORE), List.of(Kind.POOL, Kind.FALLEN), List.of(Chamber.CROSSING, Chamber.PIT, Chamber.ROTUNDA)),
    /** Shelf crystal was cut here for a city's lamps. */
    CUTTING(ArenaStyle.HIVE_SPIRE, Dweller.CITY, Dweller.CHIME_CRAWLERS, List.of(Kind.STORE), List.of(Kind.FALLEN), List.of(Chamber.PLATFORM, Chamber.ROTUNDA, Chamber.TERRACE)),
    /** The First's ropewalk: tendrils twisted into cable. */
    ROPEWALK(ArenaStyle.DROWNED_CURTAIN, Dweller.CRAWLERS, Dweller.CRAWLERS, List.of(Kind.STORE), List.of(Kind.POOL, Kind.FALLEN), List.of(Chamber.NAVE, Chamber.PLATFORM, Chamber.CAVERN)),
    /** Where the First set down what their hands could no longer use. */
    NICHES(ArenaStyle.SUNKEN_RELIQUARY, Dweller.ENDERMEN, Dweller.ENDERMEN, List.of(Kind.SHRINE), List.of(Kind.STORE, Kind.FALLEN), List.of(Chamber.NAVE, Chamber.ROTUNDA, Chamber.CROSSING)),
    /** The city builders learned here to build where up is down. */
    INVERTED(ArenaStyle.UPTURNED, Dweller.CITY, Dweller.CITY, List.of(Kind.STORE), List.of(Kind.FALLEN), List.of(Chamber.PLATFORM, Chamber.PIT, Chamber.TERRACE)),
    /** The First tuned crystal here until it held a note. */
    TUNING(ArenaStyle.CHIME_WARREN, Dweller.CHIME_CRAWLERS, Dweller.CHIME_CRAWLERS, List.of(Kind.SHRINE, Kind.STORE), List.of(Kind.POOL, Kind.FALLEN), List.of(Chamber.ROTUNDA, Chamber.NAVE, Chamber.CAVERN)),
    /** Where those of the First who had set for good were laid. */
    BIERS(ArenaStyle.LANTERN_CRYPT, Dweller.CRAWLERS, Dweller.ENDERMEN, List.of(Kind.SHRINE), List.of(Kind.FALLEN), List.of(Chamber.NAVE, Chamber.CROSSING, Chamber.PIT)),
    /** The yards under an End City; the roost is its den. */
    YARDS(null, Dweller.CITY, Dweller.CITY, List.of(Kind.ROOST, Kind.STORE, Kind.CELLS), List.of(Kind.NURSERY, Kind.POOL, Kind.SHRINE),
            List.of(Chamber.HALL, Chamber.DRYDOCK, Chamber.GARDEN, Chamber.CROSSING, Chamber.PIT));

    /** Who lives there now: whose den it is and whose traces lie about. The trial's creatures are the same side's. */
    public enum Dweller { CRAWLERS, CHIME_CRAWLERS, CHAINBOUND, ENDERMEN, CITY, SHELLLESS, KEEPERS_OWN, TEAR_CUBES;
        /** Whether they web what they live in. */
        public boolean webs() {
            return this == CRAWLERS || this == CHIME_CRAWLERS || this == CHAINBOUND;
        }
    }

    /** The look it is built in; null under a city. */
    public final ArenaStyle style;
    private final Dweller alive, quiet;
    /** Side rooms with a lesser vault and without, and the chambers its work was done in. */
    final List<Kind> vaults, sides;
    final List<Chamber> chambers;

    /** Whether the Overworld's builders built the place themselves; anywhere else they set their Trial Core in another people's floor. */
    public boolean theirs() {
        return this == FORGE || this == SURVEY;
    }

    /** Whether a Shellward was left to mind the store: the Overworld's builders made them, and left some in the cities. */
    public boolean minded() {
        return theirs() || this == YARDS;
    }

    HallsPurpose(ArenaStyle style, Dweller alive, Dweller quiet, List<Kind> vaults, List<Kind> sides, List<Chamber> chambers) {
        this.style = style;
        this.alive = alive;
        this.quiet = quiet;
        this.vaults = vaults;
        this.sides = sides;
        this.chambers = chambers;
    }

    public Dweller dweller(boolean life) {
        return life ? alive : quiet;
    }

    /** The purpose of the halls built in {@code style}; null: those under a city. */
    public static HallsPurpose of(ArenaStyle style) {
        for (HallsPurpose p : values()) if (p.style == style) return p;
        return SURVEY;
    }
}
