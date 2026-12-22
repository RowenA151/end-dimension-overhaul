package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The sky is the dragons' own (Rowen, 2026-12-22): from the sky biomes' floor up, the End's air holds dragonkind whatever
 * has become of the domain below. Wyrms neither fall nor starve there, Elder Wyrms fly there, and brood eggs hatch. It is
 * not a dragon domain: no grounding, breath or life value comes of it.
 */
public final class SkyHold {
    private SkyHold() {}

    /** Highest y a flyer of the sky aims for (the End's build top is 447). */
    public static final int TOP = 438;

    /** Whether {@code at} lies in the End's sky biomes. */
    public static boolean inSky(Level level, Vec3 at) {
        return level.dimension() == Level.END && at.y >= SkyConfig.biomeBottom();
    }

    /** Whether dragonkind is held up and fed at {@code at}: the sky, a living domain or a Heart's zone. */
    public static boolean holds(ServerLevel level, Vec3 at) {
        return inSky(level, at) || BreathGrazer.nourishing(level, at);
    }

    /** {@code y} kept within the sky a flyer of it keeps to. */
    public static double clampY(double y) {
        return Math.max(SkyConfig.biomeBottom() + 6, Math.min(TOP, y));
    }
}
