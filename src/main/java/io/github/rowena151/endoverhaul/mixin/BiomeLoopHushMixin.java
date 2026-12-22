package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.AmbientBeds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.BiomeAmbientSoundsHandler;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A biome's ambient bed is turned down, and back up, by the Hush (T14/T19), the music and the life round the player ({@link AmbientBeds}). */
@Mixin(BiomeAmbientSoundsHandler.LoopSoundInstance.class)
public abstract class BiomeLoopHushMixin extends AbstractTickableSoundInstance {
    protected BiomeLoopHushMixin(SoundEvent sound, SoundSource source, RandomSource random) {
        super(sound, source, random);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void endoverhaul$bed(CallbackInfo ci) {
        this.volume *= AmbientBeds.volume(this.location);
    }
}
