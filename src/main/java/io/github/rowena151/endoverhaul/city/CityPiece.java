package io.github.rowena151.endoverhaul.city;

/** An End City piece that carries its city's state, decided once when the city is laid out and saved with it. */
public interface CityPiece {
    CityState endoverhaul$cityState();

    void endoverhaul$setCityState(CityState state);

    /** Whether this is the city's first base floor, the one that holds its altar (the house towers reuse the template). */
    boolean endoverhaul$holdsAltar();
}
