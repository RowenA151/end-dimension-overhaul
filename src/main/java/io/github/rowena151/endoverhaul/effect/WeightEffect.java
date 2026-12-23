package io.github.rowena151.endoverhaul.effect;

import io.github.rowena151.endoverhaul.mixin.MobEffectInstanceAccessor;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * Potion of Weight: heavier gravity, knockback resisted, a lower jump (attribute modifiers), and Levitation running out
 * twice as fast (one extra tick off it each tick; level II three times as fast). Keeps you on an island. Thrown at a mob it
 * grounds flyers ({@link Grounding}) and stops leaps ({@code combat.LeapGoal}, {@code LeapAtTargetGoalMixin}).
 */
public class WeightEffect extends MobEffect {
    public WeightEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x4E3F66);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity e, int amplifier) {
        if (e instanceof net.minecraft.world.entity.Mob m) Grounding.drag(m, amplifier);
        MobEffectInstance lev = e.getEffect(MobEffects.LEVITATION);
        if (lev != null && !lev.isInfiniteDuration()) {
            var a = (MobEffectInstanceAccessor) lev;
            a.endoverhaul$setDuration(Math.max(1, a.endoverhaul$duration() - (amplifier + 1)));
        }
        return true;
    }
}
