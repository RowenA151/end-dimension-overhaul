package io.github.rowena151.endoverhaul.registry;

import com.google.common.collect.ImmutableSet;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.ChainPostBlock;
import io.github.rowena151.endoverhaul.domain.Grounding;
import io.github.rowena151.endoverhaul.worldgen.ChainPostFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registrations for the domain runtime (build step 18): Chain Posts, their point of interest and world-gen feature. */
public final class ModDomain {
    private ModDomain() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredBlock<ChainPostBlock> CHAIN_POST = BLOCKS.register("chain_post",
            () -> new ChainPostBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops()
                    .strength(6.0F, 6.0F).sound(SoundType.CHAIN).lightLevel(s -> 4).noOcclusion().pushReaction(PushReaction.BLOCK)));

    public static final DeferredBlock<io.github.rowena151.endoverhaul.block.DragonHeartBlock> DRAGON_HEART = BLOCKS.register("dragon_heart",
            () -> new io.github.rowena151.endoverhaul.block.DragonHeartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA)
                    .strength(5.0F, 1200.0F).sound(SoundType.SCULK_CATALYST).lightLevel(s -> io.github.rowena151.endoverhaul.config.UnderConfig.heartLight()).noOcclusion().forceSolidOn()
                    .pushReaction(PushReaction.BLOCK)));

    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);
    /** Client-drawn chains and heart crystal (see client.ChainPostRenderer); stores nothing. */
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<io.github.rowena151.endoverhaul.block.ChainPostBlockEntity>> CHAIN_POST_BE =
            BLOCK_ENTITIES.register("chain_post", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(io.github.rowena151.endoverhaul.block.ChainPostBlockEntity::new, CHAIN_POST.get()).build(null));

    /** The Dragon Heart's glow (see client.DragonHeartRenderer); stores nothing. */
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>,
            net.minecraft.world.level.block.entity.BlockEntityType<io.github.rowena151.endoverhaul.block.DragonHeartBlockEntity>> DRAGON_HEART_BE =
            BLOCK_ENTITIES.register("dragon_heart", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(io.github.rowena151.endoverhaul.block.DragonHeartBlockEntity::new, DRAGON_HEART.get()).build(null));

    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.MODID);
    public static final ResourceKey<PoiType> CHAIN_POST_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE,
            ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "chain_post"));
    public static final DeferredHolder<PoiType, PoiType> CHAIN_POST_POI_TYPE = POI_TYPES.register("chain_post",
            () -> new PoiType(ImmutableSet.copyOf(CHAIN_POST.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CHAIN_POST_FEATURE =
            FEATURES.register("chain_post", ChainPostFeature::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        POI_TYPES.register(bus);
        FEATURES.register(bus);
        Grounding.register();
        io.github.rowena151.endoverhaul.domain.DomainRegistry.register();
        io.github.rowena151.endoverhaul.domain.PostReplant.register();
        io.github.rowena151.endoverhaul.domain.Breath.register();
        io.github.rowena151.endoverhaul.domain.DomainSync.register(bus);
        io.github.rowena151.endoverhaul.domain.BreathStormFog.register(bus);
        io.github.rowena151.endoverhaul.sky.SkySync.register(bus);
        io.github.rowena151.endoverhaul.domain.HeartSync.register(bus);
        io.github.rowena151.endoverhaul.domain.Destabilisation.register();
        io.github.rowena151.endoverhaul.domain.DomainSeeding.register();
        io.github.rowena151.endoverhaul.domain.EndermanCalm.register();
        io.github.rowena151.endoverhaul.compat.EndermanOverhaulCompat.register();
        io.github.rowena151.endoverhaul.compat.AlexsMobsCompat.register();
    }
}
