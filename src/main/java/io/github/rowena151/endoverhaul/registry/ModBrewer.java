package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.ClumpBottlingRecipe;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.PotionClumpItem;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The End Brewer (bestiary sphere 1): the creature, its potion clump, Brewer Residue and the clump-bottling recipe. */
public final class ModBrewer {
    private ModBrewer() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EndOverhaul.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<EndBrewer>> END_BREWER = ENTITIES.register("end_brewer",
            () -> EntityType.Builder.of(EndBrewer::new, MobCategory.CREATURE).sized(0.8F, 1.1F).eyeHeight(0.8F).clientTrackingRange(8).build("end_brewer"));

    public static final DeferredItem<PotionClumpItem> POTION_CLUMP = ITEMS.register("potion_clump", () -> new PotionClumpItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> BREWER_RESIDUE = ITEMS.register("brewer_residue", () -> new TooltipItem(new Item.Properties()));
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
        ENTITIES.register(bus);
        ITEMS.register(bus);
        SERIALIZERS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(END_BREWER.get(), EndBrewer.createAttributes().build()));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(END_BREWER_SPAWN_EGG.get());
            else if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) e.accept(BREWER_RESIDUE.get());
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent e) ->
                e.getBuilder().addRecipe(ClumpBottlingRecipe.CONTAINER));
    }
}
