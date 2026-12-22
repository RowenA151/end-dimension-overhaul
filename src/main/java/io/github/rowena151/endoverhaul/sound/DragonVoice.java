package io.github.rowena151.endoverhaul.sound;

import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;

/**
 * A wild dragon speaks in its own voice. The code of a cluster dragon names the Eyrie dragon's sounds
 * ({@code entity.cluster_dragon.*}); on their way out, here, a wild one's become the {@code entity.wild_dragon.*} of the
 * same name, where there is one (its attack calls: only those of attacks it has).
 */
public final class DragonVoice {
    private DragonVoice() {}

    private static final String EYRIE = "entity.cluster_dragon.", WILD = "entity.wild_dragon.";

    /** {@code sound} as {@code e} makes it. */
    public static SoundEvent of(Entity e, SoundEvent sound) {
        ResourceLocation id = sound.getLocation();
        if (!(e instanceof ClusterDragon d) || !d.isWild() || !id.getPath().startsWith(EYRIE)) return sound;
        return BuiltInRegistries.SOUND_EVENT.getOptional(id.withPath(WILD + id.getPath().substring(EYRIE.length()))).orElse(sound);
    }
}
