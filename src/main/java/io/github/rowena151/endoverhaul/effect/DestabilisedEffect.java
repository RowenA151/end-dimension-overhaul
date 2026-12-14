package io.github.rowena151.endoverhaul.effect;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Destabilised: a creature of the dragon's domain cut off from it. Slowed, shedding ash instead of breath. The fate it
 * ends in is decided by {@code domain.Destabilisation}, not by the effect running out.
 */
public class DestabilisedEffect extends MobEffect {
    public DestabilisedEffect() {
        super(MobEffectCategory.HARMFUL, 0x8A8F99, ParticleTypes.WHITE_ASH);
    }
}
