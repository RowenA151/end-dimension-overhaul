package io.github.rowena151.endoverhaul.compat.workstations;

import io.github.rowena151.endoverhaul.compat.OptionalMod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What an anvil charges for a repair of ours, by the rules of whichever anvil mod is in the game (Rowen 2026-12-23: play
 * nicely with the better-anvil mods). Vanilla's rules are the default. Easy Anvils has its own anvil and its own config,
 * which {@link EasyAnvilsRules} reads. The mods that only lift "Too Expensive" (Anvil Never Too Expensive, Apothic
 * Enchanting and others) change vanilla's anvil itself, so that one is asked.
 */
public interface AnvilRules {
    /** Vanilla's limit: a repair this many levels or more is "Too Expensive" outside creative. */
    int VANILLA_LIMIT = 40;

    /**
     * Levels to charge for a repair, or -1 if it is too expensive.
     *
     * @param prior the prior work of both items together
     * @param units materials used
     */
    int cost(Player player, ItemStack left, int prior, int units, boolean renamed);

    /** The prior work the mended item carries on. */
    int workAfter(int before);

    /** What a repair costs ({@link #cost}) and the prior work the mended item then carries. */
    record Price(int cost, int workAfter) {}

    /** The price by the rules of the anvil mod in the game; {@code before} is the prior work of the item mended. */
    static Price price(Player player, ItemStack left, int prior, int units, boolean renamed, int before) {
        Price theirs = OptionalMod.get("easyanvils", "its own repair prices", () -> new EasyAnvilsRules().of(player, left, prior, units, renamed, before), null);
        return theirs != null ? theirs : VANILLA.of(player, left, prior, units, renamed, before);
    }

    default Price of(Player player, ItemStack left, int prior, int units, boolean renamed, int before) {
        return new Price(cost(player, left, prior, units, renamed), workAfter(before));
    }

    AnvilRules VANILLA = new AnvilRules() {
        @Override
        public int cost(Player player, ItemStack left, int prior, int units, boolean renamed) {
            int cost = prior + units + (renamed ? 1 : 0);
            return cost < VANILLA_LIMIT || player.hasInfiniteMaterials() || limitLifted(player) ? cost : -1;
        }

        @Override
        public int workAfter(int before) {
            return AnvilMenu.calculateIncreasedRepairCost(before);
        }
    };

    /**
     * Whether another mod has lifted the "Too Expensive" limit: a throwaway anvil is offered a far too dear repair of an
     * iron pickaxe. Asked only for a repair over the limit, so hardly ever.
     */
    static boolean limitLifted(Player player) {
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.setDamageValue(pick.getMaxDamage() - 1);
        pick.set(DataComponents.REPAIR_COST, 1000);
        AnvilMenu anvil = new AnvilMenu(0, player.getInventory());
        anvil.getSlot(AnvilMenu.INPUT_SLOT).set(pick);
        anvil.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.IRON_INGOT, 64)); // a mod may ask several a repair
        anvil.createResult();
        return anvil.getSlot(AnvilMenu.RESULT_SLOT).hasItem();
    }
}
