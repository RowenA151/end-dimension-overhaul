package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.config.UnderConfig;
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

/**
 * A Pulse Pod (plan "Heart Hollow", Dec 21): the Heart Tree's fruit. Eaten, a little food and a short Regeneration (the
 * item gives it, never the biome); set on the side of a Heartvein, a pod that ripens again near a Heart.
 */
public class PulsePodItem extends ItemNameBlockItem {
    public PulsePodItem(Block pod, Properties props) {
        super(pod, props);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (!level.isClientSide && UnderConfig.pulsePodRegenTicks() > 0)
            eater.addEffect(new MobEffectInstance(MobEffects.REGENERATION, UnderConfig.pulsePodRegenTicks(), UnderConfig.pulsePodRegenLevel()));
        return super.finishUsingItem(stack, level, eater);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.pulse_pod").withStyle(ChatFormatting.GRAY));
    }
}
