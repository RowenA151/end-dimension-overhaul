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
    static {
        DENSITY_TYPES.register("big_spire", () -> io.github.rowena151.endoverhaul.worldgen.BigSpireDensity.MAP_CODEC);
        DENSITY_TYPES.register("tall_terrain", () -> io.github.rowena151.endoverhaul.worldgen.TallTerrainDensity.MAP_CODEC);
        DENSITY_TYPES.register("cave_mask", () -> io.github.rowena151.endoverhaul.worldgen.EndCaveDensity.Mask.MAP_CODEC);
        DENSITY_TYPES.register("cave_room", () -> io.github.rowena151.endoverhaul.worldgen.EndCaveDensity.Room.MAP_CODEC);
        DENSITY_TYPES.register("cave_gate", () -> io.github.rowena151.endoverhaul.worldgen.EndCaveDensity.Gate.MAP_CODEC);
        DENSITY_TYPES.register("cave_fissure", () -> io.github.rowena151.endoverhaul.worldgen.EndCaveDensity.Fissure.MAP_CODEC);
        DENSITY_TYPES.register("cave_chamber", () -> io.github.rowena151.endoverhaul.worldgen.EndCaveDensity.Chamber.MAP_CODEC);
        DENSITY_TYPES.register("end_caves", () -> io.github.rowena151.endoverhaul.worldgen.EndCaveDensity.Carve.MAP_CODEC);
        DENSITY_TYPES.register("terrain_stack", () -> io.github.rowena151.endoverhaul.worldgen.TerrainStackDensity.MAP_CODEC);
        DENSITY_TYPES.register("sea_floor", () -> io.github.rowena151.endoverhaul.worldgen.SeaFloorDensity.MAP_CODEC);
        DENSITY_TYPES.register("worn_shore", () -> io.github.rowena151.endoverhaul.worldgen.WornShoreDensity.MAP_CODEC);
        DENSITY_TYPES.register("column_cache", () -> io.github.rowena151.endoverhaul.worldgen.ColumnCacheDensity.MAP_CODEC);
    }
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<ClusterStructurePlacement>> CLUSTER_PLACEMENT =
            PLACEMENTS.register("cluster", () -> () -> ClusterStructurePlacement.CODEC);
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<io.github.rowena151.endoverhaul.worldgen.EyriePillarPlacement>> EYRIE_PILLAR_PLACEMENT =
            PLACEMENTS.register("eyrie_pillar", () -> () -> io.github.rowena151.endoverhaul.worldgen.EyriePillarPlacement.CODEC);

    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<io.github.rowena151.endoverhaul.worldgen.KeeperDungeonPlacement>> KEEPER_DUNGEON_PLACEMENT =
            PLACEMENTS.register("keeper_dungeon", () -> () -> io.github.rowena151.endoverhaul.worldgen.KeeperDungeonPlacement.CODEC);
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<io.github.rowena151.endoverhaul.worldgen.FirstWellPlacement>> FIRST_WELL_PLACEMENT =
            PLACEMENTS.register("first_well", () -> () -> io.github.rowena151.endoverhaul.worldgen.FirstWellPlacement.CODEC);
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<io.github.rowena151.endoverhaul.worldgen.RiftOutpostPlacement>> RIFT_OUTPOST_PLACEMENT =
            PLACEMENTS.register("rift_outpost", () -> () -> io.github.rowena151.endoverhaul.worldgen.RiftOutpostPlacement.CODEC);

    public static final DeferredRegister<MapCodec<? extends net.minecraft.world.level.biome.BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, EndOverhaul.MODID);
    public static final net.neoforged.neoforge.registries.DeferredHolder<MapCodec<? extends net.minecraft.world.level.biome.BiomeSource>, MapCodec<io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource>> CLUSTER_BIOMES =
            BIOME_SOURCES.register("cluster_biomes", () -> io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource.CODEC);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.VoidTendrilFeature> VOID_TENDRILS =
            FEATURES.register("void_tendrils", () -> new io.github.rowena151.endoverhaul.worldgen.VoidTendrilFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    /** A few Void Tendrils under ordinary islands (2026-12-22). */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.StrayTendrilsFeature> STRAY_TENDRILS =
            FEATURES.register("stray_tendrils", () -> new io.github.rowena151.endoverhaul.worldgen.StrayTendrilsFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    /** The Void Kelp Forest's Bell (Dec 21): a hollow ring of long tendrils under the biggest island of a square. */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.KelpBellFeature> KELP_BELL =
            FEATURES.register("kelp_bell", io.github.rowena151.endoverhaul.worldgen.KelpBellFeature::new);
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.TearSpireFeature> TEAR_SPIRE =
            FEATURES.register("tear_spire", () -> new io.github.rowena151.endoverhaul.worldgen.TearSpireFeature(io.github.rowena151.endoverhaul.worldgen.TearSpireFeature.Config.CODEC));
    /** Fragment cores in the Ribbons' big loose lumps (Dec 21). */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.RibbonCoreFeature> RIBBON_CORES =
            FEATURES.register("ribbon_cores", io.github.rowena151.endoverhaul.worldgen.RibbonCoreFeature::new);
    /** Rough terrain outside the domains: shears, steps, spires and tear-pool craters (once per chunk, before anything else). */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.RoughWastesFeature> ROUGH_WASTES =
            FEATURES.register("rough_wastes", () -> new io.github.rowena151.endoverhaul.worldgen.RoughWastesFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    /** The floating islets of the outer End (Dec 22), in place of vanilla's one flat plate. */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.IsletFeature> ISLET =
            FEATURES.register("islet", io.github.rowena151.endoverhaul.worldgen.IsletFeature::new);
    /** The Ribbons' curled edges and scoured track (Dec 22). */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.RibbonEdgeFeature> RIBBON_EDGES =
            FEATURES.register("ribbon_edges", io.github.rowena151.endoverhaul.worldgen.RibbonEdgeFeature::new);
    /** The First Margin's way cairns (Dec 22). */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.MarginCairnFeature> MARGIN_CAIRNS =
            FEATURES.register("margin_cairns", io.github.rowena151.endoverhaul.worldgen.MarginCairnFeature::new);
    /** The Ribbons' chorus, combed over by the wind (Dec 23). */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.CombedChorusFeature> COMBED_CHORUS =
            FEATURES.register("combed_chorus", io.github.rowena151.endoverhaul.worldgen.CombedChorusFeature::new);
    /** The land round a First well (Dec 23). */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.WellLandFeature> WELL_LAND =
            FEATURES.register("well_land", io.github.rowena151.endoverhaul.worldgen.WellLandFeature::new);
    /** The End Wastes' Waymark Arch keystones and worn crests (Dec 21). */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.WastesWaymarkFeature> WASTES_WAYMARKS =
            FEATURES.register("wastes_waymarks", io.github.rowena151.endoverhaul.worldgen.WastesWaymarkFeature::new);
    /** Small standalone void-tear pools on island tops outside the deep Wastes (T11): where Grove and Wastes Tear Frogs spawn. */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.TearPoolFeature> TEAR_POOL =
            FEATURES.register("tear_pool", io.github.rowena151.endoverhaul.worldgen.TearPoolFeature::new);
    /** The First's End Rod waymarks on every few causeway stones (Dec 21). */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.CausewayWaymarkFeature> CAUSEWAY_WAYMARKS =
            FEATURES.register("causeway_waymarks", io.github.rowena151.endoverhaul.worldgen.CausewayWaymarkFeature::new);
    /** The Void Kelp Forest seen from above (2026-12-22): Kelp Crowns on the islands' tops and kelp hanging over their rims. */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.KelpCrownFeature> KELP_CROWNS =
            FEATURES.register("kelp_crowns", io.github.rowena151.endoverhaul.worldgen.KelpCrownFeature::new);
    /** The breath zone's scoured ground round every perch (T13): last in decoration, in every End biome. */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, io.github.rowena151.endoverhaul.worldgen.BreathScourFeature> BREATH_SCOUR =
            FEATURES.register("breath_scour", io.github.rowena151.endoverhaul.worldgen.BreathScourFeature::new);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.rowena151.endoverhaul.block.VoidTendrilBlock> VOID_TENDRIL = BLOCKS.register("void_tendril",
            () -> new io.github.rowena151.endoverhaul.block.VoidTendrilBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.COLOR_CYAN).noCollission().instabreak().noOcclusion()
                    .sound(net.minecraft.world.level.block.SoundType.WEEPING_VINES)
                    .lightLevel(s -> s.getValue(io.github.rowena151.endoverhaul.block.VoidTendrilBlock.PODS) ? 4 : 2)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.BlockItem> VOID_TENDRIL_ITEM = ITEMS.registerSimpleBlockItem(VOID_TENDRIL);
    /** Tendril Pods: glow-berry-like food, Drifter lure and bait; places a podded Void Tendril. */
    public static final net.neoforged.neoforge.registries.DeferredItem<io.github.rowena151.endoverhaul.item.TendrilPodsItem> TENDRIL_PODS = ITEMS.register("tendril_pods",
            () -> new io.github.rowena151.endoverhaul.item.TendrilPodsItem(VOID_TENDRIL.get(), new net.minecraft.world.item.Item.Properties()
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build())));
    /** Tendril Mat: the Forest's soft landing. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.rowena151.endoverhaul.block.TendrilMatBlock> TENDRIL_MAT = BLOCKS.register("tendril_mat",
            () -> new io.github.rowena151.endoverhaul.block.TendrilMatBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.COLOR_CYAN).strength(0.5F).sound(net.minecraft.world.level.block.SoundType.MOSS)));
    public static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.BlockItem> TENDRIL_MAT_ITEM = ITEMS.registerSimpleBlockItem(TENDRIL_MAT);

    public static void register(IEventBus bus) {
        DENSITY_TYPES.register(bus);
        PLACEMENTS.register(bus);
        BIOME_SOURCES.register(bus);
        FEATURES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
