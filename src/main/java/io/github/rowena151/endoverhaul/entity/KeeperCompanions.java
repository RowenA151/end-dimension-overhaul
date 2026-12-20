package io.github.rowena151.endoverhaul.entity;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.crawler.ChainboundCrawler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * How the Keeper's companions answer it (2026-12-17): its Shellwards wake when it does, its Chainbound Crawlers and
 * Shellwards turn on whoever hurts it (if they aren't already fighting someone), and its death breaks every Shellward
 * of its hall. "Its" is everything within {@code companionRange} of it.
 */
public final class KeeperCompanions {
    private KeeperCompanions() {}

    private static AABB around(ThresholdKeeper keeper) {
        return keeper.getBoundingBox().inflate(EndOverhaulConfig.companionRange(), 8, EndOverhaulConfig.companionRange());
    }

    /** The Keeper rises: its Shellwards wake, turning on its target if it has one. */
    public static void onAwaken(ThresholdKeeper keeper, LivingEntity target) {
        for (Shellward w : keeper.level().getEntitiesOfClass(Shellward.class, around(keeper), Shellward::isAlive)) w.wake(target);
    }

    /** Someone hurt the Keeper: its crawlers and wards go for them. */
    public static void onHurt(ThresholdKeeper keeper, LivingEntity attacker) {
        if (attacker instanceof KeeperAlly || attacker instanceof Player p && (p.isCreative() || p.isSpectator())) return;
        for (ChainboundCrawler c : keeper.level().getEntitiesOfClass(ChainboundCrawler.class, around(keeper), ChainboundCrawler::isAlive)) {
            LivingEntity t = c.getTarget();
            if (t == null || !t.isAlive()) c.setTarget(attacker);
        }
        for (Shellward w : keeper.level().getEntitiesOfClass(Shellward.class, around(keeper), Shellward::isAlive)) w.wake(attacker);
    }

    /** The Keeper falls: the binding goes out of its Shellwards and their boxes break. */
    public static void onDeath(ThresholdKeeper keeper) {
        for (Shellward w : keeper.level().getEntitiesOfClass(Shellward.class, around(keeper), Shellward::isAlive)) w.kill();
    }
}
