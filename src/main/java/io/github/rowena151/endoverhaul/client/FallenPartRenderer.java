package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.FallenPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** What fell off one of the city's creatures: one bone of a model of its parts, wearing its owner's texture. */
abstract class FallenPartRenderer<T extends FallenPart> extends GeoEntityRenderer<T> implements QuickCubes<T> {
    FallenPartRenderer(EntityRendererProvider.Context ctx, String parts, String owner) {
        super(ctx, new GeoModel<>() {
            private final ResourceLocation geo = EndOverhaul.id("geo/" + parts + ".geo.json"), texture = EndOverhaul.id("textures/entity/" + owner + ".png"),
                    clips = EndOverhaul.id("animations/" + owner + ".animation.json");

            @Override
            public ResourceLocation getModelResource(T c) {
                return geo;
            }

            @Override
            public ResourceLocation getTextureResource(T c) {
                return texture;
            }

            @Override
            public ResourceLocation getAnimationResource(T c) {
                return clips;
            }
        });
        shadowRadius = 0.25F;
    }

    /** How it lies askew until it has settled, and what it does as it comes to lie. */
    protected abstract void settle(T c, PoseStack pose, float settled);

    @Override
    protected void applyRotations(T c, PoseStack pose, float age, float yaw, float partialTick, float scale) {
        pose.mulPose(Axis.YP.rotationDegrees(180 - c.getYRot()));
        settle(c, pose, c.settled(partialTick));
    }

    /** Shows {@code bone} if {@code on}: bones are shared by all that wear this model. */
    protected void show(String bone, boolean on) {
        getGeoModel().getBone(bone).ifPresent(b -> b.setHidden(!on));
    }
}
