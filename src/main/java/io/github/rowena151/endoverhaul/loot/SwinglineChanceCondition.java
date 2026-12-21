package io.github.rowena151.endoverhaul.loot;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.SwinglineConfig;
import io.github.rowena151.endoverhaul.registry.ModSwingline;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

/** The Swingline's rare vault roll: true with chance {@code swingline.vaultChance}. */
public final class SwinglineChanceCondition implements LootItemCondition {
    public static final SwinglineChanceCondition INSTANCE = new SwinglineChanceCondition();
    public static final MapCodec<SwinglineChanceCondition> CODEC = MapCodec.unit(INSTANCE);

    private SwinglineChanceCondition() {}

    @Override
    public LootItemConditionType getType() {
        return ModSwingline.VAULT_CHANCE.get();
    }

    @Override
    public boolean test(LootContext ctx) {
        return ctx.getRandom().nextDouble() < SwinglineConfig.vaultChance();
    }
}
