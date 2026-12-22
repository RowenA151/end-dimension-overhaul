package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.crawler.BoundCocoonBlock;
import io.github.rowena151.endoverhaul.crawler.ChainboundCrawler;
import io.github.rowena151.endoverhaul.entity.Shellward;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Threshold Keeper's companions (2026-12-17): the Chainbound Crawler (its dungeon's Bound Cocoon) and the Shellward (its hall). */
public final class ModKeeperCompanions {
    private ModKeeperCompanions() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ChainboundCrawler>> CHAINBOUND_CRAWLER = ENTITIES.register("chainbound_crawler",
            () -> EntityType.Builder.of(ChainboundCrawler::new, MobCategory.MONSTER).sized(1.3F, 0.6F).eyeHeight(0.4F).clientTrackingRange(8).build("chainbound_crawler"));
    public static final DeferredHolder<EntityType<?>, EntityType<Shellward>> SHELLWARD = ENTITIES.register("shellward",
            () -> EntityType.Builder.of(Shellward::new, MobCategory.MONSTER).sized(0.8F, 0.95F).eyeHeight(0.8F).clientTrackingRange(8).build("shellward"));

    /** The Chainbound Crawlers' nest, hung in the dungeon where a spawner would stand. */
    public static final DeferredBlock<BoundCocoonBlock> BOUND_COCOON = BLOCKS.register("bound_cocoon",
            () -> new BoundCocoonBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(3.0F).requiresCorrectToolForDrops().randomTicks()
                    .noOcclusion().sound(SoundType.CHAIN).lightLevel(s -> s.getValue(BoundCocoonBlock.STIRRING) ? 7 : 3).pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> BOUND_COCOON_ITEM = ITEMS.register("bound_cocoon", () -> new TooltipBlockItem(BOUND_COCOON.get(), new Item.Properties()));

    public static final DeferredItem<DeferredSpawnEggItem> CHAINBOUND_CRAWLER_SPAWN_EGG = egg("chainbound_crawler", CHAINBOUND_CRAWLER, 0x726B56, 0xD6D2A0);
    public static final DeferredItem<DeferredSpawnEggItem> SHELLWARD_SPAWN_EGG = egg("shellward", SHELLWARD, 0xD2CC96, 0x3FBF8C);

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                lines.add(Component.translatable("tooltip.endoverhaul." + name + "_spawn_egg").withStyle(ChatFormatting.GRAY));
            }
        });
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(CHAINBOUND_CRAWLER.get(), ChainboundCrawler.createAttributes().build());
            e.put(SHELLWARD.get(), Shellward.createAttributes().build());
        });
    }
}
