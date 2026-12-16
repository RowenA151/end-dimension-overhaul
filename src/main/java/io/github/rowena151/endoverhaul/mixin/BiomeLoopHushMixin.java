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

/** The Hush (T14/T19) turns a biome's ambient bed down to nothing and back up, rather than cutting it. */
@Mixin(BiomeAmbientSoundsHandler.LoopSoundInstance.class)
public abstract class BiomeLoopHushMixin extends AbstractTickableSoundInstance {
    protected BiomeLoopHushMixin(SoundEvent sound, SoundSource source, RandomSource random) {
        super(sound, source, random);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void endoverhaul$hush(CallbackInfo ci) {
        this.volume *= WeatherClient.bedVolume();
    }
}
