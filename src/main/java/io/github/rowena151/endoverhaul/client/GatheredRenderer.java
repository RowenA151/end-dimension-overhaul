package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.boss.GatheredHand;
import io.github.rowena151.endoverhaul.boss.TheGathered;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Gathered (scripts/models/the_gathered.py): the faces that have gone out are not drawn, and nothing of it is while it is underground. */
public class GatheredRenderer extends GeoEntityRenderer<TheGathered> implements QuickCubes<TheGathered> {
    public GatheredRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>(TheGathered.MODEL));
        shadowRadius = 1.8F;
        addRenderLayer(new MaskGlowLayer<>(this));
    }

    /** Red for a moment as it is struck, but not all through its death: that is a scene of its own. */
    @Override
    public int getPackedOverlay(TheGathered boss, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(boss.hurtTime > 0));
    }

    @Override
    public void preRender(PoseStack pose, TheGathered g, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender, float partialTick, int light, int overlay,
            int colour) {
        // Bones are shared by every one on this model: each sets which faces are still lit.
        int out = g.facesOut();
        for (int i = 0; i < TheGathered.FACES.length; i++) {
            boolean off = i < out;
            getGeoModel().getBone(TheGathered.FACES[i]).ifPresent(b -> b.setHidden(off));
        }
        // Its arrival begins deep in the ground, but the clip takes a moment to be seen: until then it would stand there whole.
        boolean below = g.gone() || g.act() == TheGathered.ARRIVE && g.actTicks() < 8;
        getGeoModel().getBone("root").ifPresent(b -> b.setHidden(below));
        super.preRender(pose, g, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    /** Its shadow goes down with it. */
    @Override
    protected float getShadowRadius(TheGathered g) {
        return g.gone() || g.act() == TheGathered.SINK && g.actTicks() > 18 || g.act() == TheGathered.ARRIVE && g.actTicks() < 60 ? 0 : super.getShadowRadius(g);
    }

    /** Its arms reach far out of its box. */
    @Override
    public boolean shouldRender(TheGathered g, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return super.shouldRender(g, frustum, x, y, z) || frustum.isVisible(g.getBoundingBox().inflate(8, 2, 8));
    }

    /** It goes by its own clip, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(TheGathered g) {
        return 0;
    }

    /** A hand of it, up out of the ground. */
    public static class Hand extends GeoEntityRenderer<GatheredHand> {
        public Hand(EntityRendererProvider.Context ctx) {
            super(ctx, new NamedGeoModel<>(GatheredHand.MODEL));
            addRenderLayer(new MaskGlowLayer<>(this));
        }
    }
}
