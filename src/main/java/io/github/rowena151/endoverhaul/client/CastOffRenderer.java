package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.stilled.CastOff;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** What fell off one of the Stilled: one bone of {@code stilled_irons.geo.json} (scripts/models/stilled_irons.py). */
public class CastOffRenderer extends GeoEntityRenderer<CastOff> implements QuickCubes<CastOff> {
    private static final ResourceLocation GEO = EndOverhaul.id("geo/stilled_irons.geo.json"), TEXTURE = EndOverhaul.id("textures/entity/stilled.png"),
            CLIPS = EndOverhaul.id("animations/stilled.animation.json");

    public CastOffRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(CastOff c) {
                return GEO;
            }

            @Override
            public ResourceLocation getTextureResource(CastOff c) {
                return TEXTURE;
            }

            @Override
            public ResourceLocation getAnimationResource(CastOff c) {
                return CLIPS;
            }
        });
        shadowRadius = 0.25F;
    }

    @Override
    public void preRender(PoseStack pose, CastOff c, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        for (CastOff.Part p : CastOff.Part.values()) getGeoModel().getBone(p.bone()).ifPresent(b -> b.setHidden(p != c.part()));
        super.preRender(pose, c, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    @Override
    protected void applyRotations(CastOff c, PoseStack pose, float age, float yaw, float partialTick, float scale) {
        pose.mulPose(Axis.YP.rotationDegrees(180 - c.getYRot()));
        // the hod topples onto its back; the irons drop askew
        float down = c.settled(partialTick);
        if (c.part() == CastOff.Part.HOD) pose.mulPose(Axis.XP.rotationDegrees(-90 * down * down));
        else if (c.part() != CastOff.Part.LOAD) pose.mulPose(Axis.ZP.rotationDegrees((c.getId() % 2 == 0 ? 14 : -14) * (1 - down)));
    }
}
