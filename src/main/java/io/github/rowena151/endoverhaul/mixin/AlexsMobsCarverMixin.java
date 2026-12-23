package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.compat.AlexsMobsCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A Dimensional Carver opened in the End by a player who never slept leads to the world's spawn, not to the End's height at 0, 0.
 * Alex's Mobs is optional: skipped when it is absent (@Pseudo) or built differently (require 0).
 */
@Pseudo
@Mixin(targets = "com.github.alexthe666.alexsmobs.item.ItemDimensionalCarver", remap = false)
public abstract class AlexsMobsCarverMixin {
    @WrapOperation(method = "onPortalOpen", remap = false, require = 0, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/level/Level;getHeightmapPos(Lnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/BlockPos;"))
    private BlockPos endoverhaul$homeFromTheEnd(Level level, Heightmap.Types type, BlockPos pos, Operation<BlockPos> original) {
        return AlexsMobsCompat.carverHome(level, original.call(level, type, pos));
    }
}
