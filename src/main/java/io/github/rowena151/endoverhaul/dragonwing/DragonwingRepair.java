package io.github.rowena151.endoverhaul.dragonwing;

import io.github.rowena151.endoverhaul.compat.workstations.AnvilRules;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.AnvilUpdateEvent;

/**
 * Mending a Dragonwing Elytra on an anvil: each Wing Membrane restores half its durability, each Dragon Scale a quarter
 * (config). Kept to vanilla's rules otherwise (repair cost grows, renaming works, 40 levels is too expensive), or to those
 * of the anvil mod in the game ({@link AnvilRules}).
 */
public final class DragonwingRepair {
    private DragonwingRepair() {}

    public static void onAnvil(AnvilUpdateEvent e) {
        ItemStack left = e.getLeft(), right = e.getRight();
        if (!(left.getItem() instanceof DragonwingElytraItem)) return;
        boolean membrane = right.is(ModItems.WING_MEMBRANE.get()), scale = right.is(ModItems.DRAGON_SCALE.get());
        if (!membrane && !scale) return;
        double share = membrane ? EndOverhaulConfig.dragonwingMembraneRepair() : EndOverhaulConfig.dragonwingScaleRepair();
        // Ours to answer either way: a share of 0 means this item doesn't mend it at all (vanilla would give 25%).
        if (share <= 0 || !left.isDamaged()) {
            e.setCanceled(true);
            return;
        }
        int per = Math.max(1, (int) Math.round(left.getMaxDamage() * share));
        int units = Math.min(right.getCount(), (left.getDamageValue() + per - 1) / per);
        ItemStack out = left.copy();
        out.setDamageValue(Math.max(0, left.getDamageValue() - units * per));
        int prior = left.getOrDefault(DataComponents.REPAIR_COST, 0) + right.getOrDefault(DataComponents.REPAIR_COST, 0);
        // Renaming in the same go, as vanilla's anvil allows.
        boolean renamed = false;
        String name = e.getName();
        if (name != null && !net.minecraft.util.StringUtil.isBlank(name)) {
            if (!name.equals(left.getHoverName().getString())) {
                out.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(name));
                renamed = true;
            }
        } else if (left.has(DataComponents.CUSTOM_NAME)) {
            out.remove(DataComponents.CUSTOM_NAME);
            renamed = true;
        }
        AnvilRules rules = AnvilRules.current();
        int cost = rules.cost(e.getPlayer(), left, prior, units, renamed);
        if (cost < 0) {
            e.setCanceled(true);
            return;
        }
        out.set(DataComponents.REPAIR_COST, rules.workAfter(left.getOrDefault(DataComponents.REPAIR_COST, 0)));
        e.setOutput(out);
        e.setMaterialCost(units);
        e.setCost(cost);
    }
}
