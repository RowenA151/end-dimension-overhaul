package io.github.rowena151.endoverhaul.registry;

import com.google.common.collect.ImmutableSet;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gravity.GravityCrystalItem;
import io.github.rowena151.endoverhaul.gravity.Upfall;
import io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock;
import io.github.rowena151.endoverhaul.gravity.UpfallCrystalBlock;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The gravity set (change plan 2026-12-20): Upfall Clusters and their flip fields, Upfall Crystal, Upfall Shards, the Gravity Crystal. */
public final class ModGravity {
    private ModGravity() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.MODID);

    /** Holds a flip field under it while it hangs from a ceiling. */
    public static final DeferredBlock<UpfallClusterBlock> UPFALL_CLUSTER = BLOCKS.register("upfall_cluster",
            () -> new UpfallClusterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).forceSolidOn().noOcclusion().strength(1.5F)
                    .sound(SoundType.AMETHYST_CLUSTER).lightLevel(s -> s.getValue(UpfallClusterBlock.RIPE) ? 13 : 9)
                    .requiresCorrectToolForDrops().pushReaction(PushReaction.DESTROY)));
    /** The pearl prisms of an Upfall Chandelier. */
    public static final DeferredBlock<UpfallCrystalBlock> UPFALL_CRYSTAL = BLOCKS.register("upfall_crystal",
            () -> new UpfallCrystalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1.5F, 6.0F).noOcclusion()
                    .sound(SoundType.AMETHYST).lightLevel(s -> 10).requiresCorrectToolForDrops()));

    /** End Stone with a cluster's veins in it, which carry its field further. */
    public static final DeferredBlock<io.github.rowena151.endoverhaul.gravity.VeinedEndStoneBlock> VEINED_END_STONE = BLOCKS.register("veined_end_stone",
            () -> new io.github.rowena151.endoverhaul.gravity.VeinedEndStoneBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.END_STONE).lightLevel(s -> 4)));

    public static final DeferredItem<BlockItem> VEINED_END_STONE_ITEM = ITEMS.registerSimpleBlockItem(VEINED_END_STONE);
    public static final DeferredItem<BlockItem> UPFALL_CLUSTER_ITEM = ITEMS.registerSimpleBlockItem(UPFALL_CLUSTER);
    public static final DeferredItem<BlockItem> UPFALL_CRYSTAL_ITEM = ITEMS.registerSimpleBlockItem(UPFALL_CRYSTAL);
    public static final DeferredItem<TooltipItem> UPFALL_SHARD = ITEMS.register("upfall_shard", () -> new TooltipItem(new Item.Properties()));
    public static final DeferredItem<GravityCrystalItem> GRAVITY_CRYSTAL = ITEMS.register("gravity_crystal",
            () -> new GravityCrystalItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final ResourceKey<PoiType> UPFALL_POI = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, EndOverhaul.id("upfall_cluster"));
    public static final DeferredHolder<PoiType, PoiType> UPFALL_POI_TYPE = POI_TYPES.register("upfall_cluster",
            () -> new PoiType(ImmutableSet.copyOf(UPFALL_CLUSTER.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        POI_TYPES.register(bus);
        Upfall.register();
        io.github.rowena151.endoverhaul.gravity.Push.register(bus);
        io.github.rowena151.endoverhaul.gravity.WingsInHand.register();
        io.github.rowena151.endoverhaul.gravity.UpfallTrim.register();
    }
}
