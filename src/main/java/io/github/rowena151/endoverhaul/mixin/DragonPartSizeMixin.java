package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.boss.EnderDragonPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A smaller cluster dragon's part hit boxes are vanilla's times its scale (see {@link DragonPartScaleMixin}). */
@Mixin(EnderDragonPart.class)
public abstract class DragonPartSizeMixin {
    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true)
    private void endoverhaul$scaleSize(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (((EnderDragonPart) (Object) this).getParent() instanceof ClusterDragon d) {
            float s = d.renderScale();
            if (s != 1.0F) cir.setReturnValue(cir.getReturnValue().scale(s));
        }
    }
}
