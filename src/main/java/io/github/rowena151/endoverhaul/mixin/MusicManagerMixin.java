package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.EndMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.sounds.Music;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The End's own pieces play through a sound that can fade out and step back under a phrase ({@link EndMusic}). */
@Mixin(MusicManager.class)
public abstract class MusicManagerMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private SoundInstance currentMusic;
    @Shadow private int nextSongDelay;

    @Inject(method = "startPlaying", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$endPiece(Music music, CallbackInfo ci) {
        SoundInstance ours = EndMusic.start(music);
        if (ours == null) return;
        currentMusic = ours;
        minecraft.getSoundManager().play(ours);
        nextSongDelay = Integer.MAX_VALUE;
        ci.cancel();
    }
}
