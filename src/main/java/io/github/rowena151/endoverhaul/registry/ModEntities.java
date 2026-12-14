package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    private ModEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ThresholdKeeper>> THRESHOLD_KEEPER = ENTITIES.register("threshold_keeper",
            () -> EntityType.Builder.of(ThresholdKeeper::new, MobCategory.MONSTER).sized(1.4F, 2.7F).clientTrackingRange(10)
                    .fireImmune().build("threshold_keeper"));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(THRESHOLD_KEEPER.get(), ThresholdKeeper.createAttributes().build()));
    }
}
