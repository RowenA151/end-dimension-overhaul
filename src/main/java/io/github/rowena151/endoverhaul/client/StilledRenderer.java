package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The Stilled's model (GeckoLib, scripts/models/stilled.py). A freed one has none of its irons; the block shows only while it carries one. */
public class StilledRenderer extends GeoEntityRenderer<Stilled> implements QuickCubes<Stilled> {
    private static final String[] IRONS = {"collar", "shackle_left", "shackle_right", "hod"};

    public StilledRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("stilled"));
        shadowRadius = 0.45F;
        addRenderLayer(new AutoGlowingGeoLayer<>(this)); // its eyes
        addRenderLayer(new GlowLayer<>(this, LookConfig.CITY_GLOW::get));
    }

    @Override
    public void preRender(PoseStack pose, Stilled s, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        // Bones are shared by every Stilled on this model: each sets what it wears and holds.
        for (String b : IRONS) hide(b, s.isFree());
        hide("load", !s.isCarrying());
        super.preRender(pose, s, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    private void hide(String bone, boolean gone) {
        getGeoModel().getBone(bone).ifPresent(b -> b.setHidden(gone));
    }

    /** It sinks down by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(Stilled s) {
        return 0.0F;
    }
}
