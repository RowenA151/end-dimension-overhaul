package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.loot.ClusterChartFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModLoot {
    private ModLoot() {}

    public static final DeferredRegister<LootItemFunctionType<?>> FUNCTIONS = DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, EndOverhaul.MODID);
    public static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<ClusterChartFunction>> CLUSTER_CHART =
            FUNCTIONS.register("cluster_chart", () -> new LootItemFunctionType<>(ClusterChartFunction.CODEC));

    public static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<io.github.rowena151.endoverhaul.loot.VoidEnchantmentFunction>> VOID_ENCHANTMENT =
            FUNCTIONS.register("void_enchantment", () -> new LootItemFunctionType<>(io.github.rowena151.endoverhaul.loot.VoidEnchantmentFunction.CODEC));
    public static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<io.github.rowena151.endoverhaul.loot.BindKeyFunction>> BIND_KEY =
            FUNCTIONS.register("bind_key", () -> new LootItemFunctionType<>(io.github.rowena151.endoverhaul.loot.BindKeyFunction.CODEC));
    /** The Threshold builders' survey books (structure audit ticket D). */
    public static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<io.github.rowena151.endoverhaul.loot.ThresholdLoreFunction>> THRESHOLD_LORE =
            FUNCTIONS.register("threshold_lore", () -> new LootItemFunctionType<>(io.github.rowena151.endoverhaul.loot.ThresholdLoreFunction.CODEC));

    public static final DeferredRegister<net.minecraft.world.level.storage.loot.predicates.LootItemConditionType> CONDITIONS =
            DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, EndOverhaul.MODID);
    public static final DeferredHolder<net.minecraft.world.level.storage.loot.predicates.LootItemConditionType,
            net.minecraft.world.level.storage.loot.predicates.LootItemConditionType> FIRST_VAULT_OPENER = CONDITIONS.register("first_vault_opener",
                    () -> new net.minecraft.world.level.storage.loot.predicates.LootItemConditionType(
                            io.github.rowena151.endoverhaul.loot.FirstVaultOpenerCondition.CODEC));

    public static final DeferredHolder<net.minecraft.world.level.storage.loot.predicates.LootItemConditionType,
            net.minecraft.world.level.storage.loot.predicates.LootItemConditionType> KEEPER_FIGHTER = CONDITIONS.register("keeper_fighter",
                    () -> new net.minecraft.world.level.storage.loot.predicates.LootItemConditionType(
                            io.github.rowena151.endoverhaul.loot.KeeperFighterCondition.CODEC));
    public static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<io.github.rowena151.endoverhaul.loot.KeeperSurveyFunction>> KEEPER_SURVEY =
            FUNCTIONS.register("keeper_survey", () -> new LootItemFunctionType<>(io.github.rowena151.endoverhaul.loot.KeeperSurveyFunction.CODEC));

    public static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<io.github.rowena151.endoverhaul.loot.StarChartFunction>> STAR_CHART =
            FUNCTIONS.register("star_chart", () -> new LootItemFunctionType<>(io.github.rowena151.endoverhaul.loot.StarChartFunction.CODEC));

    public static void register(IEventBus bus) {
        FUNCTIONS.register(bus);
        CONDITIONS.register(bus);
    }
}
