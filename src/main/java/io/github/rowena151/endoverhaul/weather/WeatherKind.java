package io.github.rowena151.endoverhaul.weather;

/** A living domain's weather. Pure: no Minecraft types, so the scheduler unit tests. */
public enum WeatherKind {
    CLEAR("clear"),
    DRAGON_STORM("dragon_storm"),
    EMBER_FALL("ember_fall"),
    HUSH("hush"),
    MOTE_SWARM("mote_swarm");

    private final String id;

    WeatherKind(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static WeatherKind byId(String id) {
        for (WeatherKind k : values()) if (k.id.equals(id)) return k;
        return null;
    }

    public static WeatherKind byOrdinal(int i) {
        WeatherKind[] v = values();
        return i >= 0 && i < v.length ? v[i] : CLEAR;
    }
}
