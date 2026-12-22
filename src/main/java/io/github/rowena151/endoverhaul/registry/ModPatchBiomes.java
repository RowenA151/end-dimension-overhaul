package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapBlock;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapFeature;
import io.github.rowena151.endoverhaul.patchbiome.ObsidianOutcropFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Obsidian Wastes and the Duskcap Forest (docs/11, V1-I): patch biomes over the End Wastes; and the Inverted Shelf (1.0.0). */
public final class ModPatchBiomes {
    private ModPatchBiomes() {}

    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> OBSIDIAN_WASTES =
            net.minecraft.resources.ResourceKey.create(Registries.BIOME, EndOverhaul.id("obsidian_wastes"));
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> DUSKCAP_FOREST =
            net.minecraft.resources.ResourceKey.create(Registries.BIOME, EndOverhaul.id("duskcap_forest"));
    /** The Inverted Shelf (1.0.0): big islands hanging a range of spires and shelves under them. */
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> INVERTED_SHELF =
            net.minecraft.resources.ResourceKey.create(Registries.BIOME, EndOverhaul.id("inverted_shelf"));

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);

    /** The giant End mushroom's cap: dim, or glowing where a living dragon gives life. */
    public static final DeferredBlock<DuskcapBlock> DUSKCAP = BLOCKS.register("duskcap",
            () -> new DuskcapBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).instrument(NoteBlockInstrument.BASS)
                    .strength(0.2F).sound(SoundType.WOOD).ignitedByLava().lightLevel(s -> s.getValue(DuskcapBlock.LIT) ? 11 : 0)));
    public static final DeferredItem<TooltipBlockItem> DUSKCAP_ITEM = ITEMS.register("duskcap", () -> new TooltipBlockItem(DUSKCAP.get(), new Item.Properties()));
    /** The pale flesh of a Duskcap's stalk. */
    public static final DeferredBlock<net.minecraft.world.level.block.RotatedPillarBlock> DUSKCAP_STEM = BLOCKS.register("duskcap_stem",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).instrument(NoteBlockInstrument.BASS)
                    .strength(0.4F).sound(SoundType.WOOD).ignitedByLava()));
    public static final DeferredItem<TooltipBlockItem> DUSKCAP_STEM_ITEM = ITEMS.register("duskcap_stem", () -> new TooltipBlockItem(DUSKCAP_STEM.get(), new Item.Properties()));
    /** Little Duskcaps on the forest floor, one to three to a block: picked, cooked, or grown into a giant. */
    public static final DeferredBlock<io.github.rowena151.endoverhaul.patchbiome.DuskcapSproutBlock> DUSKCAP_SPROUTS = BLOCKS.register("duskcap_sprouts",
            () -> new io.github.rowena151.endoverhaul.patchbiome.DuskcapSproutBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .instabreak().sound(SoundType.FUNGUS).noCollission().noOcclusion().offsetType(BlockBehaviour.OffsetType.XZ)
                    .lightLevel(io.github.rowena151.endoverhaul.patchbiome.DuskcapSproutBlock::light)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredItem<TooltipBlockItem> DUSKCAP_SPROUTS_ITEM = ITEMS.register("duskcap_sprouts", () -> new TooltipBlockItem(DUSKCAP_SPROUTS.get(), new Item.Properties()));
    /** The Spore Puff (change plan Dec 20): a pod on Duskcap mycelium that bursts to lift you, then lets you down slowly. */
    public static final DeferredBlock<io.github.rowena151.endoverhaul.patchbiome.SporePuffBlock> SPORE_PUFF = BLOCKS.register("spore_puff",
            () -> new io.github.rowena151.endoverhaul.patchbiome.SporePuffBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(0.5F).sound(SoundType.FUNGUS) /* not instant: a hit bursts it (attack) rather than breaking it */.noCollission().noOcclusion().lightLevel(s -> 3)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredItem<TooltipBlockItem> SPORE_PUFF_ITEM = ITEMS.register("spore_puff", () -> new TooltipBlockItem(SPORE_PUFF.get(), new Item.Properties()));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> OBSIDIAN_OUTCROPS = FEATURES.register("obsidian_outcrops", ObsidianOutcropFeature::new);
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> DUSKCAPS = FEATURES.register("duskcaps", DuskcapFeature::new);
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> INVERTED_SHELF_GROWTH =
            FEATURES.register("inverted_shelf_growth", io.github.rowena151.endoverhaul.patchbiome.InvertedShelfFeature::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.patchbiome.CapGlide::before);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.patchbiome.CapGlide::after);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.patchbiome.CapGlide::soften);
        // The Inverted Shelf is chosen by height under other biomes' islands (change plan 2026-12-20, docs/21).
        io.github.rowena151.endoverhaul.lattice.VerticalBiomeRules.GLOBAL.register(new io.github.rowena151.endoverhaul.worldgen.InvertedShelfRule());
    }
}
