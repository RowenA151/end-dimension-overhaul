package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla's EnderDragon hands {@code EntityType.ENDER_DRAGON} to Entity's constructor whatever type it was given. Our
 * dragon has its own type from that first moment: setting it later is too late for anything that looks while an entity
 * is being made (BadOptimizations keeps the renderer it finds then, and drew ours as vanilla's).
 */
@Mixin(EnderDragon.class)
public abstract class EnderDragonTypeMixin {
    // static: it runs before super()
    @ModifyExpressionValue(method = "<init>", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/EntityType;ENDER_DRAGON:Lnet/minecraft/world/entity/EntityType;", ordinal = 0))
    private static EntityType<?> endoverhaul$ownType(EntityType<?> vanilla, @Local(argsOnly = true) EntityType<?> given) {
        return given == ModDragon.CLUSTER_DRAGON.get() ? given : vanilla;
    }
}
