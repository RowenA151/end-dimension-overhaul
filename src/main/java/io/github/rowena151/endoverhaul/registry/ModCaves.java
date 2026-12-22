package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.crawler.CrawlerSacBlock;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.crawler.SeamCrawlerSpawner;
import io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The End caves (research/end-ecosystem-blocks-v2): the Seam Crawler, its Crawler Sacs, and the feature that dresses the caves. */
public final class ModCaves {
    private ModCaves() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<SeamCrawler>> SEAM_CRAWLER = ENTITIES.register("seam_crawler",
            () -> EntityType.Builder.of(SeamCrawler::new, MobCategory.MONSTER).sized(1.3F, 0.6F).eyeHeight(0.4F).clientTrackingRange(8).build("seam_crawler"));

    public static final DeferredBlock<CrawlerSacBlock> CRAWLER_SAC = BLOCKS.register("crawler_sac",
            () -> new CrawlerSacBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.6F).noOcclusion().randomTicks().ignitedByLava()
                    .sound(SoundType.FROGSPAWN).pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> CRAWLER_SAC_ITEM = ITEMS.register("crawler_sac", () -> new BlockItem(CRAWLER_SAC.get(), new Item.Properties()) {
        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("tooltip.endoverhaul.crawler_sac").withStyle(ChatFormatting.GRAY));
            lines.add(io.github.rowena151.endoverhaul.nest.Nests.count(stack, "eggs", CrawlerSacBlock.EGGS, CrawlerSacBlock.FULL, CrawlerSacBlock.FULL));
        }
    });

    public static final DeferredItem<DeferredSpawnEggItem> SEAM_CRAWLER_SPAWN_EGG = ITEMS.register("seam_crawler_spawn_egg",
            () -> new DeferredSpawnEggItem(SEAM_CRAWLER, 0xB8B48A, 0x7A3FC0, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.seam_crawler_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    public static final DeferredHolder<Feature<?>, CaveDecorFeature> CAVE_DECOR = FEATURES.register("cave_decor",
            () -> new CaveDecorFeature(NoneFeatureConfiguration.CODEC));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(SEAM_CRAWLER.get(), SeamCrawler.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener(SeamCrawlerSpawner::onLevelTick);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, io.github.rowena151.endoverhaul.crawler.SeamCaches::onBreak);
        NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.crawler.SeamCaches::onUse);
    }
}
