package io.github.rowena151.endoverhaul.pinstone;

import io.github.rowena151.endoverhaul.enhance.Enhancement;
import io.github.rowena151.endoverhaul.enhance.ShotEffects;
import io.github.rowena151.endoverhaul.enhance.WornEffects;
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
 * enhancement), one in a Pinstone field, one struck by a shot that itself pins, and the Peeled, who lost the knack.
 */
public final class Dodge {
    private Dodge() {}

    /** Whether {@code man} may slip away from {@code shot} the way Endermen do. */
    public static boolean can(EnderMan man, @Nullable Entity shot) {
        return !(man instanceof Peeled) && !man.hasEffect(ModOvercharge.PINNED) && !(shot != null && pins(shot)) && !Pinstone.pinned(man) && !WornEffects.pinned(man);
    }

    /** A slung clump of Pinning, an arrow tipped with it, or any shot of a Pinned weapon. */
    private static boolean pins(Entity shot) {
        if (ShotEffects.of(shot).on().level(Enhancement.PINNED) > 0) return true;
        if (shot instanceof SlingPellet ball) return pins(ball.getItem());
        if (!(shot instanceof AbstractArrow arrow)) return false;
        return pins(arrow.getPickupItemStackOrigin());
    }

    private static boolean pins(ItemStack of) {
        for (MobEffectInstance e : of.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects()) if (e.is(ModOvercharge.PINNED)) return true;
        return false;
    }
}
