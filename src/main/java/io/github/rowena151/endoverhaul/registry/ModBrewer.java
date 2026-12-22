package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.ClumpBottlingRecipe;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.PotionClumpItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The End Brewer (bestiary sphere 2): the creature, its cage, its potion clump and the clump-bottling recipe. */
public final class ModBrewer {
    private ModBrewer() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<EndBrewer>> END_BREWER = ENTITIES.register("end_brewer",
            () -> EntityType.Builder.of(EndBrewer::new, MobCategory.CREATURE).sized(0.8F, 1.1F).eyeHeight(0.8F).clientTrackingRange(8).build("end_brewer"));

    /** The Ingestor: the Brewer's Sphere 3 form, grown huge on dragon's breath. */
    public static final DeferredHolder<EntityType<?>, EntityType<io.github.rowena151.endoverhaul.brewer.Ingestor>> INGESTOR = ENTITIES.register("ingestor",
            () -> EntityType.Builder.of(io.github.rowena151.endoverhaul.brewer.Ingestor::new, MobCategory.CREATURE).sized(2.5F, 3.4F).eyeHeight(2.4F)
                    .clientTrackingRange(10).build("ingestor"));
    public static final DeferredItem<DeferredSpawnEggItem> INGESTOR_SPAWN_EGG = ITEMS.register("ingestor_spawn_egg",
            () -> new DeferredSpawnEggItem(INGESTOR, 0x5A2E8C, 0x9FD8FF, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.ingestor_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);
    /** A caged Brewer's cage: where an End City's brewing stand stood. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.rowena151.endoverhaul.brewer.BrewerCageBlock> BREWER_CAGE = BLOCKS.register("brewer_cage",
            () -> new io.github.rowena151.endoverhaul.brewer.BrewerCageBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA).requiresCorrectToolForDrops().strength(3.0F, 6.0F)
                    .sound(io.github.rowena151.endoverhaul.registry.ModSounds.BREWER_CAGE).noOcclusion()));
    /** The cage as an item (T17): empty, it catches a calm Brewer; holding one, it places the cage with the Brewer in it. */
    public static final DeferredItem<io.github.rowena151.endoverhaul.brewer.BrewerCageItem> BREWER_CAGE_ITEM = ITEMS.register("brewer_cage",
            () -> new io.github.rowena151.endoverhaul.brewer.BrewerCageItem(BREWER_CAGE.get(), new Item.Properties().stacksTo(16)));

    /** A cauldron an Ingestor poured its culture into (Rowen 2026-12-22); no item: it breaks as a cauldron. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.rowena151.endoverhaul.brewer.CultureCauldronBlock> CULTURE_CAULDRON = BLOCKS.register("culture_cauldron",
            () -> new io.github.rowena151.endoverhaul.brewer.CultureCauldronBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.CAULDRON)));
    /** A Breathbloom an Ingestor poured its culture into; no item: it breaks as a Breathbloom. */
    public static final net.neoforged.neoforge.registries.DeferredBlock<io.github.rowena151.endoverhaul.brewer.CultureBloomBlock> CULTURE_BLOOM = BLOCKS.register("culture_bloom",
            () -> new io.github.rowena151.endoverhaul.brewer.CultureBloomBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE).noCollission().instabreak().noOcclusion()
                    .sound(net.minecraft.world.level.block.SoundType.SPORE_BLOSSOM).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
                    .lightLevel(s -> io.github.rowena151.endoverhaul.config.EndOverhaulConfig.bloomLight())));
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, EndOverhaul.MODID);
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<io.github.rowena151.endoverhaul.brewer.CultureCauldronBlockEntity>> CULTURE_CAULDRON_BE =
            BLOCK_ENTITIES.register("culture_cauldron", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(
                    io.github.rowena151.endoverhaul.brewer.CultureCauldronBlockEntity::new, CULTURE_CAULDRON.get(), CULTURE_BLOOM.get()).build(null));

    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(EndOverhaul.MODID);
    /** The ingredient a bottled culture is the liquid form of. */
    public static final DeferredHolder<net.minecraft.core.component.DataComponentType<?>, net.minecraft.core.component.DataComponentType<net.minecraft.core.Holder<Item>>> CULTURE =
            COMPONENTS.registerComponentType("culture", b -> b.persistent(net.minecraft.core.registries.BuiltInRegistries.ITEM.holderByNameCodec())
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.holderRegistry(Registries.ITEM)));
    /** On a Potion Clump brewed with gunpowder: it is thrown, and works as a splash potion does. */
    public static final DeferredHolder<net.minecraft.core.component.DataComponentType<?>, net.minecraft.core.component.DataComponentType<net.minecraft.util.Unit>> SPLASH =
            COMPONENTS.registerComponentType("splash", b -> b.persistent(com.mojang.serialization.Codec.unit(net.minecraft.util.Unit.INSTANCE))
                    .networkSynchronized(net.minecraft.network.codec.StreamCodec.unit(net.minecraft.util.Unit.INSTANCE)));
    /** A brewing ingredient in liquid form: it brews as the real one. */
    public static final DeferredItem<io.github.rowena151.endoverhaul.brewer.BottledCultureItem> BOTTLED_CULTURE = ITEMS.register("bottled_culture",
            () -> new io.github.rowena151.endoverhaul.brewer.BottledCultureItem(new Item.Properties().stacksTo(16).craftRemainder(net.minecraft.world.item.Items.GLASS_BOTTLE)));

    public static final DeferredItem<PotionClumpItem> POTION_CLUMP = ITEMS.register("potion_clump", () -> new PotionClumpItem(new Item.Properties()));
    /** What a wild Brewer may be carrying: the potions it grew from. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.alchemy.Potion> WILD_BREWS = net.minecraft.tags.TagKey.create(Registries.POTION, EndOverhaul.id("wild_brews"));
    /** What makes a Brewer bud: small mushrooms, which ferment in it. */
    public static final net.minecraft.tags.TagKey<Item> BUD_FOOD = net.minecraft.tags.TagKey.create(Registries.ITEM, EndOverhaul.id("brewer_bud_food"));
    public static final DeferredItem<DeferredSpawnEggItem> END_BREWER_SPAWN_EGG = ITEMS.register("end_brewer_spawn_egg",
            () -> new DeferredSpawnEggItem(END_BREWER, 0x9FD8FF, 0x4B2A5E, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.endoverhaul.end_brewer_spawn_egg").withStyle(ChatFormatting.GRAY));
                }
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ClumpBottlingRecipe>> CLUMP_BOTTLING = SERIALIZERS.register("clump_bottling",
            () -> new SimpleCraftingRecipeSerializer<>(ClumpBottlingRecipe::new));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ENTITIES.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        COMPONENTS.register(bus);
        SERIALIZERS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(END_BREWER.get(), EndBrewer.createAttributes().build());
            e.put(INGESTOR.get(), io.github.rowena151.endoverhaul.brewer.Ingestor.createAttributes().build());
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.brewer.IngestorSpawner::onLevelTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.brewer.GroveBrewerSpawner::onLevelTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent e) -> {
            e.getBuilder().addRecipe(ClumpBottlingRecipe.CONTAINER);
            e.getBuilder().addRecipe(io.github.rowena151.endoverhaul.brewer.Cultures.STAND);
        });
    }
}
