package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The Puffwisp (T20): a translucent pale-violet sac with a glowing heart and trailing tendrils; a calf is half size, and a sky giant wears more. */
public class PuffwispRenderer extends GeoEntityRenderer<Puffwisp> implements QuickCubes<Puffwisp> {
    public PuffwispRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("puffwisp", "puffwisp", true) {
            // The same bones and clips, with the ribs, lace and strands that only a body that size has room for.
            private final ResourceLocation giant = EndOverhaul.id("geo/puffwisp_giant.geo.json");

            @Override
            public ResourceLocation getModelResource(Puffwisp wisp) {
                return wisp.giant() ? giant : super.getModelResource(wisp);
            }
        });
        addRenderLayer(new AutoGlowingGeoLayer<>(this)); // its heart and tendril tips
        shadowRadius = 0.2F;
    }

    @Override
    public void preRender(PoseStack pose, Puffwisp wisp, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, wisp, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (!isReRender && wisp.isBaby()) pose.scale(0.5F, 0.5F, 0.5F);
    }

    /** Block light the sac never drops below: a gas lantern, faintly lit from within, not a grey box in the End's dark. */
    private static final int SELF_LIGHT = 9;

    @Override
    public void render(Puffwisp wisp, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        int lit = net.minecraft.client.renderer.LightTexture.pack(Math.max(SELF_LIGHT, net.minecraft.client.renderer.LightTexture.block(light)),
                net.minecraft.client.renderer.LightTexture.sky(light));
        super.render(wisp, yaw, partialTick, pose, buffers, lit);
    }

    @Override
    protected float getShadowRadius(Puffwisp wisp) {
        return wisp.isBaby() ? 0.1F : 0.2F;
    }

    @Override
    protected float getDeathMaxRotation(Puffwisp wisp) {
        return 0.0F; // it pops by its own clip instead of toppling
    }
}
