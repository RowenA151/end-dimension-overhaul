package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.starfall.FallingStar;
import io.github.rowena151.endoverhaul.starfall.Starfall;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Starfall, the End's rare weather (docs/11), and its stars. */
public final class ModStarfall {
    private ModStarfall() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<FallingStar>> FALLING_STAR = ENTITIES.register("falling_star",
            () -> EntityType.Builder.<FallingStar>of(FallingStar::new, MobCategory.MISC).noSave().fireImmune().sized(0.5F, 0.5F).clientTrackingRange(16).updateInterval(20)
                    .build("falling_star"));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        Starfall.register(bus);
    }
}
