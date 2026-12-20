package io.github.rowena151.endoverhaul.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.QuarryConfig;
import io.github.rowena151.endoverhaul.registry.ModQuarry;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Places the First's quarries: a random spread whose spacing and separation are {@code quarry.spacing} and
 * {@code quarry.separation} (chunks, startup config). A random spread, so /locate and the locate command find them.
 */
public final class QuarryPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<QuarryPlacement> CODEC = RecordCodecBuilder.mapCodec(inst -> placementCodec(inst)
            .apply(inst, QuarryPlacement::new));

    public QuarryPlacement(Vec3i locateOffset, FrequencyReductionMethod method, float frequency, int salt, Optional<ExclusionZone> exclusionZone) {
        super(locateOffset, method, frequency, salt, exclusionZone, QuarryConfig.spacing(), QuarryConfig.separation(), RandomSpreadType.LINEAR);
    }

    /** The set's salt (for the check that it matches {@code ObsidianQuarryStructure.SALT}). */
    public int saltValue() {
        return salt();
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModQuarry.QUARRY_PLACEMENT.get();
    }
}
