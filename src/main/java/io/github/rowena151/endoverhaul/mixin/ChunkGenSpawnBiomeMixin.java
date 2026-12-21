package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The sky layer (docs/22): a new chunk's first creatures come from the biome at the top of the build range, which in the
 * End is now a sky biome (no spawns). They come from the ground's biome instead, read at {@code skyLayer.groundCeiling},
 * as before the build height was raised.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class ChunkGenSpawnBiomeMixin {
    @WrapOperation(method = "spawnOriginalMobs", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/WorldGenRegion;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"))
    private Holder<Biome> endoverhaul$groundBiome(WorldGenRegion region, BlockPos pos, Operation<Holder<Biome>> original) {
        if (region.getLevel().dimension() == Level.END && pos.getY() > SkyConfig.groundCeiling())
            pos = pos.atY(SkyConfig.groundCeiling());
        return original.call(region, pos);
    }
}
