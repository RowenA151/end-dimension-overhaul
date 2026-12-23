package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.rowena151.endoverhaul.registry.ModGear;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A Chain Crossbow is a crossbow to vanilla's crossbow advancements too. */
@Mixin(AbstractArrow.class)
public abstract class CrossbowShotMixin {
    @ModifyReturnValue(method = "shotFromCrossbow", at = @At("RETURN"))
    private boolean endoverhaul$chainCrossbow(boolean crossbow) {
        if (crossbow) return true;
        ItemStack weapon = ((AbstractArrow) (Object) this).getWeaponItem();
        return weapon != null && weapon.is(ModGear.CHAIN_CROSSBOW.get());
    }
}
