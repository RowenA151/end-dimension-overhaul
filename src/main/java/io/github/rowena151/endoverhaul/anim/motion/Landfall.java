package io.github.rowena151.endoverhaul.anim.motion;

import java.util.List;
import java.util.Map;

/**
 * When a dragon's own moves bring some of it down on the ground, and what: {@code client/ClipFalls} makes the thud and the
 * dust there. The moments are the clips' (scripts/models/eyrie_sovereign_anims.py), springs and all: LandfallTest measures
 * them on the models. Pure data (no Minecraft types).
 */
public final class Landfall {
    private Landfall() {}

    /**
     * @param at     seconds into the clip
     * @param bones  what comes down, all at once: one sound, dust under each
     * @param radius blocks of ground each stirs, on a dragon of full size
     * @param power  how hard ({@code fx/StirParticle})
     * @param volume of the thud
     */
    public record Fall(float at, List<String> bones, float radius, float power, float volume) {}

    private static final Map<String, List<Fall>> FALLS = Map.of(
            "tail_slap", List.of(new Fall(0.95F, List.of("tail_7", "tail_fin"), 2.2F, 2.0F, 4)),
            "stamp", List.of(new Fall(0.72F, List.of("forefoot_left", "forefoot_right"), 1.8F, 1.6F, 3)),
            "land", List.of(new Fall(0.9F, List.of("hindfoot_left", "hindfoot_right"), 1.8F, 1.4F, 3), new Fall(1.22F, List.of("forefoot_left", "forefoot_right"), 1.8F, 1.6F, 3.5F)));

    /** What {@code clip} brings down, in order; empty for most. */
    public static List<Fall> of(String clip) {
        return FALLS.getOrDefault(clip, List.of());
    }

    public static Map<String, List<Fall>> all() {
        return FALLS;
    }
}
