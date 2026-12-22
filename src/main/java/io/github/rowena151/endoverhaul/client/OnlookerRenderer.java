package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The Onlooker (docs/19): a great pale eye with a glowing violet iris, dark lids and three glowing nerve threads. */
public class OnlookerRenderer extends GeoEntityRenderer<Onlooker> implements QuickCubes<Onlooker> {
    public OnlookerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("onlooker", "onlooker", true));
        addRenderLayer(new AutoGlowingGeoLayer<>(this)); // its iris, the stars in its pupil and its threads
        shadowRadius = 0.0F; // it hangs high in the open sky
    }

    /** Block light the eye never drops below: faintly lit by its own iris, not a grey ball in the End's dark. */
    private static final int SELF_LIGHT = 7;

    @Override
    public void render(Onlooker eye, float yaw, float partialTick, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers,
            int light) {
        int lit = net.minecraft.client.renderer.LightTexture.pack(Math.max(SELF_LIGHT, net.minecraft.client.renderer.LightTexture.block(light)),
                net.minecraft.client.renderer.LightTexture.sky(light));
        super.render(eye, yaw, partialTick, pose, buffers, lit);
    }

    @Override
    protected float getDeathMaxRotation(Onlooker eye) {
        return 0.0F; // it falls in on its own pupil instead of toppling
    }
}
