package io.github.rowena151.endoverhaul.compat.workstations;

import fuzs.easyanvils.EasyAnvils;
import fuzs.easyanvils.config.RenameAndRepairCost;
import fuzs.easyanvils.config.ServerConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;

/** Easy Anvils' own sums for a repair (its ModAnvilMenu#createResult), from its config. Loaded only with the mod. */
final class EasyAnvilsRules implements AnvilRules {
    private final ServerConfig config = EasyAnvils.CONFIG.get(ServerConfig.class);

    @Override
    public int cost(Player player, ItemStack left, int prior, int units, boolean renamed) {
        int work = units * config.costs.repairWithMaterialUnitCost + (renamed && !config.costs.freeRenames.filter.test(left) ? 1 : 0);
        var past = config.priorWorkPenalty;
        int cost = past.renameAndRepairCosts == RenameAndRepairCost.FIXED ? work : work + past.priorWorkPenalty.operator.applyAsInt(prior);
        int limit = config.costs.tooExpensiveLimit;
        // As there: LIMITED stays just under the limit, or under vanilla's where there is none.
        if (past.renameAndRepairCosts == RenameAndRepairCost.LIMITED) return Math.min(cost, (limit == -1 ? VANILLA_LIMIT : limit) - 1);
        return limit == -1 || cost < limit || player.hasInfiniteMaterials() ? cost : -1;
    }

    @Override
    public int workAfter(int before) {
        return config.priorWorkPenalty.penaltyFreeRenamesAndRepairs ? before : AnvilMenu.calculateIncreasedRepairCost(before);
    }
}
