package io.github.rowena151.endoverhaul.city;

/** An End City piece that carries its city's state, decided once when the city is laid out and saved with it. */
public interface CityPiece {
    CityState endoverhaul$cityState();

    void endoverhaul$setCityState(CityState state);

    /** Whether this is the top of the city's tallest tower, whose roof holds the altar ({@link CityTops}). */
    boolean endoverhaul$holdsAltar();

    default void endoverhaul$setHoldsAltar() {}

    /**
     * Whether this piece is the altar's tower or part of the way to it from the city's foot ({@link CityTops}): it
     * wears like the rest of a Decaying City, but never breaks off or leans.
     */
    default boolean endoverhaul$sound() {
        return false;
    }

    default void endoverhaul$setSound() {}

    /** The piece this one was built onto as the city was laid out; null for the first, and for any read from a save. */
    @javax.annotation.Nullable
    default CityPiece endoverhaul$builtOn() {
        return null;
    }

    default void endoverhaul$setBuiltOn(CityPiece onto) {}

    /** Where one steps off the stair of the undercroft below, in the city's first room; null: it has none ({@link CityRooms}). */
    @javax.annotation.Nullable
    default net.minecraft.core.BlockPos endoverhaul$stairHead() {
        return null;
    }

    default void endoverhaul$setStairHead(net.minecraft.core.BlockPos head) {}

    /** Whether the city has a yard before the door of this, its first room, where its Yoked is ({@link CityYard}). */
    default boolean endoverhaul$yard() {
        return false;
    }

    default void endoverhaul$setYard() {}

    /** No lean cut: the piece's tower stands, or breaks only where its quarter's ruin breaks it ({@link CityRuin}). */
    int NO_CUT = Integer.MIN_VALUE;

    /**
     * Where a Decaying City tower whose top leans or lies fallen ({@link CityLeanPiece}) was cut: everything of this
     * piece from about this height up is drawn tipped by the lean piece instead. {@link #NO_CUT} for any other piece.
     */
    default int endoverhaul$leanCut() {
        return NO_CUT;
    }

    default void endoverhaul$setLeanCut(int y) {}
}
