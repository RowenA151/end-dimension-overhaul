package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.LeadItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A creature somebody took along is theirs: once led on a lead (or a Tether Lead), or carried in a boat or minecart, it is kept after it is let
 * go. Most of the End's creatures are ethereal, so without this one led all the way home was gone the first time you walked off.
 */
public final class Keeping {
    private Keeping() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract e) -> {
            if (!e.getLevel().isClientSide && e.getItemStack().getItem() instanceof LeadItem && e.getTarget() instanceof Mob m && m.canBeLeashed() && !m.isLeashed()) led(m);
        });
        NeoForge.EVENT_BUS.addListener((EntityMountEvent e) -> {
            if (!e.getLevel().isClientSide && e.isMounting() && (e.getEntityBeingMounted() instanceof Boat || e.getEntityBeingMounted() instanceof AbstractMinecart)) keep(e.getEntityMounting());
        });
    }

    /** Put on a lead: somebody's from now on, a monster too. The few that take a lead at all (a Peeled, a tuned Chime Crawler) are led somewhere on purpose. */
    public static void led(Mob m) {
        stay(m);
    }

    /** Carried along: somebody's from now on, if it is a peaceful creature of the mod. */
    public static void keep(Entity e) {
        if (!(e instanceof Enemy)) stay(e);
    }

    private static void stay(Entity e) {
        if (MobUsesConfig.keepLed() && e instanceof Mob m && m.isAlive()
                && BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getNamespace().equals(EndOverhaul.MODID)) m.setPersistenceRequired();
    }
}
