package io.github.rowena151.endoverhaul.compat;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.EndOverhaul;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * End City chests are the mod's own vaults since step 27a, so loot other mods add to vanilla's End City treasure would
 * never reach players. This modifier (on the city vault tables only) rolls the vanilla table once, with other mods'
 * additions and modifiers, and keeps only what isn't vanilla's own.
 */
public class ModdedCityLoot extends LootModifier {
    public static final MapCodec<ModdedCityLoot> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).apply(i, ModdedCityLoot::new));

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, EndOverhaul.MODID);
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<ModdedCityLoot>> TYPE =
            SERIALIZERS.register("modded_city_loot", () -> CODEC);

    public static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
    }

    public ModdedCityLoot(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
        if (!ctx.hasParam(LootContextParams.ORIGIN)) return loot;
        LootTable treasure = ctx.getLevel().getServer().reloadableRegistries().getLootTable(BuiltInLootTables.END_CITY_TREASURE);
        var params = new LootParams.Builder(ctx.getLevel()).withParameter(LootContextParams.ORIGIN, ctx.getParam(LootContextParams.ORIGIN))
                .withOptionalParameter(LootContextParams.THIS_ENTITY, ctx.getParamOrNull(LootContextParams.THIS_ENTITY)).withLuck(ctx.getLuck())
                .create(LootContextParamSets.CHEST);
        // Only other mods' items, and none the vault roll already gave (a modifier for every chest runs on both rolls).
        java.util.Set<net.minecraft.world.item.Item> had = new java.util.HashSet<>();
        for (ItemStack s : loot) had.add(s.getItem());
        for (ItemStack s : treasure.getRandomItems(params))
            if (!BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("minecraft") && !had.contains(s.getItem())) loot.add(s);
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
