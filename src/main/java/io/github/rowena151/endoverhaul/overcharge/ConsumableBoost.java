package io.github.rowena151.endoverhaul.overcharge;

/**
 * The arithmetic of an Overcharged potion's effects (Golden Chorus Fruit, T16), free of Minecraft types: each effect
 * either gains levels or, in duration mode, lasts longer (an instant effect, having no duration, gains the levels).
 */
public final class ConsumableBoost {
    private ConsumableBoost() {}

    /** Highest amplifier an effect may reach (vanilla stores it as a byte on the wire). */
    public static final int MAX_AMPLIFIER = 127;

    /** One effect after the boost: its duration in ticks and its amplifier. */
    public record Effect(int duration, int amplifier) {}

    /**
     * {@code duration}/{@code amplifier} boosted. {@code amplify}: add {@code levels}; else stretch the duration by
     * {@code factor}, unless {@code instant} or the effect lasts forever ({@code duration < 0}), which gain the levels.
     */
    public static Effect boost(int duration, int amplifier, boolean instant, boolean amplify, int levels, double factor) {
        if (amplify || instant || duration < 0)
            return new Effect(duration, Math.min(MAX_AMPLIFIER, amplifier + Math.max(0, levels)));
        long d = Math.round(duration * Math.max(1.0, factor));
        return new Effect((int) Math.min(Integer.MAX_VALUE, d), amplifier);
    }
}
