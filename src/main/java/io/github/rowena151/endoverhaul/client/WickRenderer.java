package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.wick.Wick;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The Wick's model (GeckoLib, scripts/models/wick.py). An open one has no door on its cage and no chain on its foot. */
public class WickRenderer extends GeoEntityRenderer<Wick> implements QuickCubes<Wick> {
    private static final String[] IRONS = {"door", "shackle"};

    public WickRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("wick"));
        shadowRadius = 0.35F;
        addRenderLayer(new AutoGlowingGeoLayer<>(this)); // its eyes, its flame and its lamp
        addRenderLayer(new GlowLayer<>(this, LookConfig.CITY_GLOW::get));
    }

    @Override
    public void preRender(PoseStack pose, Wick s, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        // Bones are shared by every Wick on this model: each sets what it wears.
        for (String b : IRONS) hide(b, !s.hasDoor());
        super.preRender(pose, s, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    private void hide(String bone, boolean gone) {
        getGeoModel().getBone(bone).ifPresent(b -> b.setHidden(gone));
    }

    /** It sinks down by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(Wick s) {
        return 0.0F;
    }
}
