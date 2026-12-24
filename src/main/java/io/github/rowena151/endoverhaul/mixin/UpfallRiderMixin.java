package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.gravity.FlipMath;
import io.github.rowena151.endoverhaul.gravity.Upfall;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** A mount that stands on a ceiling carries its rider hanging under it, not inside it and the ceiling (Upfall). */
@Mixin(Entity.class)
public abstract class UpfallRiderMixin {
    @ModifyArg(method = "positionRider(Lnet/minecraft/world/entity/Entity;)V", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;positionRider(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$MoveFunction;)V"))
    private Entity.MoveFunction endoverhaul$hangingRider(Entity.MoveFunction move) {
        Entity mount = (Entity) (Object) this;
        if (!Upfall.headDown(mount)) return move;
        return (rider, x, y, z) -> move.accept(rider, x, FlipMath.hangingRider(mount.getY(), mount.getBbHeight(), y, rider.getBbHeight()), z);
    }
}
