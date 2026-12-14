package io.github.rowena151.endoverhaul.registry;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.worldgen.ClusterIslandsDensity;
import io.github.rowena151.endoverhaul.worldgen.ClusterStructurePlacement;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModWorldgen {
    private ModWorldgen() {}

    public static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_TYPES =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, EndOverhaul.MODID);

    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<ClusterIslandsDensity>> CLUSTER_ISLANDS =
            DENSITY_TYPES.register("cluster_islands", () -> ClusterIslandsDensity.MAP_CODEC);
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<ClusterStructurePlacement>> CLUSTER_PLACEMENT =
            PLACEMENTS.register("cluster", () -> () -> ClusterStructurePlacement.CODEC);

    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<io.github.rowena151.endoverhaul.worldgen.LatticeGatePlacement>> LATTICE_GATE_PLACEMENT =
            PLACEMENTS.register("lattice_gate", () -> () -> io.github.rowena151.endoverhaul.worldgen.LatticeGatePlacement.CODEC);

    public static void register(IEventBus bus) {
        DENSITY_TYPES.register(bus);
        PLACEMENTS.register(bus);
    }
}
