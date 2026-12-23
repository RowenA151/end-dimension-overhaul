package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.rowena151.endoverhaul.pinstone.Dodge;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla lets an arrow or trident that "hit" an Enderman fly on, spent on nothing, because it always dodged. One that
 * can't dodge ({@link Dodge}) is hit like anything else: the arrow stays in it, and its effects, fire and knockback count.
 */
@Mixin({AbstractArrow.class, ThrownTrident.class})
public abstract class ArrowHitsPinnedMixin {
    @ModifyExpressionValue(method = "onHitEntity", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/EntityType;ENDERMAN:Lnet/minecraft/world/entity/EntityType;"))
    private EntityType<?> endoverhaul$hitsPinned(EntityType<?> enderman, @Local(argsOnly = true) EntityHitResult hit) {
        return hit.getEntity() instanceof EnderMan e && !Dodge.can(e, (AbstractArrow) (Object) this) ? null : enderman;
    }
}
