package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The sky is the dragons' own (Rowen, 2026-12-22): from the sky biomes' floor up, the End's air holds dragonkind whatever
 * has become of the domain below. Wyrms neither fall nor starve there, Elder Wyrms fly there, and brood eggs hatch. It is
 * not a dragon domain: no grounding, breath or life value comes of it.
 */
public final class SkyHold {
    private SkyHold() {}

    /** Whether {@code at} lies in the End's sky biomes. */
    public static boolean inSky(Level level, Vec3 at) {
        return level.dimension() == Level.END && at.y >= SkyConfig.biomeBottom();
    }

    /** Whether dragonkind is held up and fed at {@code at}: the sky, a living domain or a Heart's zone. */
    public static boolean holds(ServerLevel level, Vec3 at) {
        return inSky(level, at) || BreathGrazer.nourishing(level, at);
    }

    /** {@code dead}'s loot, dropped by {@code drops}, lands with {@code killer}: it died in mid-air, and it would all fall out of the sky. */
    public static void lootTo(Player killer, LivingEntity dead, Runnable drops) {
        Vec3 here = dead.position();
        dead.setPos(killer.position());
        drops.run();
        dead.setPos(here);
    }

    /** The same for a Wyrm, old or young, that a player killed up in the sky; anywhere else it drops where it is. */
    public static void loot(LivingEntity dead, Runnable drops) {
        if (inSky(dead.level(), dead.position()) && dead.getKillCredit() instanceof Player killer && killer.level() == dead.level()) lootTo(killer, dead, drops);
        else drops.run();
    }

    /** {@code y} kept within the sky a flyer of it keeps to. */
    public static double clampY(double y) {
        return Math.max(SkyConfig.biomeBottom() + 6, Math.min(io.github.rowena151.endoverhaul.config.SkyLifeConfig.flightCeiling(), y));
    }
}
