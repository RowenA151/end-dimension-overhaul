package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Driftberries: Driftvine's fruit. Eaten, a little Slow Falling (a small safety net for the void); planted, a Driftvine. */
public class DriftberriesItem extends ItemNameBlockItem {
    public DriftberriesItem(Block vine, Properties props) {
        super(vine, props);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (!level.isClientSide && EndOverhaulConfig.driftberrySlowFallTicks() > 0)
            eater.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, EndOverhaulConfig.driftberrySlowFallTicks(), 0));
        return super.finishUsingItem(stack, level, eater);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.driftberries").withStyle(ChatFormatting.GRAY));
    }
}
