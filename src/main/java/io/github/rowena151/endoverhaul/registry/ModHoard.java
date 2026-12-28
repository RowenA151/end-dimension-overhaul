package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.hoard.HoardCharges;
import io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock;
import io.github.rowena151.endoverhaul.hoard.HoardCrystalItem;
import io.github.rowena151.endoverhaul.hoard.HoardSteeping;
import io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlock;
import io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The End's one mined treasure (Rowen 2026-12-18): Hoard Crystal, XP set into End Stone, found as small veins deep in
 * island cores (in the Void Slate pass) and made by pouring XP into End Stone. It drops XP only; Silk Touch keeps it.
 */
public final class ModHoard {
    private ModHoard() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);

    public static final DeferredBlock<HoardCrystalBlock> HOARD_CRYSTAL = BLOCKS.register("hoard_crystal",
            () -> new HoardCrystalBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.END_STONE).mapColor(MapColor.COLOR_LIGHT_GREEN)
                    .strength(4.5F, 9.0F).requiresCorrectToolForDrops().sound(SoundType.AMETHYST).lightLevel(s -> HoardCharges.light(s.getValue(HoardCrystalBlock.CHARGES),
                            EndOverhaulConfig.hoardCrystalLight(), EndOverhaulConfig.hoardCrystalFullLight()))));
    public static final DeferredItem<BlockItem> HOARD_CRYSTAL_ITEM = ITEMS.register("hoard_crystal",
            () -> new HoardCrystalItem(HOARD_CRYSTAL.get(), new Item.Properties()));

    /** End Stone part way to a Hoard Crystal; no item. */
    public static final DeferredBlock<SteepedEndStoneBlock> STEEPED_END_STONE = BLOCKS.register("steeped_end_stone",
            () -> new SteepedEndStoneBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.END_STONE)
                    .lightLevel(s -> s.getValue(SteepedEndStoneBlock.STAGE) == SteepedEndStoneBlock.KEPT ? 9 : s.getValue(SteepedEndStoneBlock.STAGE))));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SteepedEndStoneBlockEntity>> STEEPED_END_STONE_BE =
            BLOCK_ENTITIES.register("steeped_end_stone", () -> BlockEntityType.Builder.of(SteepedEndStoneBlockEntity::new, STEEPED_END_STONE.get()).build(null));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        HoardSteeping.register();
    }
}
