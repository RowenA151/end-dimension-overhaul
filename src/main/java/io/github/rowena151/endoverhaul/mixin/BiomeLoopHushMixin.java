package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.WeatherClient;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.BiomeAmbientSoundsHandler;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Hush (T14/T19) turns a biome's ambient bed down to nothing and back up, rather than cutting it; the domain bed also follows the life value. */
@Mixin(BiomeAmbientSoundsHandler.LoopSoundInstance.class)
public abstract class BiomeLoopHushMixin extends AbstractTickableSoundInstance {
    protected BiomeLoopHushMixin(SoundEvent sound, SoundSource source, RandomSource random) {
        super(sound, source, random);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void endoverhaul$hush(CallbackInfo ci) {
        this.volume *= WeatherClient.bedVolume();
        // The domain's own bed swells and fades with the life round the player (V1-A), never quite to nothing.
        if (this.location.equals(io.github.rowena151.endoverhaul.registry.ModSounds.AMBIENT_DOMAIN_LOOP.getId())) {
            var p = net.minecraft.client.Minecraft.getInstance().player;
            double life = p == null ? 1 : io.github.rowena151.endoverhaul.domain.DomainSync.clientLife(p.level().dimension(), p.getX(), p.getZ());
            double floor = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.lifeLoopFloor();
            this.volume *= (float) (floor + (1 - floor) * life);
        }
    }
}
