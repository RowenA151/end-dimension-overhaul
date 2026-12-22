package io.github.rowena151.endoverhaul.telegraph;

import net.minecraft.util.Mth;

/**
 * What a creature is gathering itself for and for how long, in one synced number, so that the client can let its own body
 * show it (client/GlowLayer flares by it, the creature stirs the air and the ground by it). Nothing here is drawn as a mark.
 */
public final class Gathering {
    public static final int NONE = 0;

    private Gathering() {}

    /** {@code kind} 1 to 7, over {@code ticks}. */
    public static int of(int kind, int ticks) {
        return kind | Math.max(1, ticks) << 3;
    }

    public static int kind(int gathering) {
        return gathering & 7;
    }

    /** How far it has come, 0 to 1, {@code age} ticks after it began. */
    public static float far(int gathering, float age) {
        return gathering == NONE ? 0.0F : Mth.clamp(age / (gathering >> 3), 0.0F, 1.0F);
    }
}
