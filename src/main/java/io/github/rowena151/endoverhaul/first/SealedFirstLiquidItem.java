package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;

/**
 * Sealed First Liquid (audit 2026-12-17): used, it unseals into {@code first.sealedLiquidYield} bottles of First Liquid.
 * Used on an End Respawn Anchor it charges the anchor fully instead (handled by the anchor).
 */
public class SealedFirstLiquidItem extends TooltipItem {
    public SealedFirstLiquidItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 0.7F);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 0.6F, 1.4F);
            sl.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getEyeY() - 0.3, player.getZ(), 6, 0.25, 0.2, 0.25, 0.02);
        }
        ItemStack out = new ItemStack(ModFirst.FIRST_LIQUID.get(), EndOverhaulConfig.sealedLiquidYield());
        return InteractionResultHolder.sidedSuccess(ItemUtils.createFilledResult(held, player, out, false), level.isClientSide);
    }
}
