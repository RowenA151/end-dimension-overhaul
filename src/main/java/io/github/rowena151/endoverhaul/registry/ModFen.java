package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.fen.AshenMossBlock;
import io.github.rowena151.endoverhaul.fen.FenAshBlock;
import io.github.rowena151.endoverhaul.fen.FenFeature;
import io.github.rowena151.endoverhaul.fen.FenSiltBlock;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Breath Fen (docs/20, 2026-12-19): its biome key, the dead fen's blocks and its world-gen feature. */
public final class ModFen {
    private ModFen() {}

    public static final ResourceKey<Biome> BREATH_FEN = ResourceKey.create(Registries.BIOME, EndOverhaul.id("breath_fen"));

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);

    /** Breath Moss gone grey where a fen has no life; it turns green again where a dragon gives the spot life. */
    public static final DeferredBlock<AshenMossBlock> ASHEN_MOSS = BLOCKS.register("ashen_moss",
            () -> new AshenMossBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.1F).sound(SoundType.MOSS)
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<TooltipBlockItem> ASHEN_MOSS_ITEM = ITEMS.register("ashen_moss", () -> new TooltipBlockItem(ASHEN_MOSS.get(), new Item.Properties()));

    /** A thin layer of grey ash on a dead fen's floor; it blows away when life comes back. */
    public static final DeferredBlock<FenAshBlock> FEN_ASH = BLOCKS.register("fen_ash",
            () -> new FenAshBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.1F).noOcclusion().replaceable()
                    .sound(SoundType.SAND).pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<TooltipBlockItem> FEN_ASH_ITEM = ITEMS.register("fen_ash", () -> new TooltipBlockItem(FEN_ASH.get(), new Item.Properties()));

    /** A fen pool's floor: under tears while the fen lives, dry and cracked when it dies. */
    public static final DeferredBlock<FenSiltBlock> FEN_SILT = BLOCKS.register("fen_silt",
            () -> new FenSiltBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PURPLE).strength(0.6F).sound(SoundType.MUD)));
    public static final DeferredItem<TooltipBlockItem> FEN_SILT_ITEM = ITEMS.register("fen_silt", () -> new TooltipBlockItem(FEN_SILT.get(), new Item.Properties()));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> BREATH_FEN_FEATURE = FEATURES.register("breath_fen", FenFeature::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
    }
}
