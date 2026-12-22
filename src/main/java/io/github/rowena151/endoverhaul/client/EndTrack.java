package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.MusicConfig;
import io.github.rowena151.endoverhaul.sound.MusicPicker;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** One of the End's pieces or phrases, playing: it can fade out and step back under a phrase, which vanilla's music can't. */
final class EndTrack extends AbstractTickableSoundInstance {
    final String id;
    private final float loud;
    private float fade = 1, duck = 1, duckGoal = 1;
    private boolean leaving;

    EndTrack(String id, SoundEvent event, float loud, float pitch) {
        super(event, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.id = id;
        this.loud = this.volume = loud;
        this.pitch = pitch;
        this.relative = true;
        this.attenuation = Attenuation.NONE;
    }

    void leave() { leaving = true; }

    /** Come back: the player turned round before the fade was done. */
    void stay() { leaving = false; }

    void duck(boolean on) { duckGoal = on ? MusicConfig.duck() : 1; }

    boolean leaving() { return leaving; }

    @Override
    public void tick() {
        fade = MusicPicker.ease(fade, leaving ? 0 : 1, MusicConfig.fadeTicks());
        duck = MusicPicker.ease(duck, duckGoal, MusicConfig.duckTicks());
        volume = loud * fade * fade * duck;
        if (leaving && fade <= 0) stop();
    }
}
