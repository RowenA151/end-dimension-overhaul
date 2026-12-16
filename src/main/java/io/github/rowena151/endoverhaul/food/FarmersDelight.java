package io.github.rowena151.endoverhaul.food;

import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.neoforged.fml.ModList;

/**
 * Farmer's Delight's food effects by id only, so the End's dishes carry Comfort and Nourishment when it is installed
 * and nothing of it when it is not. No Farmer's Delight class is ever loaded: its effects are looked up in the registry
 * when the food is eaten.
 */
public final class FarmersDelight {
    private FarmersDelight() {}

    public static final String MODID = "farmersdelight";
    public static final ResourceKey<MobEffect> COMFORT = key("comfort");
    public static final ResourceKey<MobEffect> NOURISHMENT = key("nourishment");

    private static ResourceKey<MobEffect> key(String path) {
        return ResourceKey.create(Registries.MOB_EFFECT, ResourceLocation.fromNamespaceAndPath(MODID, path));
    }

    public static boolean loaded() {
        ModList list = ModList.get();
        return list != null && list.isLoaded(MODID);
    }

    /** Adds {@code effect} for {@code ticks} (read when eaten) to a food, only when Farmer's Delight is installed. */
    public static FoodProperties.Builder effect(FoodProperties.Builder food, ResourceKey<MobEffect> effect, IntSupplier ticks) {
        if (!loaded()) return food;
        Supplier<MobEffectInstance> s = () -> new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.getHolderOrThrow(effect), ticks.getAsInt());
        return food.effect(s, 1.0F);
    }
}
