package io.github.rowena151.endoverhaul.mixin;

import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The sparkles of a creature's effects, all a client knows of them ({@link io.github.rowena151.endoverhaul.effect.DazzledEffect#shows}). */
@Mixin(LivingEntity.class)
public interface EffectParticlesAccessor {
    @Accessor("DATA_EFFECT_PARTICLES")
    static EntityDataAccessor<List<ParticleOptions>> endoverhaul$effectParticles() {
        throw new AssertionError();
    }
}
