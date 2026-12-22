package io.github.rowena151.endoverhaul.sound;

import java.util.Map;
import net.minecraft.sounds.SoundEvent;

/**
 * Sounds that build up to an attack. Each is made to land (its peak, or the blow in it) a set time after it starts;
 * {@link #pitch} plays it faster or slower so that it lands with the blow, however many ticks the wind-up is set to.
 * The times are the recipes' (scripts/mob-sounds.py): change one with the other.
 */
public final class ChargeSounds {
    private ChargeSounds() {}

    /** Seconds from a sound's start to its landing, by event path. */
    public static final Map<String, Float> LANDS = Map.of(
            "entity.threshold_keeper.sweep", 1.2F,
            "entity.threshold_keeper.raise", 1.0F,
            "entity.threshold_keeper.glare", 1.5F,
            "entity.shellward.glare", 1.5F,
            "entity.seam_crawler.windup", 0.7F,
            "entity.chainbound_crawler.windup", 0.4F,
            "entity.chime_crawler.hum", 1.5F,
            "entity.chorus_crawler.swell", 1.0F);

    /** The pitch at which {@code sound}, started now, lands in {@code ticks} (half to double speed, all the game plays). */
    public static float pitch(SoundEvent sound, int ticks) {
        return pitch(LANDS.getOrDefault(sound.getLocation().getPath(), 0F), ticks);
    }

    static float pitch(float lands, int ticks) {
        return lands <= 0 || ticks <= 0 ? 1 : Math.max(0.5F, Math.min(2, lands * 20 / ticks));
    }
}
