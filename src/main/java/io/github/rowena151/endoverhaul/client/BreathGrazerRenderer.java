package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.GrazerOrbs;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.RenderUtil;

/** The Breath Grazer's final model (GeckoLib, v5). */
public class BreathGrazerRenderer extends GeoEntityRenderer<BreathGrazer> implements QuickCubes<BreathGrazer> {
    public BreathGrazerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        shadowRadius = 0.6F;
    }

    @Override
    protected float getDeathMaxRotation(BreathGrazer grazer) {
        return 0.0F; // it sinks by its own death animation
    }

    /** The model's three orb bones, in {@link GrazerOrbs} order. */
    private static final String[] ORB_BONES = {"sac_left", "sac_right", "sac_top"};

    /**
     * A popped orb is drawn as a shrivelled stump on the end of its tether, and swells back as it regrows. Scaled on
     * the pose stack about the bone's pivot, not on the bone: the baked model is shared by every Grazer.
     */
    @Override
    public void renderRecursively(PoseStack pose, BreathGrazer grazer, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int colour) {
        float scale = 1.0F;
        for (int i = 0; i < ORB_BONES.length; i++)
            if (ORB_BONES[i].equals(bone.getName())) scale = GrazerOrbs.scale(grazer.orbStage(i));
        if (scale >= 1.0F) {
            super.renderRecursively(pose, grazer, bone, type, buffers, buffer, isReRender, partialTick, light, overlay, colour);
            return;
        }
        pose.pushPose();
        RenderUtil.translateToPivotPoint(pose, bone);
        pose.scale(scale, scale, scale);
        RenderUtil.translateAwayFromPivotPoint(pose, bone);
        super.renderRecursively(pose, grazer, bone, type, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        pose.popPose();
    }

    public static class Model extends GeoModel<BreathGrazer> {
        /** One texture per colour, in {@link io.github.rowena151.endoverhaul.entity.GrazerVariants} order. */
        private static final ResourceLocation[] TEXTURES = {EndOverhaul.id("textures/entity/breath_grazer.png"),
                EndOverhaul.id("textures/entity/breath_grazer_lavender.png"), EndOverhaul.id("textures/entity/breath_grazer_rose_gold.png")};
        private static final ResourceLocation GEO = EndOverhaul.id("geo/breath_grazer.geo.json"),
                ANIMATIONS = EndOverhaul.id("animations/breath_grazer.animation.json");

        @Override
        public ResourceLocation getModelResource(BreathGrazer g) {
            return GEO;
        }

        @Override
        public ResourceLocation getTextureResource(BreathGrazer g) {
            return TEXTURES[g.variant()];
        }

        @Override
        public ResourceLocation getAnimationResource(BreathGrazer g) {
            return ANIMATIONS;
        }

        @Override
        public void setCustomAnimations(BreathGrazer e, long instanceId, software.bernie.geckolib.animation.AnimationState<BreathGrazer> state) {
            super.setCustomAnimations(e, instanceId, state);
            ClipEase.apply(this, e, instanceId, state);
            LifeLayer.apply(this, e, instanceId, state, "breath_grazer");
        }
    }
}
