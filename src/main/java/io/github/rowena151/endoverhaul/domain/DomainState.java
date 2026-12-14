package io.github.rowena151.endoverhaul.domain;

import java.util.Locale;

/** Life cycle of a dragon domain. */
public enum DomainState {
    /** The dragon lives; the domain thrives. */
    ACTIVE,
    /** The dragon was killed; the domain is dying (Destabilised creatures, city decay). */
    SLAIN,
    /** Fully decayed. */
    ABANDONED;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static DomainState byId(String id) {
        for (DomainState s : values()) if (s.id().equals(id)) return s;
        return null;
    }
}
