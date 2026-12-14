package io.github.rowena151.endoverhaul.loot;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.mixin.VaultServerDataInvoker;
import io.github.rowena151.endoverhaul.registry.ModLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.phys.Vec3;

/**
 * True only for the first player a vault rewards. The ruin vault gives its Rift Gate and returns the Trial Key once,
 * so a key passed from player to player cannot multiply gates (vanilla rewards each player once, from one key each).
 */
public final class FirstVaultOpenerCondition implements LootItemCondition {
    public static final FirstVaultOpenerCondition INSTANCE = new FirstVaultOpenerCondition();
    public static final MapCodec<FirstVaultOpenerCondition> CODEC = MapCodec.unit(INSTANCE);

    private FirstVaultOpenerCondition() {}

    @Override
    public LootItemConditionType getType() {
        return ModLoot.FIRST_VAULT_OPENER.get();
    }

    @Override
    public boolean test(LootContext ctx) {
        Vec3 origin = ctx.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null) return false;
        return ctx.getLevel().getBlockEntity(BlockPos.containing(origin)) instanceof VaultBlockEntity vault
                && ((VaultServerDataInvoker) vault.getServerData()).endoverhaul$rewardedPlayers().isEmpty();
    }
}
