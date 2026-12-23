package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChorusHarvest;
import io.github.rowena151.endoverhaul.chorus.ChorusLitterBlock;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.chorus.Driftvine;
import io.github.rowena151.endoverhaul.chorus.DriftvineBlock;
import io.github.rowena151.endoverhaul.chorus.DriftvinePlantBlock;
import io.github.rowena151.endoverhaul.chorus.GroveSproutBlock;
import io.github.rowena151.endoverhaul.chorus.PithJointBlock;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusFeature;
import io.github.rowena151.endoverhaul.chorus.UnstableChorusFeature;
import io.github.rowena151.endoverhaul.chorus.UnstableChorusFlowerBlock;
import io.github.rowena151.endoverhaul.chorus.UnstableChorusPlantBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.material.PushReaction;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusFlowerBlock;
import io.github.rowena151.endoverhaul.chorus.StabilisedChorusPlantBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Stabilised Chorus (placed features) and the T7 chorus types: stems, flowers, fruit, sprouts, litter, Pith Joints and Driftvine. */
public final class ModChorus {
    private ModChorus() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);

    public static final DeferredBlock<StabilisedChorusPlantBlock> STABILISED_CHORUS_PLANT = BLOCKS.register("stabilised_chorus_plant",
            () -> new StabilisedChorusPlantBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHORUS_PLANT).mapColor(MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<StabilisedChorusFlowerBlock> STABILISED_CHORUS_FLOWER = BLOCKS.register("stabilised_chorus_flower",
            () -> new StabilisedChorusFlowerBlock(STABILISED_CHORUS_PLANT.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.CHORUS_FLOWER).mapColor(MapColor.COLOR_LIGHT_BLUE)));

    public static final DeferredItem<BlockItem> STABILISED_CHORUS_PLANT_ITEM = ITEMS.registerSimpleBlockItem(STABILISED_CHORUS_PLANT);
    public static final DeferredItem<BlockItem> STABILISED_CHORUS_FLOWER_ITEM = ITEMS.registerSimpleBlockItem(STABILISED_CHORUS_FLOWER);

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> STABILISED_CHORUS_FEATURE =
            FEATURES.register("stabilised_chorus", StabilisedChorusFeature::new);

    // T7: the unstable type, the per-type sprouts and litter, the litter palette, Pith Joints and Driftvine.
    public static final DeferredRegister<net.minecraft.world.effect.MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, EndOverhaul.MODID);
    public static final DeferredHolder<net.minecraft.world.effect.MobEffect, io.github.rowena151.endoverhaul.effect.UnstableEffect> UNSTABLE =
            EFFECTS.register("unstable", io.github.rowena151.endoverhaul.effect.UnstableEffect::new);

    public static final DeferredBlock<UnstableChorusPlantBlock> UNSTABLE_CHORUS_PLANT = BLOCKS.register("unstable_chorus_plant",
            () -> new UnstableChorusPlantBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CHORUS_PLANT).mapColor(MapColor.COLOR_MAGENTA).sound(ModSounds.UNSTABLE_CHORUS)));
    public static final DeferredBlock<UnstableChorusFlowerBlock> UNSTABLE_CHORUS_FLOWER = BLOCKS.register("unstable_chorus_flower",
            () -> new UnstableChorusFlowerBlock(UNSTABLE_CHORUS_PLANT.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.CHORUS_FLOWER).mapColor(MapColor.COLOR_MAGENTA).sound(ModSounds.UNSTABLE_CHORUS)));
    public static final DeferredItem<BlockItem> UNSTABLE_CHORUS_PLANT_ITEM = ITEMS.registerSimpleBlockItem(UNSTABLE_CHORUS_PLANT);
    public static final DeferredItem<BlockItem> UNSTABLE_CHORUS_FLOWER_ITEM = ITEMS.registerSimpleBlockItem(UNSTABLE_CHORUS_FLOWER);
    public static final DeferredItem<io.github.rowena151.endoverhaul.item.UnstableChorusFruitItem> UNSTABLE_CHORUS_FRUIT = ITEMS.register("unstable_chorus_fruit",
            () -> new io.github.rowena151.endoverhaul.item.UnstableChorusFruitItem(new Item.Properties().rarity(Rarity.UNCOMMON)
                    .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).alwaysEdible().build()), false));
    /** What a bud charged by Chorus Crawlers gives ({@link io.github.rowena151.endoverhaul.chorus.ChargedChorus}). */
    public static final DeferredItem<io.github.rowena151.endoverhaul.item.StabilisedChorusFruitItem> CHARGED_STABILISED_CHORUS_FRUIT = ITEMS.register("charged_stabilised_chorus_fruit",
            () -> new io.github.rowena151.endoverhaul.item.StabilisedChorusFruitItem(new Item.Properties().rarity(Rarity.RARE)
                    .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).alwaysEdible().build()), true));
    public static final DeferredItem<io.github.rowena151.endoverhaul.item.UnstableChorusFruitItem> CHARGED_UNSTABLE_CHORUS_FRUIT = ITEMS.register("charged_unstable_chorus_fruit",
            () -> new io.github.rowena151.endoverhaul.item.UnstableChorusFruitItem(new Item.Properties().rarity(Rarity.RARE)
                    .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).alwaysEdible().build()), true));

    private static BlockBehaviour.Properties sproutProps(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).noCollission().instabreak().noOcclusion().replaceable().sound(SoundType.GRASS)
                .pushReaction(PushReaction.DESTROY);
    }

    public static final DeferredBlock<GroveSproutBlock> STABLE_GROVE_SPROUT = BLOCKS.register("stable_grove_sprout",
            () -> new GroveSproutBlock(sproutProps(MapColor.COLOR_LIGHT_BLUE), Block.box(3, 0, 3, 13, 10, 13), ModBloom.BREATHBLOOM_SOIL, () -> ChorusType.STABLE));
    public static final DeferredBlock<GroveSproutBlock> UNSTABLE_GROVE_SPROUT = BLOCKS.register("unstable_grove_sprout",
            () -> new GroveSproutBlock(sproutProps(MapColor.COLOR_MAGENTA), Block.box(3, 0, 3, 13, 10, 13), ModBloom.BREATHBLOOM_SOIL, () -> ChorusType.UNSTABLE));
    public static final DeferredItem<BlockItem> STABLE_GROVE_SPROUT_ITEM = tooltipItem(STABLE_GROVE_SPROUT);
    public static final DeferredItem<BlockItem> UNSTABLE_GROVE_SPROUT_ITEM = tooltipItem(UNSTABLE_GROVE_SPROUT);

    private static BlockBehaviour.Properties litterProps(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(0.1F).sound(ModSounds.CHORUS_LITTER).ignitedByLava()
                .pushReaction(PushReaction.DESTROY).noOcclusion();
    }

    public static final DeferredBlock<ChorusLitterBlock> STABLE_CHORUS_LITTER = BLOCKS.register("stable_chorus_litter",
            () -> new ChorusLitterBlock(litterProps(MapColor.COLOR_LIGHT_BLUE)));
    public static final DeferredBlock<ChorusLitterBlock> UNSTABLE_CHORUS_LITTER = BLOCKS.register("unstable_chorus_litter",
            () -> new ChorusLitterBlock(litterProps(MapColor.COLOR_MAGENTA)));
    public static final DeferredItem<BlockItem> STABLE_CHORUS_LITTER_ITEM = ITEMS.register("stable_chorus_litter",
            () -> new TooltipBlockItem(STABLE_CHORUS_LITTER.get(), new Item.Properties(), EndOverhaulConfig::litterBurnTicks));
    public static final DeferredItem<BlockItem> UNSTABLE_CHORUS_LITTER_ITEM = ITEMS.register("unstable_chorus_litter",
            () -> new TooltipBlockItem(UNSTABLE_CHORUS_LITTER.get(), new Item.Properties(), EndOverhaulConfig::litterBurnTicks));

    /** One type's litter palette: the packed block, its bricks, and the bricks' stairs, slab and wall. */
    public record LitterSet(DeferredBlock<Block> block, DeferredBlock<Block> bricks, DeferredBlock<StairBlock> stairs,
            DeferredBlock<SlabBlock> slab, DeferredBlock<WallBlock> wall) {
        public java.util.List<DeferredBlock<? extends Block>> all() {
            return java.util.List.of(block, bricks, stairs, slab, wall);
        }
    }

    private static LitterSet litterSet(String prefix, MapColor c) {
        DeferredBlock<Block> block = BLOCKS.register(prefix + "chorus_litter_block", () -> new io.github.rowena151.endoverhaul.block.TooltipBlock(
                BlockBehaviour.Properties.of().mapColor(c).strength(0.5F).sound(SoundType.MOSS).ignitedByLava()));
        java.util.function.Supplier<BlockBehaviour.Properties> brick = () -> BlockBehaviour.Properties.of().mapColor(c).strength(1.5F, 3.0F).sound(SoundType.MUD_BRICKS);
        DeferredBlock<Block> bricks = BLOCKS.register(prefix + "chorus_litter_bricks", () -> new io.github.rowena151.endoverhaul.block.TooltipBlock(brick.get()));
        DeferredBlock<StairBlock> stairs = BLOCKS.register(prefix + "chorus_litter_brick_stairs", () -> new StairBlock(bricks.get().defaultBlockState(), brick.get()));
        DeferredBlock<SlabBlock> slab = BLOCKS.register(prefix + "chorus_litter_brick_slab", () -> new SlabBlock(brick.get()));
        DeferredBlock<WallBlock> wall = BLOCKS.register(prefix + "chorus_litter_brick_wall", () -> new WallBlock(brick.get().forceSolidOn()));
        LitterSet set = new LitterSet(block, bricks, stairs, slab, wall);
        for (DeferredBlock<? extends Block> b : set.all()) tooltipItem(b);
        return set;
    }

    public static final LitterSet PLAIN_LITTER_SET = litterSet("", MapColor.COLOR_PURPLE);
    public static final LitterSet STABLE_LITTER_SET = litterSet("stable_", MapColor.COLOR_LIGHT_BLUE);
    public static final LitterSet UNSTABLE_LITTER_SET = litterSet("unstable_", MapColor.COLOR_MAGENTA);

    public static final DeferredBlock<PithJointBlock> PITH_JOINT = BLOCKS.register("pith_joint",
            () -> new PithJointBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).mapColor(MapColor.TERRACOTTA_WHITE).sound(ModSounds.PITH_JOINT).noOcclusion()));
    public static final DeferredItem<BlockItem> PITH_JOINT_ITEM = tooltipItem(PITH_JOINT);

    private static BlockBehaviour.Properties vineProps() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).noCollission().instabreak().noOcclusion().sound(ModSounds.DRIFTVINE)
                .pushReaction(PushReaction.DESTROY)
                .lightLevel(s -> s.getValue(Driftvine.BERRIES) ? EndOverhaulConfig.driftvineLight() : 0);
    }

    public static final DeferredBlock<DriftvineBlock> DRIFTVINE = BLOCKS.register("driftvine", () -> new DriftvineBlock(vineProps().randomTicks()));
    public static final DeferredBlock<DriftvinePlantBlock> DRIFTVINE_PLANT = BLOCKS.register("driftvine_plant", () -> new DriftvinePlantBlock(vineProps()));
    public static final DeferredItem<io.github.rowena151.endoverhaul.item.DriftberriesItem> DRIFTBERRIES = ITEMS.register("driftberries",
            () -> new io.github.rowena151.endoverhaul.item.DriftberriesItem(DRIFTVINE.get(), new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).build())));

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> UNSTABLE_CHORUS_FEATURE =
            FEATURES.register("unstable_chorus", UnstableChorusFeature::new);

    private static <B extends Block> DeferredItem<BlockItem> tooltipItem(DeferredBlock<B> block) {
        return ITEMS.register(block.getId().getPath(), () -> new TooltipBlockItem(block.get(), new Item.Properties()));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        EFFECTS.register(bus);
        NeoForge.EVENT_BUS.addListener(StabilisedChorusFlowerBlock::onCropGrow);
        NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.under.LanternHollowFeature::onCropGrow);
        NeoForge.EVENT_BUS.addListener(ChorusHarvest::onRightClick);
        NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.effect.UnstableEffect::onDamage);
        NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.effect.UnstableEffect::onKnockBack);
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(ModChorus::flammable));
    }

    private static void flammable() {
        net.minecraft.world.level.block.FireBlock fire = (net.minecraft.world.level.block.FireBlock) Blocks.FIRE;
        fire.setFlammable(STABLE_CHORUS_LITTER.get(), 60, 100);
        fire.setFlammable(UNSTABLE_CHORUS_LITTER.get(), 60, 100);
        for (LitterSet set : new LitterSet[] {PLAIN_LITTER_SET, STABLE_LITTER_SET, UNSTABLE_LITTER_SET}) fire.setFlammable(set.block().get(), 30, 60);
        fire.setFlammable(DRIFTVINE.get(), 15, 60);
        fire.setFlammable(DRIFTVINE_PLANT.get(), 15, 60);
        fire.setFlammable(PITH_JOINT.get(), 5, 5);
    }
}
