package io.github.rowena151.endoverhaul.chorus;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Broken chorus plant blocks drop Chorus Litter (vanilla chorus never random-ticks, so the break is the hook): a chance
 * from config, higher inside an active domain. A chorus farm is also a litter farm. Applied, by its conditions, to the
 * chorus plant loot tables (vanilla's, Stabilised and Unstable Chorus's), each type's own litter.
 */
public class ChorusLitterLoot extends LootModifier {
    public static final MapCodec<ChorusLitterLoot> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).apply(i, ChorusLitterLoot::new));

    public ChorusLitterLoot(LootItemCondition[] conditions) {
        super(conditions);
    }

    /** The drop chance at a spot: higher inside an active domain. */
    public static double chance(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
        return Domains.isActive(level, at.x, at.z) ? EndOverhaulConfig.litterDropChanceDomain() : EndOverhaulConfig.litterDropChance();
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
        if (!ctx.hasParam(LootContextParams.ORIGIN)) return loot;
        if (ctx.getRandom().nextDouble() < chance(ctx.getLevel(), ctx.getParam(LootContextParams.ORIGIN))) {
            // Each type drops its own litter.
            ChorusType type = ctx.hasParam(LootContextParams.BLOCK_STATE) ? ChorusType.of(ctx.getParam(LootContextParams.BLOCK_STATE)) : null;
            loot.add(new ItemStack(type == null ? ModChorusWood.CHORUS_LITTER_ITEM.get() : type.litter().asItem()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
