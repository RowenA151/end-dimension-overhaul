package io.github.rowena151.endoverhaul.dragon;

/**
 * The sums behind a fair dragon fight (audit 2b, ticket A), free of Minecraft types: how many fighters count, how much
 * health and reward they bring, and what an unowned blast does. The numbers come from {@code dragonCombat}.
 */
public final class DragonCombatRules {
    private DragonCombatRules() {}

    /** The fighters that count: at least one (whoever fights it alone), at most {@code max}. */
    public static int fightSize(int fighters, int max) {
        return Math.max(1, Math.min(fighters, Math.max(1, max)));
    }

    /** How many times its own health a dragon has with {@code n} fighters: {@code 1 + perFighter x (n - 1)}. */
    public static double healthMultiplier(int n, double perFighter) {
        return 1.0 + Math.max(0.0, perFighter) * Math.max(0, n - 1);
    }

    /** A kill's XP {@code base} with {@code n} fighters: grows by {@code perFighter} of it for each past the first. */
    public static int scaledXp(int base, int n, double perFighter) {
        if (base <= 0) return 0;
        return (int) Math.min(Integer.MAX_VALUE, Math.round(base * healthMultiplier(n, perFighter)));
    }

    /** Extra Dragon Scales a kill drops with {@code n} fighters. */
    public static int extraScales(int n, int perFighter) {
        return Math.max(0, perFighter) * Math.max(0, n - 1);
    }

    /**
     * Damage an attack does that no player made: an explosion does {@code share} of it; with no one to blame it does
     * nothing unless {@code hurtWithNoOneNear}. Anything else no player made is left as it is (vanilla's dragon lets only
     * a player's damage and explosions through in any case).
     */
    public static float unownedDamage(float amount, boolean explosion, boolean blamed, double share, boolean hurtWithNoOneNear) {
        if (!blamed && !hurtWithNoOneNear) return 0.0F;
        return explosion ? (float) (amount * Math.max(0.0, Math.min(1.0, share))) : amount;
    }
}
