package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.rowena151.endoverhaul.compat.BetterStrongholds;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;

/**
 * About one of YUNG's strongholds in 300 finds no room for its portal room, which would leave a cluster without its way
 * to the Eyrie. Such a one is laid out again from the next seed, as vanilla does with its own.
 */
@Mixin(Structure.class)
public abstract class BetterStrongholdRetryMixin {
    @WrapMethod(method = "generate")
    private StructureStart endoverhaul$withPortalRoom(RegistryAccess access, ChunkGenerator generator, BiomeSource biomes, RandomState randomState,
            StructureTemplateManager templates, long seed, ChunkPos chunk, int references, LevelHeightAccessor heights, Predicate<Holder<Biome>> validBiome,
            Operation<StructureStart> original) {
        StructureStart start = original.call(access, generator, biomes, randomState, templates, seed, chunk, references, heights, validBiome);
        if (!BetterStrongholds.lacksPortalRoom(start)) return start;
        for (int i = 1; i <= BetterStrongholds.RETRIES; i++) {
            StructureStart again = original.call(access, generator, biomes, randomState, templates, seed + i, chunk, references, heights, validBiome);
            if (again.isValid() && !BetterStrongholds.lacksPortalRoom(again)) return again;
        }
        return start;
    }
}
