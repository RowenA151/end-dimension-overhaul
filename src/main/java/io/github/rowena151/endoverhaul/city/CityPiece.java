package io.github.rowena151.endoverhaul.city;

/** An End City piece that carries its city's state, decided once when the city is laid out and saved with it. */
public interface CityPiece {
    CityState endoverhaul$cityState();

    void endoverhaul$setCityState(CityState state);

    /** Whether this is the city's first base floor, the one that holds its altar (the house towers reuse the template). */
    boolean endoverhaul$holdsAltar();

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
