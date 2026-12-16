package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.overcharge.GoldenChorus;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** The Golden Chorus Fruit (T16): eaten, a short blink where you look and Absorption; at a spent altar, it overcharges a food or potion. */
public class GoldenChorusFruitItem extends Item {
    public GoldenChorusFruitItem(Properties props) {
        super(props);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        ItemStack out = super.finishUsingItem(stack, level, eater);
        if (!level.isClientSide) {
            GoldenChorus.blink(eater, EndOverhaulConfig.goldenBlinkDistance());
            if (EndOverhaulConfig.goldenAbsorptionTicks() > 0)
                eater.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, EndOverhaulConfig.goldenAbsorptionTicks(), EndOverhaulConfig.goldenAbsorptionAmplifier()));
            if (eater instanceof Player p && EndOverhaulConfig.goldenCooldownTicks() > 0) p.getCooldowns().addCooldown(this, EndOverhaulConfig.goldenCooldownTicks());
        }
        return out;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.endoverhaul.golden_chorus_fruit").withStyle(ChatFormatting.GRAY));
    }
}
