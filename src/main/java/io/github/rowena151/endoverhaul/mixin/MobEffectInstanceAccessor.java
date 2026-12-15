package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Potion of Weight wears Levitation down faster: it needs to shorten a running effect in place. */
@Mixin(MobEffectInstance.class)
public interface MobEffectInstanceAccessor {
    @Accessor("duration")
    int endoverhaul$duration();

    @Accessor("duration")
    void endoverhaul$setDuration(int duration);
}
