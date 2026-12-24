package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.home.BroodHeartBlock;
import io.github.rowena151.endoverhaul.home.HomeKind;
import io.github.rowena151.endoverhaul.home.SkyHomes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The nests of the big ones and the Brood Heart in them (Rowen 2026-12-23). */
public final class ModHomes {
    private ModHomes() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    /** Only a player ends a nest: no blast, no dragon and no piston moves its heart. */
    public static final DeferredBlock<BroodHeartBlock> BROOD_HEART = BLOCKS.register("brood_heart",
            () -> new BroodHeartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(5.0F, 3600000.0F).sound(ModSounds.WYRM_EGG)
                    .lightLevel(BroodHeartBlock::light).noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BroodHeartBlock.HeartItem> BROOD_HEART_ITEM = ITEMS.register("brood_heart",
            () -> new BroodHeartBlock.HeartItem(BROOD_HEART.get(), new Item.Properties().stacksTo(1).component(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(BroodHeartBlock.KIND, HomeKind.RAGWING)).rarity(Rarity.RARE).fireResistant()));

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        SkyHomes.register();
        io.github.rowena151.endoverhaul.skylife.Mourning.register();
    }
}
