package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The Custodian's model (GeckoLib, scripts/models/custodian.py): the First's frame grown over with purpur plates, its
 * slab arm, its sealed joints. The violet under its plates glows, and the seams of its slab light up as it raises it; the
 * plates it has shed as it comes loose are not drawn.
 */
public class CustodianRenderer extends GeoEntityRenderer<Custodian> implements QuickCubes<Custodian> {
    /** How brightly the slab of the one being drawn shines. */
    private float slab;

    public CustodianRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("custodian"));
        shadowRadius = 0.55F;
        new GroundFollow<Custodian>(GroundRig.TALL).sized(e -> 1).on((NamedGeoModel<Custodian>) getGeoModel());
        addRenderLayer(new MaskGlowLayer<>(this)); // the violet seams and cores
        addRenderLayer(new GlowLayer<>(this, () -> slab * LookConfig.GLOW_SLAB.get()));
    }

    @Override
    public void preRender(PoseStack pose, Custodian c, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        // Bones are shared by every Custodian on this model: each sets which of its plates are still on.
        int shed = c.shed();
        slab = c.slabLit(partialTick);
        for (int i = 0; i < Custodian.PLATES.length; i++) {
            boolean gone = i < shed;
            getGeoModel().getBone(Custodian.PLATES[i]).ifPresent(b -> b.setHidden(gone));
        }
        super.preRender(pose, c, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    /** It falls by its own death animation (a statue toppling), not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(Custodian c) {
        return 0.0F;
    }
}
