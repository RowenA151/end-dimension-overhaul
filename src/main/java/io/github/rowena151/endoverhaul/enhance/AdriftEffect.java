package io.github.rowena151.endoverhaul.enhance;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Adrift: no weight, and nothing to push off from. It comes to rest in the air and hangs there until it wears off. */
public class AdriftEffect extends MobEffect {
    public AdriftEffect() {
        super(MobEffectCategory.HARMFUL, 0x6FD8D8);
        addAttributeModifier(Attributes.GRAVITY, EndOverhaul.id("effect.adrift"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity e, int amplifier) {
        var v = e.getDeltaMovement();
        if (!(e instanceof Player p) || p.isLocalPlayer()) e.setDeltaMovement(v.x * 0.85, v.y * 0.84, v.z * 0.85); // a player's own client moves them
        e.resetFallDistance();
        return true;
    }
}
