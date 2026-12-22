package io.github.rowena151.endoverhaul.custodian;

/**
 * The Custodian's one rule and its end, as plain maths (docs/19): watched, it is slow and its plates are shut; unwatched,
 * it blinks and lands open; Pinned or in a Pinstone field it never blinks; its floors are a box round the top vault; and
 * over its city's days of decay its plates fall away until it walks out a Peeled. Pure Java, unit tested.
 */
public final class CustodianRules {
    private CustodianRules() {}

    /** The share of a hit it takes: all of it while its plates stand open, {@code shut} otherwise. */
    public static double damageShare(boolean open, double shut) {
        return open ? 1.0 : Math.max(0, Math.min(1, shut));
    }

    /**
     * Whether it blinks now: someone to go for, nobody watching it, nothing pinning it, the last blink long enough ago,
     * and the target not already within {@code minDistance} (then it just walks).
     */
    public static boolean mayBlink(boolean hasTarget, boolean watched, boolean pinned, long ticksSinceBlink, int cooldown, double distance, double minDistance) {
        return hasTarget && !watched && !pinned && ticksSinceBlink >= cooldown && distance >= minDistance;
    }

    /** Whether this blink is a feint, with another straight after it: once a blink, below {@code below} of its health. */
    public static boolean feints(double health, double below, boolean feinted) {
        return !feinted && health < below;
    }

    /**
     * Whether its plates are held shut by watching: with someone to go for, only that one's gaze counts (others may look
     * all they like, so one player baits a blink while another strikes), unless {@code anyWatcherShuts}; with nobody to
     * go for, anyone's gaze stills it on its round.
     */
    public static boolean watched(boolean hasTarget, boolean targetWatching, boolean anyoneWatching, boolean anyWatcherShuts) {
        return hasTarget && !anyWatcherShuts ? targetWatching : anyoneWatching;
    }

    /** Its co-op health multiplier for {@code fighters} players: {@code 1 + perFighter × (n − 1)}, n capped at {@code max}. */
    public static double healthMultiplier(int fighters, double perFighter, int max) {
        int n = Math.max(1, Math.min(fighters, Math.max(1, max)));
        return 1.0 + Math.max(0.0, perFighter) * (n - 1);
    }

    /** Its speed as a share of its walking speed: the slow walk while watched or pinned, its own pace otherwise. */
    public static double speedShare(boolean watched, boolean pinned, double watchedShare) {
        return watched || pinned ? Math.max(0, Math.min(1, watchedShare)) : 1.0;
    }

    /**
     * Whether an offset (dx, dy, dz) from the top vault is on its floors: within {@code radius} across, from
     * {@code below} blocks under the vault to {@code above} over it, widened by {@code margin} on every side.
     */
    public static boolean onFloors(double dx, double dy, double dz, int radius, int below, int above, double margin) {
        double r = radius + margin;
        return Math.abs(dx) <= r && Math.abs(dz) <= r && dy >= -below - margin && dy <= above + margin;
    }

    /**
     * How far it has come loose, 0..1: nothing while its domain lives (or it has none); the share of the city's decay
     * time since the domain's dragon died; all of it once the domain is abandoned.
     */
    public static double loosening(boolean dead, boolean abandoned, long sinceDeath, long decayTicks) {
        if (!dead) return 0;
        if (abandoned || decayTicks <= 0) return 1;
        return Math.max(0, Math.min(1, sinceDeath / (double) decayTicks));
    }

    /** How many of its {@code plates} have fallen at this loosening (all of them only at the very end). */
    public static int platesShed(double loosening, int plates) {
        if (loosening >= 1) return plates;
        return Math.max(0, Math.min(plates - 1, (int) Math.floor(loosening * plates)));
    }
}
