package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.rowena151.endoverhaul.endfolk.EndermanCrowd;
import io.github.rowena151.endoverhaul.entity.IdleSpawns;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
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

    @WrapOperation(method = "spawnCategoryForPosition(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V",
            require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/NaturalSpawner;getRandomSpawnMobAt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Ljava/util/Optional;"))
    private static Optional<MobSpawnSettings.SpawnerData> endoverhaul$notOneTooMany(ServerLevel level, StructureManager structures, ChunkGenerator generator, MobCategory kind, RandomSource random, BlockPos pos,
            Operation<Optional<MobSpawnSettings.SpawnerData>> original) {
        var pick = original.call(level, structures, generator, kind, random, pos);
        return kind == MobCategory.MONSTER && pick.isPresent() && EndermanCrowd.refuses(level, pos, pick.get().type) ? Optional.empty() : pick;
    }
}
