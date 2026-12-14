package io.github.rowena151.endoverhaul.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModLoot;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.rift.RiftLattice;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;

/** Binds a Trial Key to the satellite nearest the loot origin: it then lights only that satellite's Eyrie link. */
public class BindKeyFunction extends LootItemConditionalFunction {
    public static final MapCodec<BindKeyFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, BindKeyFunction::new));

    public BindKeyFunction(List<LootItemCondition> conditions) {
        super(conditions);
    }

    @Override
    public LootItemFunctionType<BindKeyFunction> getType() {
        return ModLoot.BIND_KEY.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext ctx) {
        Vec3 origin = ctx.getParamOrNull(LootContextParams.ORIGIN);
        ServerLevel level = ctx.getLevel();
        if (origin == null || level.dimension() != Level.OVERWORLD) return stack;
        stack.set(ModRift.KEY_SATELLITE.get(), RiftLattice.ref(EndLattice.get(level.getServer()).nearestSatellite(origin.x, origin.z)));
        return stack;
    }
}
