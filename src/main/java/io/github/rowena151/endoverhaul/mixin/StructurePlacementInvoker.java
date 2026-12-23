package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** A structure set's salt and frequency, for {@code worldgen/StructureSpots}. */
@Mixin(StructurePlacement.class)
public interface StructurePlacementInvoker {
    @Invoker("salt")
    int endoverhaul$salt();

    @Invoker("frequency")
    float endoverhaul$frequency();

    @Invoker("frequencyReductionMethod")
    StructurePlacement.FrequencyReductionMethod endoverhaul$reduction();
}
