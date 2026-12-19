package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Breathbloom on a Stick: held by the rider of a tamed Elder Wyrm, it steers it (without one the Wyrm goes where it
 * likes); used, it spurs a short burst of speed and wears the stick (Carrot on a Stick logic). Spent, it is a fishing rod.
 */
public class BreathbloomOnAStickItem extends TooltipItem {
    public BreathbloomOnAStickItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.pass(stack);
        if (player.isPassenger() && player.getControlledVehicle() instanceof ElderWyrm w && w.boost()) {
            player.awardStat(Stats.ITEM_USED.get(this));
            return InteractionResultHolder.success(stack.hurtAndConvertOnBreak(1, Items.FISHING_ROD, player, LivingEntity.getSlotForHand(hand)));
        }
        return InteractionResultHolder.pass(stack);
    }
}
