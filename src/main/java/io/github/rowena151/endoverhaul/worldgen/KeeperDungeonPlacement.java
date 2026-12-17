package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Places the Keeper's dungeons: a random spread whose spacing is the {@code keeper.dungeonSpacing} config (End blocks),
 * separation half of it. A random spread, so /locate and the locate command find them.
 */
public final class KeeperDungeonPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<KeeperDungeonPlacement> CODEC = RecordCodecBuilder.mapCodec(inst -> placementCodec(inst)
            .apply(inst, KeeperDungeonPlacement::new));

    public KeeperDungeonPlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt, Optional<ExclusionZone> exclusionZone) {
        super(locateOffset, method, frequency, salt, exclusionZone, spacingChunks(), spacingChunks() / 2, RandomSpreadType.TRIANGULAR);
    }

    private static int spacingChunks() {
        return Math.max(8, EndOverhaulConfig.keeperDungeonSpacing() / 16);
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWorldgen.KEEPER_DUNGEON_PLACEMENT.get();
    }
}
