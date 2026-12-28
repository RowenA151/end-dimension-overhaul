package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla hurts whoever is within a block of the head's or the neck's box, a small box that stood in for a large head. A cluster dragon's boxes
 * are as large as they are drawn, so there it is only whom they touch.
 */
@Mixin(EnderDragon.class)
public abstract class DragonContactMixin {
    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;hurt(Ljava/util/List;)V"))
    private void endoverhaul$touched(EnderDragon self, List<Entity> near, Operation<Void> hurt) {
        if (self instanceof ClusterDragon d) near = near.stream().filter(d::touches).toList();
        hurt.call(self, near);
    }
}
