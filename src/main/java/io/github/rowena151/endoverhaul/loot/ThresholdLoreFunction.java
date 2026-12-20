package io.github.rowena151.endoverhaul.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.registry.ModLoot;
import io.github.rowena151.endoverhaul.structure.ThresholdLore;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Replaces the stack with one of the Threshold builders' survey books, picked by the loot roll ({@link ThresholdLore}). */
public class ThresholdLoreFunction extends LootItemConditionalFunction {
    public static final MapCodec<ThresholdLoreFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, ThresholdLoreFunction::new));

    public ThresholdLoreFunction(List<LootItemCondition> conditions) {
        super(conditions);
    }

    @Override
    public LootItemFunctionType<ThresholdLoreFunction> getType() {
        return ModLoot.THRESHOLD_LORE.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext ctx) {
        return ThresholdLore.book(ctx.getRandom().nextInt(ThresholdLore.volumes()));
    }
}
