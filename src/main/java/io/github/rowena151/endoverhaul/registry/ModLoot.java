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

    public static void register(IEventBus bus) {
        FUNCTIONS.register(bus);
    }
}
