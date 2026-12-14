package io.github.rowena151.endoverhaul.city;

/** An End City piece that carries its city's state, decided once when the city is laid out and saved with it. */
public interface CityPiece {
    CityState endoverhaul$cityState();

    void endoverhaul$setCityState(CityState state);
}
