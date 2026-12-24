package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.config.SkyLifeConfig;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/** Wyrms of the sky stand by each other (docs/22): strike one and the nearest come with it, kill one and for a while no more come to you. */
public final class Skein {
    private Skein() {}

    private static final String SLAIN = "EndoverhaulSkyWyrmSlain";

    /** Whether {@code w} is one of the sky's own, dead or alive: wild and grown, nobody's and no trial's. */
    private static boolean wild(Wyrm w) {
        return !w.isTended() && !w.isHatchling() && !w.isFalling() && !w.isLeashed() && !w.hasCustomName() && !w.getTags().contains(TrialCoreBlockEntity.MOB_TAG);
    }

    /** {@code by} struck {@code hit}, perhaps dead: in the sky its kin turn on them too, and after a kill no more come for a while. */
    public static void struck(ServerLevel level, Wyrm hit, Player by) {
        if (!SkyHold.inSky(level, hit.position()) || !wild(hit) || by.isSpectator() || by.getAbilities().instabuild) return;
        answer(level, hit, by);
        if (!hit.isAlive()) slain(level, hit, by);
    }

    /** {@code by} struck an old one: the Wyrms that swim beside it turn on them. */
    public static void guard(ServerLevel level, Mob elder, Player by) {
        if (SkyHold.inSky(level, elder.position()) && !by.isSpectator() && !by.getAbilities().instabuild) answer(level, elder, by);
    }

    /** The nearest of its kin turn on {@code by}, {@code skyLife.wyrmKin} after them in all; returns how many it brought. Public for tests. */
    public static int answer(ServerLevel level, Mob hit, Player by) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return 0;
        int after = 1 + level.getEntitiesOfClass(Wyrm.class, by.getBoundingBox().inflate(SkyLifeConfig.wyrmSkyGiveUp()), w -> w != hit && w.isAlive() && w.isAfter(by)).size(), n = 0;
        if (after >= SkyLifeConfig.wyrmKin()) return 0;
        List<Wyrm> near = level.getEntitiesOfClass(Wyrm.class, hit.getBoundingBox().inflate(SkyLifeConfig.wyrmKinRange()), w -> w != hit && wild(w) && w.free());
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
