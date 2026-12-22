package io.github.rowena151.endoverhaul.swing;

import io.github.rowena151.endoverhaul.config.SwinglineConfig;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Swingline (change plan 2026-12-21): use to throw a hook at a block. Once it bites, the rope holds you at its length
 * and never pulls; jump climbs, crouch lowers, W/A/S/D pump the swing. Used again while hanging: aimed at a block a hook
 * can bite within reach it throws a new hook (hand over hand: the old rope lets go only once the new one bites); aimed at
 * nothing it lets go. Never while riding. Repaired with String.
 */
public class SwinglineItem extends TooltipItem {
    public SwinglineItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isPassenger() || player.isFallFlying()) return InteractionResultHolder.fail(stack);
        if (!level.isClientSide) {
            SwingHook old = SwingHook.latchedOf(player);
            if (old != null && !aimsAtBite(level, player)) {
                old.release();
                level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SWINGLINE_REEL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            } else {
                SwingHook.cast(level, player, hand);
                player.getCooldowns().addCooldown(this, SwinglineConfig.recastTicks());
                level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SWINGLINE_THROW.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        }
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Whether the player looks at a block a hook could bite within cast range. */
    static boolean aimsAtBite(Level level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(SwinglineConfig.castRange()));
        BlockHitResult hit = SwingHook.clip(level, player, eye, end);
        return hit.getType() == HitResult.Type.BLOCK && SwingHook.bites(level, hit.getBlockPos(), hit.getDirection());
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(Items.STRING);
    }

    @Override
    public int getEnchantmentValue() {
        return 1;
    }
}
