package io.github.rowena151.endoverhaul.mite;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * An Endermite a player kills now and then gives back an Ender Pearl (the residue of travel, returned): a chance from
 * config ({@code endermites.pearlChance}). Applied, by its conditions, to {@code minecraft:entities/endermite} when
 * killed by a player, on top of the table's rare Eye of Ender.
 */
public class EndermitePearlLoot extends LootModifier {
    public static final MapCodec<EndermitePearlLoot> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).apply(i, EndermitePearlLoot::new));

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, EndOverhaul.MODID);
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<EndermitePearlLoot>> TYPE =
            SERIALIZERS.register("endermite_pearl", () -> CODEC);

    public static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
    }

    public EndermitePearlLoot(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
        if (ctx.getRandom().nextDouble() < EndOverhaulConfig.mitePearlChance()) loot.add(new ItemStack(Items.ENDER_PEARL));
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
