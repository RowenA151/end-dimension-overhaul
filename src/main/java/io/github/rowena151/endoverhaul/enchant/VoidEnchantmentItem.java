package io.github.rowena151.endoverhaul.enchant;

import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

/** A Void Enchantment: use it with the item to enchant held in the other hand. Consumed when it takes. */
public class VoidEnchantmentItem extends Item {
    public VoidEnchantmentItem(Properties properties) {
        super(properties);
    }

    public static Holder<Enchantment> of(ItemStack stack) {
        return stack.get(ModEnchanting.VOID_ENCHANTMENT.get());
    }

    @Override
    public Component getName(ItemStack stack) {
        Holder<Enchantment> e = of(stack);
        if (e == null) return super.getName(stack);
        return Component.translatable("item.endoverhaul.void_enchantment.of",
                Enchantment.getFullname(e, VoidEnchanting.ceiling(e)).copy().withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.void_enchantment").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack self = player.getItemInHand(hand);
        Holder<Enchantment> e = of(self);
        if (e == null) return InteractionResultHolder.pass(self);
        ItemStack target = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        VoidEnchanting.Result r = level.isClientSide ? VoidEnchanting.check(e, target) : VoidEnchanting.apply(e, target);
        // With an item in the other hand, the click is ours even when refused: otherwise it falls through to that item
        // (armour equipped, a bow drawn, food eaten).
        if (r != VoidEnchanting.Result.APPLIED) {
            if (!level.isClientSide)
                player.displayClientMessage(Component.translatable(r.key(), Enchantment.getFullname(e, VoidEnchanting.ceiling(e))), true);
            return target.isEmpty() ? InteractionResultHolder.fail(self) : InteractionResultHolder.consume(self);
        }
        if (level.isClientSide) return InteractionResultHolder.success(self);
        self.consume(1, player);
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.6F);
        level.playSound(null, player.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 0.8F, 1.4F);
        if (level instanceof ServerLevel sl)
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.4, 0.6, 0.4, 0.05);
        player.displayClientMessage(Component.translatable(r.key(), Enchantment.getFullname(e, VoidEnchanting.ceiling(e))), true);
        return InteractionResultHolder.consume(self);
    }
}
