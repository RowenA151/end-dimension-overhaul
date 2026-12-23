package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.compat.AlexsMobsCompat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A Dimensional Carver's way back into the End comes out on the islands, not on a sky island above them (Alex's Mobs Continued).
 * Alex's Mobs is optional: skipped when it is absent (@Pseudo) or built differently (require 0).
 */
@Pseudo
@Mixin(targets = "com.github.alexthe666.alexsmobs.event.ServerEvents", remap = false)
public abstract class AlexsMobsTripMixin {
    @WrapOperation(method = "onLevelTick", remap = false, require = 0, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/server/level/ServerLevel;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private int endoverhaul$groundBelowSky(ServerLevel level, Heightmap.Types type, int x, int z, Operation<Integer> original) {
        return level.dimension() == Level.END ? AlexsMobsCompat.ground(level, type, x, z) : original.call(level, type, x, z);
    }
}
