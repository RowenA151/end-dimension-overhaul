package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import io.github.rowena151.endoverhaul.crawler.ChorusHiveBlock;
import io.github.rowena151.endoverhaul.crawler.ChorusHiveBlockEntity;
import io.github.rowena151.endoverhaul.crawler.ChorusNestFeature;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Chorus Crawlers (bestiary sphere 2): the creature, the Chorus Nest and Chorus Hive, the nest's world-gen feature and the chunk "tended" mark. */
public final class ModCrawlers {
    private ModCrawlers() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EndOverhaul.MODID);

    /** What breeds them: a Chorus Flower. */
    public static final TagKey<Item> CRAWLER_FOOD = TagKey.create(Registries.ITEM, EndOverhaul.id("chorus_crawler_food"));

    public static final DeferredHolder<EntityType<?>, EntityType<ChorusCrawler>> CHORUS_CRAWLER = ENTITIES.register("chorus_crawler",
            () -> EntityType.Builder.of(ChorusCrawler::new, MobCategory.CREATURE).sized(0.5F, 0.35F).eyeHeight(0.2F).clientTrackingRange(8)
                    .build("chorus_crawler"));

    private static BlockBehaviour.Properties hive(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASS).strength(0.6F).sound(SoundType.WOOD).ignitedByLava();
    }

    public static final DeferredBlock<ChorusHiveBlock> CHORUS_NEST = BLOCKS.register("chorus_nest", () -> new ChorusHiveBlock(true, hive(MapColor.COLOR_PURPLE)));
    public static final DeferredBlock<ChorusHiveBlock> CHORUS_HIVE = BLOCKS.register("chorus_hive", () -> new ChorusHiveBlock(false, hive(MapColor.TERRACOTTA_PURPLE)));
    public static final DeferredItem<BlockItem> CHORUS_NEST_ITEM = ITEMS.registerSimpleBlockItem(CHORUS_NEST);
    public static final DeferredItem<BlockItem> CHORUS_HIVE_ITEM = ITEMS.registerSimpleBlockItem(CHORUS_HIVE);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChorusHiveBlockEntity>> HIVE_BE = BLOCK_ENTITIES.register("chorus_hive",
            () -> BlockEntityType.Builder.of(ChorusHiveBlockEntity::new, CHORUS_NEST.get(), CHORUS_HIVE.get()).build(null));

    public static final DeferredItem<DeferredSpawnEggItem> CHORUS_CRAWLER_SPAWN_EGG = ITEMS.register("chorus_crawler_spawn_egg",
            () -> new DeferredSpawnEggItem(CHORUS_CRAWLER, 0xD9C2E6, 0x9B4FD1, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.chorus_crawler_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CHORUS_NEST_FEATURE = FEATURES.register("chorus_nest", ChorusNestFeature::new);

    /** Game time a Chorus Crawler last fed in this chunk (0: never). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> TENDED = ATTACHMENTS.register("chorus_tended",
            () -> AttachmentType.builder(() -> 0L).serialize(com.mojang.serialization.Codec.LONG).build());

    /** On a hive or nest item: how many of the carried fill's deposits were fed on Stabilised Chorus. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STABLE_DEPOSITS = COMPONENTS.registerComponentType("stable_deposits",
            b -> b.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        FEATURES.register(bus);
        ATTACHMENTS.register(bus);
        COMPONENTS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(CHORUS_CRAWLER.get(), ChorusCrawler.createAttributes().build()));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(CHORUS_CRAWLER_SPAWN_EGG.get());
            else if (e.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) e.accept(CHORUS_NEST_ITEM.get());
            else if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(CHORUS_HIVE_ITEM.get());
        });
    }
}
