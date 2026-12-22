package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Places the free-standing dungeon arenas: one square of {@code dungeons.wildSpacing} each, its chunk the one its site stands in
 * ({@link WildDungeonSites}), not a random one. A random spread underneath, so /locate walks the squares and finds them.
 * A square with no arena names its corner chunk, where the start finds nothing.
 */
public final class WildDungeonPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<WildDungeonPlacement> CODEC = RecordCodecBuilder.mapCodec(inst -> placementCodec(inst)
            .apply(inst, WildDungeonPlacement::new));

    public WildDungeonPlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt, Optional<ExclusionZone> exclusionZone) {
        super(locateOffset, method, frequency, salt, exclusionZone, DungeonConfig.wildSpacingChunks(), DungeonConfig.wildSpacingChunks() - 1, RandomSpreadType.LINEAR);
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        int n = spacing(), i = Math.floorDiv(chunkX, n), j = Math.floorDiv(chunkZ, n);
        return WildDungeonSites.site(EndLattice.forSeed(seed), i, j).map(s -> new ChunkPos(s.chunkX(), s.chunkZ())).orElse(new ChunkPos(i * n, j * n));
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModDungeons.WILD_PLACEMENT.get();
    }
}
