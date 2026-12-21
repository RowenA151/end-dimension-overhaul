package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The sky layer (docs/22): vanilla picks a natural spawn's y between the floor and the column's heightmap, so a crag at
 * y 400 over an End column would spread that column's spawn tries over 450 blocks of air (fewer Endermen on the ground)
 * and let a try land on the island. In the End the pick stops at the ground below the veil ({@code SkyGround}).
 */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerSkyCapMixin {
    @WrapOperation(method = "getRandomPosWithin", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/LevelChunk;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private static int endoverhaul$groundBelowVeil(LevelChunk chunk, Heightmap.Types type, int x, int z, Operation<Integer> original) {
        int h = original.call(chunk, type, x, z);
        if (h <= io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling() || chunk.getLevel().dimension() != Level.END) return h;
        return SkyGround.chunkHeight(chunk, type, x & 15, z & 15);
    }

    /** Chunk-generation spawns and other "top of the column" spawn spots: the ground below the veil too. */
    @WrapOperation(method = "getTopNonCollidingPos", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/LevelReader;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private static int endoverhaul$topBelowVeil(net.minecraft.world.level.LevelReader level, Heightmap.Types type, int x, int z, Operation<Integer> original) {
        int h = original.call(level, type, x, z);
        if (h <= io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling() + 1) return h;
        return SkyGround.height(level, type, x, z);
    }
}
