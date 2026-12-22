package io.github.rowena151.endoverhaul.dragon;

/** A dragon's temper (free of Minecraft types): how it takes whoever is near while no one has provoked it. */
public enum DragonMood {
    /** Curled up, its eyes shut. */
    ASLEEP,
    /** Still curled up, but its head is up and it watches someone. */
    REST_WATCH,
    /** Up on its perch, or on the wing, and at peace. */
    ALERT,
    /** Someone stands too close to its perch: it stands over them and growls. */
    WARN,
    /** Provoked. */
    FIGHTING;

    /**
     * @param near    blocks to the nearest player it has noticed (negative: none)
     * @param curled  lying curled up on its perch; {@code perched}: on its perch, up or curled
     * @param deep    so deep asleep (a Hush) that no one near stirs it
     */
    public static DragonMood of(boolean calm, boolean perched, boolean curled, boolean deep, double near, double warn) {
        if (!calm) return FIGHTING;
        if (!perched) return ALERT;
        if (deep) return curled ? ASLEEP : ALERT;
        if (near >= 0 && near <= warn) return WARN;
        if (!curled) return ALERT;
        return near >= 0 ? REST_WATCH : ASLEEP;
    }
}
