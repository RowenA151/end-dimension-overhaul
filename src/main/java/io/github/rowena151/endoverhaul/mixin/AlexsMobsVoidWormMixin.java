package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.compat.AlexsMobsCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The Void Worm flies and its own portals come out over the islands, where the fight is: not down by the tear sea's
 * floor, nor on a sky island above them.
 * Alex's Mobs is optional: skipped when it is absent (@Pseudo) or built differently (require 0).
 */
@Pseudo
@Mixin(targets = "com.github.alexthe666.alexsmobs.entity.EntityVoidWorm", remap = false)
public abstract class AlexsMobsVoidWormMixin {
    @WrapOperation(method = {"createStuckPortal", "createPortalRandomDestination"}, remap = false, require = 0, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/level/Level;getHeightmapPos(Lnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/BlockPos;"))
    private BlockPos endoverhaul$groundBelowSky(Level level, Heightmap.Types type, BlockPos pos, Operation<BlockPos> original) {
        return level.dimension() == Level.END ? AlexsMobsCompat.wormPortal((Mob) (Object) this, type, pos) : original.call(level, type, pos);
    }

    @ModifyReturnValue(method = "getGround", remap = false, require = 0, at = @At("RETURN"))
    private BlockPos endoverhaul$groundAboveTheSea(BlockPos ground) {
        return AlexsMobsCompat.wormGround((Mob) (Object) this, ground);
    }
}
