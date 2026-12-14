package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Chorus Fruit on a Stick: held, it steers a ridden large Void Drifter; used, it urges it on (Warped Fungus on a Stick logic). */
public class ChorusOnAStickItem extends TooltipItem {
    public ChorusOnAStickItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.pass(stack);
        if (player.isPassenger() && player.getControlledVehicle() instanceof VoidDrifter d && d.boost()) {
            return InteractionResultHolder.success(stack.hurtAndConvertOnBreak(1, Items.FISHING_ROD, player, LivingEntity.getSlotForHand(hand)));
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.pass(stack);
    }
}
