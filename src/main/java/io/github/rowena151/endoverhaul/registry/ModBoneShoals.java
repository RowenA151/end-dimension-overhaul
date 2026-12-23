package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.BoneBreath;
import io.github.rowena151.endoverhaul.boneshoals.BonePlumeBlock;
import io.github.rowena151.endoverhaul.boneshoals.BoneShoals;
import io.github.rowena151.endoverhaul.boneshoals.DragonMarrow;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.boneshoals.KnuckleboneSpawner;
import io.github.rowena151.endoverhaul.boneshoals.BreathBoneBlock;
import io.github.rowena151.endoverhaul.boneshoals.BreathBones;
import io.github.rowena151.endoverhaul.boneshoals.MarrowBoneBlock;
import io.github.rowena151.endoverhaul.item.TooltipBlockItem;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Bone Shoals (docs/21): a fallen dragon's marrow, the plumes that live in its bones, and the breath still in them. */
public final class ModBoneShoals {
    private ModBoneShoals() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);

    public static final DeferredBlock<MarrowBoneBlock> MARROW_BONE = BLOCKS.register("marrow_bone",
            () -> new MarrowBoneBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BONE_BLOCK).lightLevel(MarrowBoneBlock::light).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK))); // moved while lit, it would stay lit
    public static final DeferredItem<BlockItem> MARROW_BONE_ITEM = ITEMS.register("marrow_bone", () -> new TooltipBlockItem(MARROW_BONE.get(), new Item.Properties()));
    public static final DeferredBlock<BreathBoneBlock> BREATH_BONE = BLOCKS.register("breath_bone",
            () -> new BreathBoneBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BONE_BLOCK).lightLevel(BreathBoneBlock::light).pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> BREATH_BONE_ITEM = ITEMS.register("breath_bone", () -> new TooltipBlockItem(BREATH_BONE.get(), new Item.Properties()));
    public static final DeferredBlock<BonePlumeBlock> BONE_PLUME = BLOCKS.register("bone_plume",
            () -> new BonePlumeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).noCollission().instabreak().noOcclusion()
                    .lightLevel(BonePlumeBlock::light).pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> BONE_PLUME_ITEM = ITEMS.register("bone_plume", () -> new TooltipBlockItem(BONE_PLUME.get(), new Item.Properties()));
    public static final DeferredItem<TooltipItem> DRAGON_MARROW = ITEMS.register("dragon_marrow", () -> new TooltipItem(new Item.Properties()));

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<Knucklebone>> KNUCKLEBONE = ENTITIES.register("knucklebone",
            () -> EntityType.Builder.of(Knucklebone::new, MobCategory.CREATURE).sized(0.8F, 0.75F).eyeHeight(0.5F).clientTrackingRange(8).build("knucklebone"));
    public static final DeferredItem<DeferredSpawnEggItem> KNUCKLEBONE_SPAWN_EGG = ITEMS.register("knucklebone_spawn_egg",
            () -> new DeferredSpawnEggItem(KNUCKLEBONE, 0xE1DCC6, 0x3A4152, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.knucklebone_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, EndOverhaul.MODID);
    public static final DeferredHolder<Feature<?>, BoneShoals.Dust> DUST = FEATURES.register("dragonfall_dust", BoneShoals.Dust::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        ENTITIES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(KNUCKLEBONE.get(), Knucklebone.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener(KnuckleboneSpawner::onLevelTick);
        io.github.rowena151.endoverhaul.boneshoals.SkyCrabs.register();
        NeoForge.EVENT_BUS.addListener(BonePlumeBlock::onLevelTick);
        NeoForge.EVENT_BUS.addListener(BoneBreath::onLevelTick);
        NeoForge.EVENT_BUS.addListener(BoneBreath::onStopped);
        NeoForge.EVENT_BUS.addListener(BreathBones::onLevelTick);
        NeoForge.EVENT_BUS.addListener(BreathBones::onStopped);
        NeoForge.EVENT_BUS.addListener(DragonMarrow::onUse);
    }
}
