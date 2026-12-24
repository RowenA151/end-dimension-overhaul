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
        bus.addListener((FMLClientSetupEvent e) -> {
            if (ModList.get().isLoaded("entity_model_features")) e.enqueueWork(PackHook::register);
        });
    }
}
