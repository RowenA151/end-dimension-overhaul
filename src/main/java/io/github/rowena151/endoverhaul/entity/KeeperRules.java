package io.github.rowena151.endoverhaul.entity;

/**
 * The Threshold Keeper's numbers that read true (audit 2026-12-19, "Keeper hall reads true"), kept free of Minecraft
 * types so they unit test: a melee blow inside a fixed spread, the health a blow may leave in each phase, the co-op
 * health multiplier and how many Trial Keys a kill pays.
 */
public final class KeeperRules {
    private KeeperRules() {}

    /** Phases, as {@link ThresholdKeeper} numbers them. */
    public static final int DORMANT = 0, GUARD = 1, UNBOUND = 2, BARED = 3;

    /**
     * One melee blow: {@code attack × (1 + spread × (2·roll − 1))} for a roll in [0, 1), so every swing lands within
     * ±spread of the attack (the iron golem's own roll is 50–150 %). Never negative.
     */
    public static float melee(double attack, double spread, double roll) {
        double s = Math.max(0.0, Math.min(1.0, spread));
        double r = Math.max(0.0, Math.min(1.0, roll));
        return (float) Math.max(0.0, attack * (1.0 + s * (2.0 * r - 1.0)));
    }

    /**
     * The least health a blow may leave the Keeper in {@code phase}, so no single blow skips a phase: on guard it stops
     * just inside Unbound (above the Bared threshold), unbound it stops at {@code lastFloor} of its health (never above
     * the Bared threshold), so the Bared Eye is always fought. 0 in the last phase (or dormant).
     */
    public static float floor(int phase, float maxHealth, double phase3, double lastFloor) {
        double p3 = Math.max(0.0, Math.min(1.0, phase3));
        if (phase == GUARD) return (float) Math.min(maxHealth, maxHealth * p3 + 1.0);
        if (phase == UNBOUND) return (float) Math.max(1.0, maxHealth * Math.min(p3, Math.max(0.0, lastFloor)));
        return 0F;
    }

    /** Ticks it stands off between two of its chain moves: long on guard, shorter in each phase after. */
    public static int rest(int phase, int guard, int unbound, int bared) {
        return Math.max(0, phase >= BARED ? bared : phase == UNBOUND ? unbound : guard);
    }

    /**
     * Whether the thrown chain catches someone at (x, z): its lane runs from (fromX, fromZ) along the unit heading
     * (dirX, dirZ) for {@code length} blocks, {@code half} blocks to either side.
     */
    public static boolean inLane(double x, double z, double fromX, double fromZ, double dirX, double dirZ, double length, double half) {
        double dx = x - fromX, dz = z - fromZ, along = dx * dirX + dz * dirZ;
        return (dirX != 0 || dirZ != 0) && along >= 0 && along <= length && Math.abs(dx * dirZ - dz * dirX) <= half;
    }

    /** The co-op health multiplier for {@code fighters} players: {@code 1 + perFighter × (n − 1)}, n capped at {@code max}. */
    public static double healthMultiplier(int fighters, double perFighter, int max) {
        int n = Math.max(1, Math.min(fighters, Math.max(1, max)));
        return 1.0 + Math.max(0.0, perFighter) * (n - 1);
    }

    /**
     * Trial Keys a kill pays: one for each fighter still near when it falls (capped at {@code max}), or one key for
     * anyone when no fighter is near. With {@code perFighter} off it is always one.
     */
    public static int keys(int fightersNear, boolean perFighter, int max) {
        if (!perFighter) return 1;
        return Math.max(1, Math.min(fightersNear, Math.max(1, max)));
    }
}
