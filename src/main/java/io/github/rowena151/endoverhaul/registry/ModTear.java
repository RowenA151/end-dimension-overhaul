package io.github.rowena151.endoverhaul.registry;

import com.google.common.collect.ImmutableSet;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.tear.DimensionalTearBlock;
import io.github.rowena151.endoverhaul.tear.DimensionalTearFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Dimensional Tears (placed features). No item: a tear can't be taken. */
public final class ModTear {
    private ModTear() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);
    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.MODID);

    public static final DeferredBlock<DimensionalTearBlock> DIMENSIONAL_TEAR = BLOCKS.register("dimensional_tear",
            () -> new DimensionalTearBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1.0F, 3600000.0F).noLootTable()
                    .noOcclusion().noCollission().lightLevel(s -> 7).sound(SoundType.AMETHYST).pushReaction(PushReaction.BLOCK)
                    .isValidSpawn((s, l, p, t) -> false)));

    public static final ResourceKey<PoiType> TEAR_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.id("dimensional_tear"));
    public static final DeferredHolder<PoiType, PoiType> TEAR_POI_TYPE = POI_TYPES.register("dimensional_tear",
            () -> new PoiType(ImmutableSet.copyOf(DIMENSIONAL_TEAR.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> TEAR_FEATURE = FEATURES.register("dimensional_tear", DimensionalTearFeature::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        FEATURES.register(bus);
        POI_TYPES.register(bus);
        NeoForge.EVENT_BUS.addListener(DimensionalTearBlock::onServerTick);
        NeoForge.EVENT_BUS.addListener(DimensionalTearBlock::onServerStopping);
    }
}
