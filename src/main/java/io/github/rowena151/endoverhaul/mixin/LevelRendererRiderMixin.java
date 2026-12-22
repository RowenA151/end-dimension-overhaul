package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.rowena151.endoverhaul.client.RidingClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Vanilla leaves out every entity whose 16-block section has not been drawn yet. A Drifter's leap climbs through a new
 * section every few ticks, so it and its riders blinked out of the third-person view on the way up. The player's own
 * mount, and who sits on it, are always drawn. Optional: a renderer that replaces this loop just keeps its own rule.
 */
@Mixin(LevelRenderer.class)
abstract class LevelRendererRiderMixin {
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiled(Lnet/minecraft/core/BlockPos;)Z"), require = 0)
    private boolean endoverhaul$drawOwnMount(LevelRenderer self, BlockPos pos, Operation<Boolean> compiled, @Local(ordinal = 0) Entity entity) {
        return compiled.call(self, pos) || RidingClient.isOwnRide(entity);
    }
}
