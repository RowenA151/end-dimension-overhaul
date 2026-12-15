package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragonwing.DragonwingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Dragonwing Elytra's recipe (the item itself is in ModItems). */
public final class ModDragonwing {
    private ModDragonwing() {}

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, EndOverhaul.MODID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<DragonwingRecipe>> RECIPE = SERIALIZERS.register("dragonwing_elytra",
            () -> new SimpleCraftingRecipeSerializer<>(DragonwingRecipe::new));

    public static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
    }
}
