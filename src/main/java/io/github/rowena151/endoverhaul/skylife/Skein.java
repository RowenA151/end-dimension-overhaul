package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.SkyLifeConfig;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;

/** Wyrms of the sky stand by each other (docs/22): strike one and the nearest come with it, kill one and for a while no more come to you. */
public final class Skein {
    private Skein() {}

    private static final String SLAIN = "EndoverhaulSkyWyrmSlain";

    /** Whether {@code w} is one of the sky's own: up there, wild and grown. */
    private static boolean wild(Wyrm w) {
        return w.isAlive() && !w.isTended() && !w.isHatchling() && !w.isFalling() && !w.isLeashed() && !w.hasCustomName();
    }

    /** {@code by} struck {@code hit}: in the sky, others near turn on them too, {@code skyLife.wyrmKin} in all; returns how many it brought. */
    public static int struck(ServerLevel level, Wyrm hit, Player by) {
        return SkyHold.inSky(level, hit.position()) ? answer(level, hit, by) : 0;
    }

    /** As {@link #struck}, wherever it is. Public for tests. */
    public static int answer(ServerLevel level, Wyrm hit, Player by) {
        if (!wild(hit) && hit.isAlive() || by.isSpectator() || by.getAbilities().instabuild || level.getDifficulty() == Difficulty.PEACEFUL) return 0;
        List<Wyrm> near = level.getEntitiesOfClass(Wyrm.class, hit.getBoundingBox().inflate(SkyLifeConfig.wyrmKinRange()), w -> w != hit && wild(w));
        int after = 1 + (int) near.stream().filter(w -> w.isAfter(by)).count(), n = 0;
        near.removeIf(w -> !w.free());
        near.sort(Comparator.comparingDouble(w -> w.distanceToSqr(hit)));
        for (Wyrm w : near) {
            if (after + n >= SkyLifeConfig.wyrmKin()) break;
            w.provoke(by);
            n++;
        }
        return n;
    }

    /** {@code killer} killed one up there: no more come to them, nor to whoever was near, for {@code skyLife.wyrmKillCooldown}. */
    public static void slain(ServerLevel level, Wyrm w, Player killer) {
        double r = SkyLifeConfig.despawnDistance();
        killer.getPersistentData().putLong(SLAIN, level.getGameTime());
        for (Player p : level.players())
            if (p.distanceToSqr(w) < r * r) p.getPersistentData().putLong(SLAIN, level.getGameTime());
    }

    public static boolean shunned(ServerLevel level, Player p) {
        return p.getPersistentData().contains(SLAIN) && level.getGameTime() - p.getPersistentData().getLong(SLAIN) < SkyLifeConfig.wyrmKillCooldown();
    }
}
