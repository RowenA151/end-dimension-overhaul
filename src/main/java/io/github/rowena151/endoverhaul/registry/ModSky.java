package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import io.github.rowena151.endoverhaul.skylayer.FixedStarBlock;
import io.github.rowena151.endoverhaul.skylayer.SkyBiomes;
import io.github.rowena151.endoverhaul.skylayer.SkyLayerFeature;
import io.github.rowena151.endoverhaul.skylayer.SkyRuntime;
import io.github.rowena151.endoverhaul.skylayer.StormglassBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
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

/** The sky layer (docs/22): Stormglass, the Fixed Star, the sky islands' feature, the sky biomes' rules and the runtime rules. */
public final class ModSky {
    private ModSky() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);

    public static final DeferredBlock<StormglassBlock> STORMGLASS = BLOCKS.register("stormglass",
            () -> new StormglassBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.6F, 1.0F).sound(SoundType.AMETHYST)
                    .noOcclusion().lightLevel(StormglassBlock::light).isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    public static final DeferredItem<BlockItem> STORMGLASS_ITEM = ITEMS.register("stormglass", () -> new TooltipBlockItem(STORMGLASS.get(), new Item.Properties()));

    public static final DeferredBlock<FixedStarBlock> FIXED_STAR = BLOCKS.register("fixed_star",
            () -> new FixedStarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(Sturdy.HARDNESS, Sturdy.BLAST).noLootTable()
                    .lightLevel(s -> 15).sound(SoundType.AMETHYST).pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, t) -> false)
                    .emissiveRendering((s, l, p) -> true)));
    public static final DeferredItem<BlockItem> FIXED_STAR_ITEM = ITEMS.register("fixed_star", () -> new TooltipBlockItem(FIXED_STAR.get(), new Item.Properties()));

    public static final DeferredHolder<Feature<?>, SkyLayerFeature> SKY_LAYER = FEATURES.register("sky_layer", () -> new SkyLayerFeature(NoneFeatureConfiguration.CODEC));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        SkyBiomes.register();
        SkyRuntime.register();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.skylife.SkySpawner::onLevelTick);
        io.github.rowena151.endoverhaul.skylayer.ThermalSync.register(bus);
        io.github.rowena151.endoverhaul.anim.Floored.register(bus);
    }
}
