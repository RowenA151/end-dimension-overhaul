package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import io.github.rowena151.endoverhaul.under.AbyssMossBlock;
import io.github.rowena151.endoverhaul.under.DeepLayerFeature;
import io.github.rowena151.endoverhaul.under.TearspoutBlock;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The underground track (plan Dec 21): the deep layer's Tearspouts and Abyss Moss, its feature and density, and the biomes chosen by height. */
public final class ModUnder {
    private ModUnder() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);
    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.DensityFunction>> DENSITY_TYPES =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, EndOverhaul.MODID);

    public static final DeferredBlock<TearspoutBlock> TEARSPOUT = BLOCKS.register("tearspout",
            () -> new TearspoutBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).replaceable().noCollission().noLootTable()
                    .lightLevel(s -> 7).randomTicks().pushReaction(PushReaction.DESTROY).noOcclusion().strength(-1.0F, 3600000.0F)));
    public static final DeferredBlock<AbyssMossBlock> ABYSS_MOSS = BLOCKS.register("abyss_moss",
            () -> new AbyssMossBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.6F).sound(SoundType.MOSS)
                    .randomTicks().lightLevel(AbyssMossBlock::light).pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> ABYSS_MOSS_ITEM = ITEMS.register("abyss_moss", () -> new TooltipBlockItem(ABYSS_MOSS.get(), new Item.Properties()));

    public static final DeferredBlock<io.github.rowena151.endoverhaul.under.WeepingStoneBlock> WEEPING_STONE = BLOCKS.register("weeping_stone",
            () -> new io.github.rowena151.endoverhaul.under.WeepingStoneBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.END_STONE)
                    .mapColor(MapColor.COLOR_CYAN).randomTicks()));
    public static final DeferredItem<BlockItem> WEEPING_STONE_ITEM = ITEMS.register("weeping_stone", () -> new TooltipBlockItem(WEEPING_STONE.get(), new Item.Properties()));
    public static final DeferredBlock<io.github.rowena151.endoverhaul.under.VoidTearsCauldron> VOID_TEARS_CAULDRON = BLOCKS.register("void_tears_cauldron",
            () -> new io.github.rowena151.endoverhaul.under.VoidTearsCauldron(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.CAULDRON)));

    public static final DeferredBlock<io.github.rowena151.endoverhaul.under.MothRoostBlock> MOTH_ROOST = BLOCKS.register("moth_roost",
            () -> new io.github.rowena151.endoverhaul.under.MothRoostBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.3F)
                    .sound(net.minecraft.world.level.block.SoundType.WOOL).lightLevel(io.github.rowena151.endoverhaul.under.MothRoostBlock::light)));
    public static final DeferredItem<BlockItem> MOTH_ROOST_ITEM = ITEMS.register("moth_roost", () -> new TooltipBlockItem(MOTH_ROOST.get(), new Item.Properties()));
    public static final DeferredHolder<Feature<?>, io.github.rowena151.endoverhaul.under.LanternHollowFeature> LANTERN_HOLLOW = FEATURES.register("lantern_hollow",
            io.github.rowena151.endoverhaul.under.LanternHollowFeature::new);
    public static final DeferredHolder<Feature<?>, io.github.rowena151.endoverhaul.under.WeepingGrottoFeature> WEEPING_GROTTO = FEATURES.register("weeping_grotto",
            io.github.rowena151.endoverhaul.under.WeepingGrottoFeature::new);

    public static final DeferredHolder<Feature<?>, DeepLayerFeature> DEEP_LAYER = FEATURES.register("deep_layer", DeepLayerFeature::new);

    static {
        DENSITY_TYPES.register("deep_layer", () -> io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity.MAP_CODEC);
        DENSITY_TYPES.register("cave_biomes", () -> io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.MAP_CODEC);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        DENSITY_TYPES.register(bus);
        UnderBiomes.register();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.SpoutBottles::onUse);
    }
}
