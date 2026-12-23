package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.rowena151.endoverhaul.registry.ModPotions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** With Weight on it a Spider, Wolf or Cat can't leap at its target, as the End's own leapers can't (combat.LeapGoal). */
@Mixin(LeapAtTargetGoal.class)
public abstract class LeapAtTargetGoalMixin {
    @Shadow
    @Final
    private Mob mob;

    @ModifyReturnValue(method = "canUse", at = @At("RETURN"))
    private boolean endoverhaul$tooHeavyToLeap(boolean leaps) {
        return leaps && !mob.hasEffect(ModPotions.WEIGHT);
    }
}
