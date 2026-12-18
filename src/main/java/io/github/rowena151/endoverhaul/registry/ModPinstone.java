package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import io.github.rowena151.endoverhaul.pinstone.Pinstone;
import io.github.rowena151.endoverhaul.pinstone.PinstoneBlock;
import io.github.rowena151.endoverhaul.pinstone.PinstoneFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Pinstone (docs/19, built 2026-12-18): a rock mined in the End caves under domain islands; nothing teleports within
 * {@code pinstone.radius} blocks of it. One block, its world-gen vein feature, and its field. No ore, no ingot.
 */
public final class ModPinstone {
    private ModPinstone() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);

    /** Dense and matte, about as slow to mine as deepslate; an iron pickaxe or better (tags). */
    public static final DeferredBlock<PinstoneBlock> PINSTONE = BLOCKS.register("pinstone",
            () -> new PinstoneBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE).mapColor(MapColor.COLOR_PURPLE)
                    .strength(3.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)));
    public static final DeferredItem<BlockItem> PINSTONE_ITEM = ITEMS.register("pinstone",
            () -> new TooltipBlockItem(PINSTONE.get(), new Item.Properties()));

    public static final DeferredHolder<Feature<?>, PinstoneFeature> PINSTONE_VEINS = FEATURES.register("pinstone_veins", PinstoneFeature::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        Pinstone.register();
    }
}
