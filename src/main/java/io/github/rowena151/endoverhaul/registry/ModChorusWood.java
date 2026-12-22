package io.github.rowena151.endoverhaul.registry;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChorusFrondsBlock;
import io.github.rowena151.endoverhaul.chorus.ChorusLitterBlock;
import io.github.rowena151.endoverhaul.chorus.ChorusLitterFeature;
import io.github.rowena151.endoverhaul.chorus.ChorusLitterLoot;
import io.github.rowena151.endoverhaul.chorus.ChorusPithBlock;
import io.github.rowena151.endoverhaul.chorus.ChorusTreeFeature;
import io.github.rowena151.endoverhaul.chorus.PithLimbBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Chorus wood (placed features): Chorus Pith from the large amethyst-cored chorus trees and its wood set, Chorus Litter
 * and the Chorus Bale, the tree and litter world-gen features, and the loot modifier that drops litter from chorus.
 * No sign or hanging sign: editing one opens a screen.
 */
public final class ModChorusWood {
    private ModChorusWood() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, EndOverhaul.MODID);

    /** Hand-opened doors like oak's, with bamboo's hollow knock: chorus pith is light and hollow-hearted (docs/16). */
    public static final BlockSetType CHORUS_SET = BlockSetType.register(new BlockSetType("endoverhaul:chorus", true, true, true,
            BlockSetType.PressurePlateSensitivity.EVERYTHING, SoundType.BAMBOO_WOOD,
            net.minecraft.sounds.SoundEvents.BAMBOO_WOOD_DOOR_CLOSE, net.minecraft.sounds.SoundEvents.BAMBOO_WOOD_DOOR_OPEN,
            net.minecraft.sounds.SoundEvents.BAMBOO_WOOD_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundEvents.BAMBOO_WOOD_TRAPDOOR_OPEN,
            net.minecraft.sounds.SoundEvents.BAMBOO_WOOD_PRESSURE_PLATE_CLICK_OFF, net.minecraft.sounds.SoundEvents.BAMBOO_WOOD_PRESSURE_PLATE_CLICK_ON,
            net.minecraft.sounds.SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_OFF, net.minecraft.sounds.SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON));
    public static final WoodType CHORUS_WOOD_TYPE = new WoodType("endoverhaul:chorus", CHORUS_SET, SoundType.BAMBOO_WOOD,
            SoundType.BAMBOO_WOOD_HANGING_SIGN, net.minecraft.sounds.SoundEvents.BAMBOO_WOOD_FENCE_GATE_CLOSE,
            net.minecraft.sounds.SoundEvents.BAMBOO_WOOD_FENCE_GATE_OPEN);

    private static BlockBehaviour.Properties like(Block vanilla, MapColor color) {
        return BlockBehaviour.Properties.ofFullCopy(vanilla).mapColor(color).sound(SoundType.BAMBOO_WOOD);
    }

    public static final DeferredBlock<ChorusPithBlock> STRIPPED_CHORUS_PITH = BLOCKS.register("stripped_chorus_pith",
            () -> new ChorusPithBlock(null, like(Blocks.STRIPPED_OAK_LOG, MapColor.TERRACOTTA_WHITE)));
    public static final DeferredBlock<ChorusPithBlock> CHORUS_PITH = BLOCKS.register("chorus_pith",
            () -> new ChorusPithBlock(STRIPPED_CHORUS_PITH, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).sound(SoundType.BAMBOO_WOOD)
                    .mapColor(s -> s.getValue(RotatedPillarBlock.AXIS) == net.minecraft.core.Direction.Axis.Y ? MapColor.TERRACOTTA_WHITE : MapColor.COLOR_PURPLE)));
    public static final DeferredBlock<ChorusPithBlock> CHORUS_WOOD = BLOCKS.register("chorus_wood",
            () -> new ChorusPithBlock(null, like(Blocks.OAK_WOOD, MapColor.COLOR_PURPLE)));
    public static final DeferredBlock<Block> CHORUS_PLANKS = BLOCKS.register("chorus_planks",
            () -> new Block(like(Blocks.OAK_PLANKS, MapColor.TERRACOTTA_PURPLE)));
    public static final DeferredBlock<StairBlock> CHORUS_STAIRS = BLOCKS.register("chorus_stairs",
            () -> new StairBlock(CHORUS_PLANKS.get().defaultBlockState(), like(Blocks.OAK_STAIRS, MapColor.TERRACOTTA_PURPLE)));
    public static final DeferredBlock<SlabBlock> CHORUS_SLAB = BLOCKS.register("chorus_slab",
            () -> new SlabBlock(like(Blocks.OAK_SLAB, MapColor.TERRACOTTA_PURPLE)));
    public static final DeferredBlock<FenceBlock> CHORUS_FENCE = BLOCKS.register("chorus_fence",
            () -> new FenceBlock(like(Blocks.OAK_FENCE, MapColor.TERRACOTTA_PURPLE)));
    public static final DeferredBlock<FenceGateBlock> CHORUS_FENCE_GATE = BLOCKS.register("chorus_fence_gate",
            () -> new FenceGateBlock(CHORUS_WOOD_TYPE, like(Blocks.OAK_FENCE_GATE, MapColor.TERRACOTTA_PURPLE)));
    public static final DeferredBlock<LadderBlock> CHORUS_LADDER = BLOCKS.register("chorus_ladder",
            () -> new LadderBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LADDER)));
    public static final DeferredBlock<DoorBlock> CHORUS_DOOR = BLOCKS.register("chorus_door",
            () -> new DoorBlock(CHORUS_SET, like(Blocks.OAK_DOOR, MapColor.TERRACOTTA_PURPLE)));
    public static final DeferredBlock<TrapDoorBlock> CHORUS_TRAPDOOR = BLOCKS.register("chorus_trapdoor",
            () -> new TrapDoorBlock(CHORUS_SET, like(Blocks.OAK_TRAPDOOR, MapColor.TERRACOTTA_PURPLE)));
    public static final DeferredBlock<ButtonBlock> CHORUS_BUTTON = BLOCKS.register("chorus_button",
            () -> new ButtonBlock(CHORUS_SET, 30, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_BUTTON).sound(SoundType.BAMBOO_WOOD)));
    public static final DeferredBlock<PressurePlateBlock> CHORUS_PRESSURE_PLATE = BLOCKS.register("chorus_pressure_plate",
            () -> new PressurePlateBlock(CHORUS_SET, like(Blocks.OAK_PRESSURE_PLATE, MapColor.TERRACOTTA_PURPLE)));
    public static final DeferredBlock<ChorusLitterBlock> CHORUS_LITTER = BLOCKS.register("chorus_litter",
            () -> new ChorusLitterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.1F).sound(ModSounds.CHORUS_LITTER)
                    .ignitedByLava().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
                    // Cutout texture: without this the block under the litter has its top face culled and you see through the ground.
                    .noOcclusion()));
    public static final DeferredBlock<RotatedPillarBlock> CHORUS_BALE = BLOCKS.register("chorus_bale",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.0F).sound(SoundType.GRASS)
                    .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BANJO).ignitedByLava()));

    /** A pith tree's crown: leaves that never decay, in the tree's chorus type. */
    public static final DeferredBlock<ChorusFrondsBlock> CHORUS_FRONDS = BLOCKS.register("chorus_fronds",
            () -> new ChorusFrondsBlock(BlockBehaviour.Properties.of().mapColor(s -> switch (s.getValue(ChorusFrondsBlock.TYPE)) {
                case PLAIN -> MapColor.COLOR_PURPLE;
                case STABLE -> MapColor.COLOR_LIGHT_BLUE;
                case UNSTABLE -> MapColor.COLOR_MAGENTA;
            }).strength(0.2F).sound(SoundType.AZALEA_LEAVES).noOcclusion().ignitedByLava().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
                    .isValidSpawn((s, level, pos, type) -> false).isSuffocating((s, level, pos) -> false).isViewBlocking((s, level, pos) -> false)
                    .isRedstoneConductor((s, level, pos) -> false)));
    /** A pith tree's thin branch, which joins on every side. */
    public static final DeferredBlock<PithLimbBlock> PITH_LIMB = BLOCKS.register("pith_limb",
            () -> new PithLimbBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).mapColor(MapColor.TERRACOTTA_WHITE).sound(SoundType.BAMBOO_WOOD).noOcclusion()));

    private static DeferredItem<BlockItem> item(DeferredBlock<? extends Block> block) {
        return ITEMS.register(block.getId().getPath(), () -> new TooltipBlockItem(block.get(), new Item.Properties()));
    }

    public static final DeferredItem<BlockItem> CHORUS_PITH_ITEM = item(CHORUS_PITH);
    public static final DeferredItem<BlockItem> STRIPPED_CHORUS_PITH_ITEM = item(STRIPPED_CHORUS_PITH);
    public static final DeferredItem<BlockItem> CHORUS_WOOD_ITEM = item(CHORUS_WOOD);
    public static final DeferredItem<BlockItem> CHORUS_PLANKS_ITEM = item(CHORUS_PLANKS);
    public static final DeferredItem<BlockItem> CHORUS_STAIRS_ITEM = item(CHORUS_STAIRS);
    public static final DeferredItem<BlockItem> CHORUS_SLAB_ITEM = item(CHORUS_SLAB);
    public static final DeferredItem<BlockItem> CHORUS_FENCE_ITEM = item(CHORUS_FENCE);
    public static final DeferredItem<BlockItem> CHORUS_FENCE_GATE_ITEM = item(CHORUS_FENCE_GATE);
    public static final DeferredItem<BlockItem> CHORUS_LADDER_ITEM = item(CHORUS_LADDER);
    public static final DeferredItem<BlockItem> CHORUS_DOOR_ITEM = ITEMS.register("chorus_door",
            () -> new TooltipBlockItem.Door(CHORUS_DOOR.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> CHORUS_TRAPDOOR_ITEM = item(CHORUS_TRAPDOOR);
    public static final DeferredItem<BlockItem> CHORUS_BUTTON_ITEM = item(CHORUS_BUTTON);
    public static final DeferredItem<BlockItem> CHORUS_PRESSURE_PLATE_ITEM = item(CHORUS_PRESSURE_PLATE);
    public static final DeferredItem<BlockItem> CHORUS_LITTER_ITEM = ITEMS.register("chorus_litter",
            () -> new TooltipBlockItem(CHORUS_LITTER.get(), new Item.Properties(), EndOverhaulConfig::litterBurnTicks));
    public static final DeferredItem<BlockItem> CHORUS_BALE_ITEM = item(CHORUS_BALE);

    public static final DeferredItem<BlockItem> CHORUS_FRONDS_ITEM = item(CHORUS_FRONDS);
    public static final DeferredItem<BlockItem> PITH_LIMB_ITEM = item(PITH_LIMB);

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CHORUS_TREE_FEATURE = FEATURES.register("chorus_tree", ChorusTreeFeature::new);
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CHORUS_LITTER_FEATURE = FEATURES.register("chorus_litter", ChorusLitterFeature::new);
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<ChorusLitterLoot>> CHORUS_LITTER_LOOT =
            LOOT_MODIFIERS.register("chorus_litter", () -> ChorusLitterLoot.CODEC);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        LOOT_MODIFIERS.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(ModChorusWood::flammable));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ModChorusWood::poppedChorusFuel);
    }

    /** Popped Chorus Fruit burns like a stick (audit 2026-12-17; config {@code chorusWood.poppedChorusBurnTicks}). */
    private static void poppedChorusFuel(net.neoforged.neoforge.event.furnace.FurnaceFuelBurnTimeEvent e) {
        int ticks = EndOverhaulConfig.poppedChorusBurnTicks();
        if (ticks > 0 && e.getItemStack().is(net.minecraft.world.item.Items.POPPED_CHORUS_FRUIT)) e.setBurnTime(ticks);
    }

    /** Burns like its vanilla counterparts: logs slowly, planks and their shapes faster, litter and bales like grass and hay. */
    private static void flammable() {
        FireBlock fire = (FireBlock) Blocks.FIRE;
        for (Block b : new Block[] {CHORUS_PITH.get(), STRIPPED_CHORUS_PITH.get(), CHORUS_WOOD.get(), PITH_LIMB.get()}) fire.setFlammable(b, 5, 5);
        fire.setFlammable(CHORUS_FRONDS.get(), 30, 60);
        for (Block b : new Block[] {CHORUS_PLANKS.get(), CHORUS_STAIRS.get(), CHORUS_SLAB.get(), CHORUS_FENCE.get(), CHORUS_FENCE_GATE.get()})
            fire.setFlammable(b, 5, 20);
        fire.setFlammable(CHORUS_LITTER.get(), 60, 100);
        fire.setFlammable(CHORUS_BALE.get(), 60, 20);
    }
}
