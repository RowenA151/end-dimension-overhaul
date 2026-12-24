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
    public static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.DensityFunction>> DENSITY_TYPES =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, EndOverhaul.MODID);

    public static final DeferredBlock<TearspoutBlock> TEARSPOUT = BLOCKS.register("tearspout",
            () -> new TearspoutBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).replaceable().noCollission().noLootTable()
                    .lightLevel(TearspoutBlock::light).randomTicks().pushReaction(PushReaction.DESTROY).noOcclusion().strength(-1.0F, 3600000.0F)));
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
                    .sound(net.minecraft.world.level.block.SoundType.WOOL).noOcclusion().ignitedByLava().lightLevel(io.github.rowena151.endoverhaul.under.MothRoostBlock::light)));
    public static final DeferredItem<BlockItem> MOTH_ROOST_ITEM = ITEMS.register("moth_roost", () -> new TooltipBlockItem(MOTH_ROOST.get(), new Item.Properties()) {
        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, java.util.List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
            super.appendHoverText(stack, ctx, lines, flag);
            lines.add(io.github.rowena151.endoverhaul.nest.Nests.count(stack, "moths", io.github.rowena151.endoverhaul.under.MothRoostBlock.MOTHS, 0, io.github.rowena151.endoverhaul.config.UnderConfig.roostCapacity()));
            lines.add(io.github.rowena151.endoverhaul.nest.Nests.count(stack, "dust", io.github.rowena151.endoverhaul.under.MothRoostBlock.DUST, 0, io.github.rowena151.endoverhaul.under.MothRoostBlock.FULL_DUST));
        }
    });
    public static final DeferredBlock<io.github.rowena151.endoverhaul.moth.MothCocoonBlock> MOTH_COCOON = BLOCKS.register("moth_cocoon",
            () -> new io.github.rowena151.endoverhaul.moth.MothCocoonBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.3F)
                    .noOcclusion().noCollission().randomTicks().pushReaction(PushReaction.DESTROY).lightLevel(io.github.rowena151.endoverhaul.moth.MothCocoonBlock::light)));
    /** What is left of a cocoon, in an End Ship's hold. No item: it breaks into String. */
    public static final DeferredBlock<io.github.rowena151.endoverhaul.moth.MothHuskBlock> MOTH_HUSK = BLOCKS.register("moth_husk",
            () -> new io.github.rowena151.endoverhaul.moth.MothHuskBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.3F)
                    .noOcclusion().noCollission().pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> MOTH_COCOON_ITEM = ITEMS.register("moth_cocoon", () -> new TooltipBlockItem(MOTH_COCOON.get(), new Item.Properties()));
    public static final DeferredHolder<Feature<?>, io.github.rowena151.endoverhaul.under.LanternHollowFeature> LANTERN_HOLLOW = FEATURES.register("lantern_hollow",
            io.github.rowena151.endoverhaul.under.LanternHollowFeature::new);
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<io.github.rowena151.endoverhaul.under.ChimeCrawler>> CHIME_CRAWLER =
            ENTITIES.register("chime_crawler", () -> net.minecraft.world.entity.EntityType.Builder.of(io.github.rowena151.endoverhaul.under.ChimeCrawler::new,
                    net.minecraft.world.entity.MobCategory.MONSTER).sized(1.3F, 0.8F).eyeHeight(0.4F).clientTrackingRange(8).build("chime_crawler"));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> CHIME_CRAWLER_SPAWN_EGG = ITEMS.register("chime_crawler_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(CHIME_CRAWLER, 0xD8D0E8, 0x8E6BC8, new Item.Properties()) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, java.util.List<net.minecraft.network.chat.Component> lines,
                        net.minecraft.world.item.TooltipFlag flag) {
                    lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.chime_crawler_spawn_egg").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });
    public static final DeferredBlock<io.github.rowena151.endoverhaul.under.ChimeNestBlock> CHIME_NEST = BLOCKS.register("chime_nest",
            () -> new io.github.rowena151.endoverhaul.under.ChimeNestBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.8F)
                    .sound(net.minecraft.world.level.block.SoundType.FROGSPAWN).noOcclusion().randomTicks()));
    public static final DeferredItem<BlockItem> CHIME_NEST_ITEM = ITEMS.register("chime_nest", () -> new TooltipBlockItem(CHIME_NEST.get(), new Item.Properties()));
    public static final DeferredHolder<Feature<?>, io.github.rowena151.endoverhaul.under.CrystalHollowFeature> CRYSTAL_HOLLOW = FEATURES.register("crystal_hollow",
            io.github.rowena151.endoverhaul.under.CrystalHollowFeature::new);
    public static final DeferredHolder<Feature<?>, io.github.rowena151.endoverhaul.under.WeepingGrottoFeature> WEEPING_GROTTO = FEATURES.register("weeping_grotto",
            io.github.rowena151.endoverhaul.under.WeepingGrottoFeature::new);

    public static final DeferredBlock<io.github.rowena151.endoverhaul.under.BreathingSlateBlock> BREATHING_SLATE = BLOCKS.register("breathing_slate",
            () -> new io.github.rowena151.endoverhaul.under.BreathingSlateBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.DEEPSLATE)
                    .mapColor(MapColor.COLOR_CYAN).sound(ModSounds.VOID_SLATE).lightLevel(s -> 3)
                    // a natural vent works anywhere: pistons must not carry one out of its breach
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> BREATHING_SLATE_ITEM = ITEMS.register("breathing_slate", () -> new TooltipBlockItem(BREATHING_SLATE.get(), new Item.Properties()));
    public static final DeferredHolder<Feature<?>, io.github.rowena151.endoverhaul.under.DeepBreachFeature> DEEP_BREACH = FEATURES.register("deep_breach",
            io.github.rowena151.endoverhaul.under.DeepBreachFeature::new);

    public static final DeferredRegister<net.minecraft.sounds.SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, EndOverhaul.MODID);
    public static final DeferredHolder<net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundEvent> HEART_BEAT = SOUNDS.register("heart_hollow.beat",
            () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(EndOverhaul.id("heart_hollow.beat")));
    public static final DeferredBlock<io.github.rowena151.endoverhaul.under.HeartveinBlock> HEARTVEIN = BLOCKS.register("heartvein",
            () -> new io.github.rowena151.endoverhaul.under.HeartveinBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.MANGROVE_LOG)
                    .mapColor(MapColor.COLOR_MAGENTA).randomTicks().lightLevel(io.github.rowena151.endoverhaul.under.HeartveinBlock::light)));
    public static final DeferredItem<BlockItem> HEARTVEIN_ITEM = ITEMS.register("heartvein", () -> new TooltipBlockItem(HEARTVEIN.get(), new Item.Properties()));
    public static final DeferredBlock<io.github.rowena151.endoverhaul.under.PulsePodBlock> PULSE_POD = BLOCKS.register("pulse_pod",
            () -> new io.github.rowena151.endoverhaul.under.PulsePodBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.COCOA)
                    .mapColor(MapColor.COLOR_CYAN).lightLevel(io.github.rowena151.endoverhaul.under.PulsePodBlock::light).pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<io.github.rowena151.endoverhaul.item.PulsePodItem> PULSE_POD_ITEM = ITEMS.register("pulse_pod",
            () -> new io.github.rowena151.endoverhaul.item.PulsePodItem(PULSE_POD.get(), new Item.Properties()
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build())));
    public static final DeferredHolder<Feature<?>, io.github.rowena151.endoverhaul.under.HeartHollowFeature> HEART_HOLLOW = FEATURES.register("heart_hollow",
            io.github.rowena151.endoverhaul.under.HeartHollowFeature::new);

    public static final DeferredHolder<Feature<?>, DeepLayerFeature> DEEP_LAYER = FEATURES.register("deep_layer", DeepLayerFeature::new);

    static {
        DENSITY_TYPES.register("deep_layer", () -> io.github.rowena151.endoverhaul.worldgen.DeepLayerDensity.MAP_CODEC);
        DENSITY_TYPES.register("dragonfall", () -> io.github.rowena151.endoverhaul.worldgen.DragonfallSource.MAP_CODEC);
        DENSITY_TYPES.register("cave_biomes", () -> io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.MAP_CODEC);
        DENSITY_TYPES.register("deep_breach", () -> io.github.rowena151.endoverhaul.worldgen.BreachRockDensity.MAP_CODEC);
    }

    public static void register(IEventBus bus) {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.HushCharge::onGameEvent);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.HushCharge::onLevelTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.HushCharge::onStopped);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        ENTITIES.register(bus);
        DENSITY_TYPES.register(bus);
        SOUNDS.register(bus);
        io.github.rowena151.endoverhaul.under.HeartHollows.register();
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) ->
                e.put(CHIME_CRAWLER.get(), io.github.rowena151.endoverhaul.under.ChimeCrawler.createAttributes().build()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.AmethystHush::onUse);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.AmethystHush::onStrike);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.AmethystHush::onHit);
        io.github.rowena151.endoverhaul.under.CrystalChoir.register(bus);
        io.github.rowena151.endoverhaul.under.BreachBreath.register(bus);
        UnderBiomes.register();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.HangingWatersLife::onLevelTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.HangingWatersLife::onEntityTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.entity.InSight::onEntityTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.SpoutBottles::onUse);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.BreathingSlateBlock::onTick);
    }
}
