package io.github.rowena151.endfilm;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Dev tool, never shipped: see {@link Director}. */
@Mod(value = "endfilm", dist = Dist.CLIENT)
public final class EndFilm {
    public EndFilm(IEventBus bus) {
        Director.register();
        bus.addListener(ActingLayer::add);
        // the plain game's End (data/endfilm/dimension/old_end.json), under the plain game's sky: ours is only for ours
        bus.addListener((net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent e) -> e.register(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("endfilm", "old_end"), new net.minecraft.client.renderer.DimensionSpecialEffects.EndEffects()));
        bus.addListener((FMLClientSetupEvent e) -> {
            if (ModList.get().isLoaded("entity_model_features")) e.enqueueWork(PackHook::register);
        });
    }
}
