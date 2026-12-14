package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.TooltipBlock;
import io.github.rowena151.endoverhaul.coral.DomainCoralBlock;
import io.github.rowena151.endoverhaul.coral.DomainCoralFeature;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Domain Coral (placed features): living and bleached coral, the glowing coral block, Coral Dust, the world-gen patch. */
public final class ModCoral {
    private ModCoral() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);

    private static BlockBehaviour.Properties plant(MapColor color, int light) {
        return BlockBehaviour.Properties.of().mapColor(color).noCollission().instabreak().noOcclusion().sound(SoundType.CORAL_BLOCK)
                .lightLevel(s -> light).pushReaction(PushReaction.DESTROY);
    }

    public static final DeferredBlock<DomainCoralBlock> DOMAIN_CORAL = BLOCKS.register("domain_coral",
            () -> new DomainCoralBlock(true, plant(MapColor.COLOR_MAGENTA, 5)));
    public static final DeferredBlock<DomainCoralBlock> BLEACHED_DOMAIN_CORAL = BLOCKS.register("bleached_domain_coral",
            () -> new DomainCoralBlock(false, plant(MapColor.TERRACOTTA_WHITE, 0)));
    public static final DeferredBlock<TooltipBlock> DOMAIN_CORAL_BLOCK = BLOCKS.register("domain_coral_block",
            () -> new TooltipBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(1.5F, 6.0F).sound(SoundType.CORAL_BLOCK)
                    .lightLevel(s -> 12)));

    public static final DeferredItem<BlockItem> DOMAIN_CORAL_ITEM = ITEMS.registerSimpleBlockItem(DOMAIN_CORAL);
    public static final DeferredItem<BlockItem> BLEACHED_DOMAIN_CORAL_ITEM = ITEMS.registerSimpleBlockItem(BLEACHED_DOMAIN_CORAL);
    public static final DeferredItem<BlockItem> DOMAIN_CORAL_BLOCK_ITEM = ITEMS.registerSimpleBlockItem(DOMAIN_CORAL_BLOCK);
    public static final DeferredItem<Item> CORAL_DUST = ITEMS.register("coral_dust", () -> new TooltipItem(new Item.Properties()));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> DOMAIN_CORAL_FEATURE = FEATURES.register("domain_coral", DomainCoralFeature::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
                e.accept(DOMAIN_CORAL_ITEM.get());
                e.accept(BLEACHED_DOMAIN_CORAL_ITEM.get());
            } else if (e.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
                e.accept(DOMAIN_CORAL_BLOCK_ITEM.get());
            } else if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) {
                e.accept(CORAL_DUST.get());
            }
        });
    }
}
