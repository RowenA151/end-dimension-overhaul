package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.VoidWellBlock;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The First (docs/07): the creature, their Void Well, and what the well gives. */
public final class ModFirst {
    private ModFirst() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<TheFirst>> THE_FIRST = ENTITIES.register("the_first",
            () -> EntityType.Builder.of(TheFirst::new, MobCategory.CREATURE).sized(0.7F, 3.4F).eyeHeight(3.1F).clientTrackingRange(10).build("the_first"));

    public static final DeferredBlock<VoidWellBlock> VOID_WELL = BLOCKS.register("void_well",
            () -> new VoidWellBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.SCULK).lightLevel(s -> 3).pushReaction(PushReaction.BLOCK).noOcclusion()));

    public static final DeferredItem<BlockItem> VOID_WELL_ITEM = ITEMS.registerSimpleBlockItem(VOID_WELL);
    public static final DeferredItem<TooltipItem> FIRST_LIQUID = ITEMS.register("first_liquid",
            () -> new TooltipItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<TooltipItem> SEALED_FIRST_LIQUID = ITEMS.register("sealed_first_liquid",
            () -> new TooltipItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredItem<TooltipItem> ARCHITECTURAL_FRAGMENT = ITEMS.register("architectural_fragment",
            () -> new TooltipItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<DeferredSpawnEggItem> THE_FIRST_SPAWN_EGG = ITEMS.register("the_first_spawn_egg",
            () -> new DeferredSpawnEggItem(THE_FIRST, 0x1B1F24, 0x2FD6C8, new Item.Properties()) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, java.util.List<net.minecraft.network.chat.Component> lines,
                                            net.minecraft.world.item.TooltipFlag flag) {
                    lines.add(net.minecraft.network.chat.Component.translatable("tooltip.endoverhaul.the_first_spawn_egg").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(THE_FIRST.get(), TheFirst.createAttributes().build()));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) {
                e.accept(FIRST_LIQUID.get());
                e.accept(SEALED_FIRST_LIQUID.get());
                e.accept(ARCHITECTURAL_FRAGMENT.get());
            }
            if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(VOID_WELL_ITEM.get());
            if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(THE_FIRST_SPAWN_EGG.get());
        });
    }
}
