package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.hollow.Hollow;
import io.github.rowena151.endoverhaul.hollow.HollowSpawner;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Hollow (bestiary sphere 1): a fading First. */
public final class ModHollow {
    private ModHollow() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);

    // MISC, not CREATURE: it never takes part in natural spawning caps; its own spawner places it.
    public static final DeferredHolder<EntityType<?>, EntityType<Hollow>> HOLLOW = ENTITIES.register("hollow",
            () -> EntityType.Builder.of(Hollow::new, MobCategory.MISC).sized(0.7F, 3.4F).eyeHeight(3.1F).clientTrackingRange(10).build("hollow"));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(HOLLOW.get(), Hollow.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener(HollowSpawner::onLevelTick);
    }
}
