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

/**
 * Replaces the stack with one of the Threshold builders' survey books ({@link ThresholdLore}): the given {@code volume}
 * (1-based) if set, else one picked by the loot roll.
 */
public class ThresholdLoreFunction extends LootItemConditionalFunction {
    public static final MapCodec<ThresholdLoreFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i)
            .and(com.mojang.serialization.Codec.INT.optionalFieldOf("volume").forGetter(f -> f.volume))
            .apply(i, ThresholdLoreFunction::new));

    private final java.util.Optional<Integer> volume;

    public ThresholdLoreFunction(List<LootItemCondition> conditions) {
        this(conditions, java.util.Optional.empty());
    }

    public ThresholdLoreFunction(List<LootItemCondition> conditions, java.util.Optional<Integer> volume) {
        super(conditions);
        this.volume = volume;
    }

    @Override
    public LootItemFunctionType<ThresholdLoreFunction> getType() {
        return ModLoot.THRESHOLD_LORE.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext ctx) {
        int n = volume.map(v -> Math.floorMod(v - 1, ThresholdLore.volumes())).orElseGet(() -> ctx.getRandom().nextInt(ThresholdLore.volumes()));
        return ThresholdLore.book(n);
    }
}
