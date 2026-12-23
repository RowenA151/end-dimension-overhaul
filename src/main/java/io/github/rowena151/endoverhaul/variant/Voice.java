package io.github.rowena151.endoverhaul.variant;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/** A variant's own voice: where its parent's code plays {@code entity.<parent>.<sound>}, it is heard as {@code entity.<variant>.<sound>}. */
public final class Voice {
    private Voice() {}

    private static final Map<EntityType<?>, Map<SoundEvent, SoundEvent>> OWN = new ConcurrentHashMap<>();

    public static SoundEvent of(Entity e, SoundEvent sound) {
        return OWN.computeIfAbsent(e.getType(), t -> new ConcurrentHashMap<>()).computeIfAbsent(sound, s -> own(EntityType.getKey(e.getType()).getPath(), s));
    }

    private static SoundEvent own(String creature, SoundEvent sound) {
        ResourceLocation id = sound.getLocation();
        String[] path = id.getPath().split("\\.");
        if (!id.getNamespace().equals(EndOverhaul.MODID) || path.length != 3 || !path[0].equals("entity")) return sound;
        return BuiltInRegistries.SOUND_EVENT.getOptional(EndOverhaul.id("entity." + creature + "." + path[2])).orElse(sound);
    }
}
