package io.github.rowena151.endoverhaul.loot;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.config.KeeperCombatConfig;
import io.github.rowena151.endoverhaul.entity.KeeperVictors;
import io.github.rowena151.endoverhaul.registry.ModLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.phys.Vec3;

/**
 * True when the player a vault is rewarding fought the Threshold Keeper of this dungeon (its post within
 * {@code keeperHunt.vaultReach} of the vault; {@link KeeperVictors}). The vault itself rewards each player once, so
 * every fighter wins one Rift Gate and a key handed on buys none. With {@code keeperHunt.gateNeedsFight} off it is true
 * for every player. Never true without a player (the vault's display roll).
 */
public final class KeeperFighterCondition implements LootItemCondition {
    public static final KeeperFighterCondition INSTANCE = new KeeperFighterCondition();
    public static final MapCodec<KeeperFighterCondition> CODEC = MapCodec.unit(INSTANCE);

    private KeeperFighterCondition() {}

    @Override
    public LootItemConditionType getType() {
        return ModLoot.KEEPER_FIGHTER.get();
    }

    @Override
    public boolean test(LootContext ctx) {
        Vec3 origin = ctx.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null || !(ctx.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof Player p)) return false;
        if (!KeeperCombatConfig.gateNeedsFight()) return true;
        return KeeperVictors.get(ctx.getLevel()).fought(BlockPos.containing(origin), KeeperCombatConfig.vaultReach(), p.getUUID());
    }
}
