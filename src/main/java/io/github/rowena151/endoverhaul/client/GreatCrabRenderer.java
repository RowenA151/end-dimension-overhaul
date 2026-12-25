package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.boss.GreatCrab;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Great Crab (scripts/models/great_crab.py): the pieces that have come off its house are not drawn. */
public class GreatCrabRenderer extends GeoEntityRenderer<GreatCrab> implements QuickCubes<GreatCrab> {
    public GreatCrabRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>(GreatCrab.MODEL));
        shadowRadius = 2.6F;
        addRenderLayer(new MaskGlowLayer<>(this)); // the light in the sockets of its house, and its eyes a little
    }

    /** Red for a moment as it is struck, but not all through its death: that is a scene of its own. */
    @Override
    public int getPackedOverlay(GreatCrab boss, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(boss.hurtTime > 0));
    }

    @Override
    public void preRender(PoseStack pose, GreatCrab c, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender, float partialTick, int light, int overlay,
            int colour) {
        // Bones are shared by every one on this model: each sets which pieces are still on.
        int gone = c.brokenPieces();
        for (int i = 0; i < GreatCrab.PIECES.length; i++) {
            boolean off = i < gone;
            getGeoModel().getBone(GreatCrab.PIECES[i]).ifPresent(b -> b.setHidden(off));
        }
        // Its arrival begins deep in the ground, but the clip takes a moment to be seen: until then it would stand there whole.
        boolean below = c.act() == GreatCrab.ARRIVE && c.actTicks() < 16;
        getGeoModel().getBone("root").ifPresent(b -> b.setHidden(below));
        super.preRender(pose, c, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    /** It goes by its own clip, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(GreatCrab c) {
        return 0;
    }
}
