package io.github.rowena151.endoverhaul.registry;

import com.google.common.collect.ImmutableSet;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.home.LivingLoamBlock;
import io.github.rowena151.endoverhaul.home.VoidAnchorBlock;
import io.github.rowena151.endoverhaul.home.VoidCatch;
import io.github.rowena151.endoverhaul.home.WardLanternBlock;
import io.github.rowena151.endoverhaul.home.Wards;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Blocks that make a stretch of the End a home (docs/08, Rowen 2026-12-23): the Void Anchor, the Ward Lantern and Living
 * Loam. Pinstone ({@link ModPinstone}) is the fourth: it keeps Endermen from teleporting in.
 */
public final class ModHome {
    private ModHome() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.MODID);

    public static final DeferredBlock<VoidAnchorBlock> VOID_ANCHOR = BLOCKS.register("void_anchor", () -> new VoidAnchorBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).strength(5.0F, 1200.0F).requiresCorrectToolForDrops().noOcclusion().sound(ModSounds.POLISHED_VOID_SLATE)
            .lightLevel(VoidAnchorBlock::light)));
    public static final DeferredBlock<WardLanternBlock> WARD_LANTERN = BLOCKS.register("ward_lantern", () -> new WardLanternBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_CYAN).forceSolidOn().strength(3.5F).requiresCorrectToolForDrops().noOcclusion().sound(ModSounds.SHELF_CRYSTAL)
            .lightLevel(s -> WardLanternBlock.lit(s) ? 12 : 0).pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<LivingLoamBlock> LIVING_LOAM = BLOCKS.register("living_loam", () -> new LivingLoamBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.TERRACOTTA_PURPLE).strength(0.6F).sound(ModSounds.CHORUS_LOAM).randomTicks()));

    public static final DeferredItem<BlockItem> VOID_ANCHOR_ITEM = item(VOID_ANCHOR);
    public static final DeferredItem<BlockItem> WARD_LANTERN_ITEM = item(WARD_LANTERN);
    public static final DeferredItem<BlockItem> LIVING_LOAM_ITEM = item(LIVING_LOAM);

    public static final ResourceKey<PoiType> VOID_ANCHOR_POI = poi(VOID_ANCHOR);
    public static final ResourceKey<PoiType> WARD_LANTERN_POI = poi(WARD_LANTERN);

    private static DeferredItem<BlockItem> item(DeferredBlock<? extends Block> b) {
        return ITEMS.register(b.getId().getPath(), () -> new TooltipBlockItem(b.get(), new Item.Properties()));
    }

    /** Where they stand is kept by the game with the chunks, as for Drift Crystals. */
    private static ResourceKey<PoiType> poi(DeferredBlock<? extends Block> b) {
        Supplier<PoiType> type = () -> new PoiType(ImmutableSet.copyOf(b.get().getStateDefinition().getPossibleStates()), 0, 1);
        return POI_TYPES.register(b.getId().getPath(), type).getKey();
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        POI_TYPES.register(bus);
        VoidCatch.register();
        Wards.register(bus);
    }
}
