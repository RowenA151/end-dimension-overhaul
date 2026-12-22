package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Elder Wyrm (GeckoLib, scripts/models/elder_wyrm.py): a long, pale, frilled Wyrm with a saddle plate behind its neck. */
public class ElderWyrmRenderer extends GeoEntityRenderer<ElderWyrm> {
    public ElderWyrmRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>(ElderWyrm.MODEL));
        shadowRadius = 1.1F;
        addRenderLayer(new GlowLayer<>(this, io.github.rowena151.endoverhaul.config.LookConfig.WYRM_GLOW::get));
    }

    @Override
    protected float getDeathMaxRotation(ElderWyrm entity) {
        return 0.0F; // it sinks and uncoils by its own death clip
    }

    /** Its rider's third-person camera stands further back, so the long body and tail are in view rather than around it. */
    @EventBusSubscriber(modid = EndOverhaul.MODID, value = Dist.CLIENT)
    public static final class Camera {
        private Camera() {}

        @SubscribeEvent
        static void distance(CalculateDetachedCameraDistanceEvent e) {
            var p = Minecraft.getInstance().player;
            if (p != null && p.getVehicle() instanceof ElderWyrm && e.getCamera().getEntity() == p)
                e.setDistance(Math.max(e.getDistance(), (float) EndOverhaulConfig.elderWyrmRiderCamera()));
        }
    }
}
