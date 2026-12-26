package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;

/** A bottle of void tears. Drinking it returns you to your spawn point: a panic escape. */
public class VoidTearsBottleItem extends Item {
    public VoidTearsBottleItem(Properties props) {
        super(props);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (user instanceof ServerPlayer player) {
            net.minecraft.advancements.CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
            player.awardStat(Stats.ITEM_USED.get(this));
            player.gameEvent(net.minecraft.world.level.gameevent.GameEvent.DRINK);
            DimensionTransition t = player.findRespawnPositionAndUseSpawnBlock(true, net.minecraft.world.entity.Entity::resetFallDistance); // true: not a death, keeps anchor charges
            level.playSound(null, player.blockPosition(), ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 0.8F);
            ItemStack rest = ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE), false);
            player.server.tell(new net.minecraft.server.TickTask(player.server.getTickCount(), () -> {
                io.github.rowena151.endoverhaul.travel.PositionalTravel.dismount(player); // within one dimension the saddle would pull them straight back
                player.changeDimension(t);
            }));
            return rest;
        }
        if (user instanceof Player p && !p.getAbilities().instabuild) stack.shrink(1);
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.void_tears_bottle").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
