package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.rowena151.endoverhaul.endfolk.EndermanCrowd;
import io.github.rowena151.endoverhaul.entity.IdleSpawns;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No spawn tries for a kind of creature that nothing in the End can spawn ({@link IdleSpawns}), nor for Endermen too many ({@link EndermanCrowd}). */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerIdleMixin {
    @WrapOperation(method = "spawnForChunk", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/NaturalSpawner$SpawnState;canSpawnForCategory(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/world/level/ChunkPos;)Z"))
    private static boolean endoverhaul$notIdle(NaturalSpawner.SpawnState state, MobCategory kind, ChunkPos pos, Operation<Boolean> original, @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) LevelChunk chunk) {
        return !IdleSpawns.skip(level, kind) && original.call(state, kind, pos) && !(kind == MobCategory.MONSTER && EndermanCrowd.nothingElse(level, chunk));
    }
}
