package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The Custodian's model (GeckoLib, scripts/models/custodian.py): the First's frame grown over with purpur plates, its
 * slab arm, its sealed joints. The violet under its plates glows, and the seams of its slab light up as it raises it; the
 * plates it has shed are not drawn, and light pours from their gaps as it dies.
 */
public class CustodianRenderer extends GeoEntityRenderer<Custodian> implements QuickCubes<Custodian> {
    /** How brightly the slab of the one being drawn shines. */
    private float slab;

    public CustodianRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("custodian") {
            @Override
            protected void beforeLife(Custodian c, AnimationState<Custodian> state) {
                bow(this, c.stooped(state.getPartialTick()));
            }
        });
        shadowRadius = 0.55F;
        new GroundFollow<Custodian>(GroundRig.TALL).sized(e -> 1).on((NamedGeoModel<Custodian>) getGeoModel());
        addRenderLayer(new MaskGlowLayer<>(this)); // the violet seams and cores
        addRenderLayer(new GapLightLayer(this));
        addRenderLayer(new GlowLayer<>(this, () -> slab * LookConfig.GLOW_SLAB.get()));
    }

    /** Bows it by {@code k} (0..1) under a low ceiling, over whatever its clips do: its back bends, its head stays up, its arms hang as they did. */
    private static void bow(NamedGeoModel<Custodian> model, float k) {
        if (k <= 0) return;
        tip(model, "torso", 28 * k);
        tip(model, "chest", 28 * k);
        tip(model, "neck", 4 * k);
        tip(model, "head", -44 * k);
        tip(model, "upper_arm_left", -46 * k);
        tip(model, "upper_arm_right", -46 * k);
    }

    private static void tip(NamedGeoModel<Custodian> model, String bone, float degrees) {
        model.getBone(bone).ifPresent(b -> {
            b.setRotX(b.getRotX() - degrees * Mth.DEG_TO_RAD);
            b.resetStateChanges(); // so the clip still resets it next frame
        });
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

    /** Red for as long as a blow makes anything red, not for all of its long death: the light in it is violet. */
    @Override
    public int getPackedOverlay(Custodian c, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(c.hurtTime > 0));
    }

    /** It falls by its own death animation (it kneels and breaks apart), not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(Custodian c) {
        return 0.0F;
    }
}
