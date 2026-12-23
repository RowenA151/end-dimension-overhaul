package io.github.rowena151.endoverhaul.pinstone;

import io.github.rowena151.endoverhaul.overcharge.EndEnchants;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import io.github.rowena151.endoverhaul.registry.ModOvercharge;
import io.github.rowena151.endoverhaul.sling.SlingPellet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import org.jetbrains.annotations.Nullable;

/**
 * One rule (Rowen, 2026-12-22): an Enderman that can't teleport can't dodge. That is one Pinned (the potion, the
 * enchantment), one in a Pinstone field, one struck by a shot that itself pins, and the Peeled, who lost the knack.
 */
public final class Dodge {
    private Dodge() {}

    /** Whether {@code man} may slip away from {@code shot} the way Endermen do. */
    public static boolean can(EnderMan man, @Nullable Entity shot) {
        return !(man instanceof Peeled) && !man.hasEffect(ModOvercharge.PINNED) && !(shot != null && pins(shot)) && !Pinstone.pinned(man);
    }

    /** A slung clump of Pinning, an arrow tipped with it, or shot from (or, a trident, being) a weapon with the Pinning enchantment. */
    private static boolean pins(Entity shot) {
        if (shot instanceof SlingPellet ball) return pins(ball.getItem());
        if (!(shot instanceof AbstractArrow arrow)) return false;
        ItemStack weapon = arrow.getWeaponItem();
        if (weapon != null && EndEnchants.level(shot.level(), EndEnchants.PINNING, weapon) > 0) return true;
        return pins(arrow.getPickupItemStackOrigin());
    }

    private static boolean pins(ItemStack of) {
        for (MobEffectInstance e : of.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects()) if (e.is(ModOvercharge.PINNED)) return true;
        return false;
    }
}
