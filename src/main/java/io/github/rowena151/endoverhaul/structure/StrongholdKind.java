package io.github.rowena151.endoverhaul.structure;

/**
 * Who holds a Threshold Stronghold now (docs/23): the builders' survey station is the same one everywhere, what came
 * after them is not. Pure; the shares are {@code config/StrongholdConfig}.
 */
public enum StrongholdKind {
    /** Pillagers found it and are copying the charts: their camp round the stair, a few of them inside. */
    CAMP("camp", "Pillagers' survey camp"),
    /** Nobody ever found it: far down, its stair fallen in, dark, silverfish in the walls. */
    SEALED("sealed", "sealed ruin"),
    /** Vindicators took it, broke the doors in and barricaded it against whoever comes next. */
    HOLD("hold", "Vindicators' hold"),
    /** An Evoker studies how the builders shut living things up in stone; the camp outside has been left. */
    STUDY("study", "Evoker's study");

    private final String id, title;

    StrongholdKind(String id, String title) {
        this.id = id;
        this.title = title;
    }

    /** Its name in commands and in the saved piece. */
    public String id() {
        return id;
    }

    /** Its name in the admin commands' answers. */
    public String title() {
        return title;
    }

    public static StrongholdKind of(String id) {
        for (StrongholdKind k : values()) if (k.id.equals(id)) return k;
        return CAMP;
    }

    /** The kind at {@code roll} in [0, 1), each as often as its share of the sum (all shares 0: a camp). */
    public static StrongholdKind pick(double roll, double camp, double sealed, double hold, double study) {
        double at = roll * (camp + sealed + hold + study);
        if (at < sealed) return SEALED;
        if (at < sealed + hold) return HOLD;
        if (at < sealed + hold + study) return STUDY;
        return CAMP;
    }
}
