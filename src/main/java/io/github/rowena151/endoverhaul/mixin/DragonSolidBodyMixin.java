package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.config.DragonCollisionConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A solid cluster dragon (dragonCollision.enabled) never breaks blocks with its body unless dragonCollision.breakBlocks:
 * vanilla's checkWalls (which removes every block its head, neck and body touch, and slows it while it does) finds no
 * wall. Its hull already keeps it out of the blocks.
 */
@Mixin(EnderDragon.class)
public abstract class DragonSolidBodyMixin {
    @Inject(method = "checkWalls", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$solidBody(AABB area, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ClusterDragon && DragonCollisionConfig.enabled() && !DragonCollisionConfig.breakBlocks()) cir.setReturnValue(false);
    }
}
