package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's own sounds (docs/16). For now each is a re-pitched vanilla sound (assets/endoverhaul/sounds.json), so it
 * belongs; each has its own subtitle. Zone beds play through the biomes' ambient and additions sounds.
 */
public final class ModSounds {
    private ModSounds() {}

    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, EndOverhaul.MODID);

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(EndOverhaul.id(name)));
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_DOMAIN_LOOP = reg("ambient.domain.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_DOMAIN_ADDITIONS = reg("ambient.domain.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_MARGIN_ADDITIONS = reg("ambient.margin.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_WASTES_ADDITIONS = reg("ambient.wastes.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_SHELF_ADDITIONS = reg("ambient.shelf.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT_KELP_ADDITIONS = reg("ambient.kelp.additions");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOMAIN_GROUNDED = reg("domain.grounded");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_TRAVEL = reg("rift.travel");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_ARRIVE = reg("rift.arrive");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_CRACK = reg("rift.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIFT_UNCHAIN = reg("rift.unchain");
    public static final DeferredHolder<SoundEvent, SoundEvent> WELL_SWALLOW = reg("well.swallow");
    public static final DeferredHolder<SoundEvent, SoundEvent> WELL_SURFACE = reg("well.surface");
    public static final DeferredHolder<SoundEvent, SoundEvent> WELL_PULSE = reg("well.pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATHBLOOM_OPEN = reg("block.breathbloom.open");

    public static void register(IEventBus bus) {
        SOUNDS.register(bus);
    }
}
