package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.yoked.Yoked;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Yoked's model (GeckoLib, scripts/models/yoked.py): its irons and the dragons' purpur while it has them, then sacks for what it carries. */
public class YokedRenderer extends GeoEntityRenderer<Yoked> implements QuickCubes<Yoked> {
    private static final String[] IRONS = {"muzzle", "shackle_a_left", "shackle_a_right", "shackle_b_left", "shackle_b_right"}, LOAD = {"load", "goods_left", "goods_right"};

    public YokedRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("yoked"));
        shadowRadius = 1.0F;
        new GroundFollow<Yoked>(GroundRig.YOKED).sized(e -> 1).on((NamedGeoModel<Yoked>) getGeoModel());
        addRenderLayer(new MaskGlowLayer<>(this)); // its eyes
        addRenderLayer(new GlowLayer<>(this, LookConfig.CITY_GLOW::get));
    }

    @Override
    public void preRender(PoseStack pose, Yoked y, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        // Bones are shared by every Yoked on this model: each sets what it wears.
        for (String b : IRONS) hide(b, !y.hasIrons());
        for (String b : LOAD) hide(b, !y.isLoaded());
        for (int i = 1; i <= Yoked.SACKS; i++) hide("sack_" + i, i > y.sacks());
        super.preRender(pose, y, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    private void hide(String bone, boolean gone) {
        getGeoModel().getBone(bone).ifPresent(b -> b.setHidden(gone));
    }

    /** It goes down by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(Yoked y) {
        return 0.0F;
    }
}
