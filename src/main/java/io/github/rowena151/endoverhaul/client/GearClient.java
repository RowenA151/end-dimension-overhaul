package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModGear;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** How gear chains and the Chained Arrow are drawn. */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GearClient {
    private GearClient() {}

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModGear.GEAR_CHAIN.get(), GearChainRenderer::new);
        e.registerEntityRenderer(ModGear.CHAINED_ARROW_ENTITY.get(), ChainedArrowRenderer::new);
    }
}
