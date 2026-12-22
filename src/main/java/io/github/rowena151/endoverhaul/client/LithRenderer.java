package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithVariant;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * The Lith's final model (GeckoLib): a pitted slab of end stone five blocks across with crying obsidian seams that
 * breathe along its flanks. What its lane gave it (chorus, crystal, a crying pool, trailing tendrils, First carvings,
 * a purpur ruin, craters) is a bone group per variant; only its own is shown. A regrown Lith is drawn at its growth.
 */
public class LithRenderer extends GeoEntityRenderer<Lith> implements QuickCubes<Lith> {
    public LithRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("lith"));
        addRenderLayer(new AutoGlowingGeoLayer<>(this)); // the seams, the pool, the tendril tips
        shadowRadius = 2.0F;
    }

    @Override
    public void preRender(PoseStack pose, Lith lith, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        // Bones are shared by every Lith on this model, so each one sets which variant group shows before it draws.
        LithVariant mine = lith.variant();
        for (LithVariant v : LithVariant.values())
            if (v != LithVariant.BARE) model.getBone("var_" + v.id()).ifPresent(b -> b.setHidden(v != mine));
        super.preRender(pose, lith, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (isReRender) return;
        float g = lith.growth();
        pose.scale(g, g, g);
    }

    @Override
    protected float getShadowRadius(Lith lith) {
        return 2.0F * lith.growth();
    }

    @Override
    protected float getDeathMaxRotation(Lith lith) {
        return 0.0F; // it crumbles by its own animation
    }
}
