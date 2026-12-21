package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.WaypostConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModWayposts;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Places the Wayposts: one square of {@code waypost.spacing} each, its chunk the one its seeded crossing stands in
 * ({@link WaypostSites}), not a random one. A random spread underneath, so /locate walks the squares and finds them.
 * A square with no Waypost names its corner chunk, where the start finds nothing.
 */
public final class WaypostPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<WaypostPlacement> CODEC = RecordCodecBuilder.mapCodec(inst -> placementCodec(inst)
            .apply(inst, WaypostPlacement::new));

    public WaypostPlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt, Optional<ExclusionZone> exclusionZone) {
        super(locateOffset, method, frequency, salt, exclusionZone, WaypostConfig.spacingChunks(), WaypostConfig.spacingChunks() - 1, RandomSpreadType.LINEAR);
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int chunkX, int chunkZ) {
        int n = spacing(), i = Math.floorDiv(chunkX, n), j = Math.floorDiv(chunkZ, n);
        return WaypostSites.site(EndLattice.forSeed(seed), i, j).map(s -> new ChunkPos(s.chunkX(), s.chunkZ())).orElse(new ChunkPos(i * n, j * n));
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWayposts.WAYPOST_PLACEMENT.get();
    }
}
