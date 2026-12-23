package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.sling.Clinging;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An Endermite or Silverfish on a mob hangs on its back, where vanilla would set it on the mob's head (sling.Clinging). */
@Mixin(Entity.class)
public abstract class ClingPlaceMixin {
    @Inject(method = "positionRider(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$MoveFunction;)V", at = @At("TAIL"))
    private void endoverhaul$holdsOn(Entity rider, Entity.MoveFunction move, CallbackInfo ci) {
        var at = Clinging.place((Entity) (Object) this, rider);
        if (at != null) move.accept(rider, at.x, at.y, at.z);
    }
}
