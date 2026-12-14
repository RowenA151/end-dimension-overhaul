package io.github.rowena151.endoverhaul.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.enchant.VoidEnchanting;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModLoot;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Sets which enchantment a Void Enchantment raises: the one given, or a random one from the allow-list. */
public class VoidEnchantmentFunction extends LootItemConditionalFunction {
    public static final MapCodec<VoidEnchantmentFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i)
            .and(Enchantment.CODEC.optionalFieldOf("enchantment").forGetter(f -> f.enchantment))
            .apply(i, VoidEnchantmentFunction::new));

    private final Optional<Holder<Enchantment>> enchantment;

    public VoidEnchantmentFunction(List<LootItemCondition> conditions, Optional<Holder<Enchantment>> enchantment) {
        super(conditions);
        this.enchantment = enchantment;
    }

    @Override
    public LootItemFunctionType<VoidEnchantmentFunction> getType() {
        return ModLoot.VOID_ENCHANTMENT.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext ctx) {
        Optional<Holder<Enchantment>> e = enchantment.or(() -> ctx.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getTag(VoidEnchanting.ALLOWED).flatMap(t -> t.getRandomElement(ctx.getRandom())));
        e.ifPresent(h -> stack.set(ModEnchanting.VOID_ENCHANTMENT.get(), h));
        return stack;
    }
}
