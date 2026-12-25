package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.waterkin.WaterKin;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The water kin (scripts/models/tideray.py, bellfish.py, deepwisp.py, reedlance.py): nose along their way, glowing marks, the Bellfish and Deepwisp see-through. */
public class WaterKinRenderer<T extends WaterKin> extends GeoEntityRenderer<T> implements QuickCubes<T> {
    /** Block light they never drop below, so they read in the dark of the deep. */
    private static final int SELF_LIGHT = 8;

    private WaterKinRenderer(EntityRendererProvider.Context ctx, String model, boolean translucent) {
        super(ctx, new NamedGeoModel<>(model, model, translucent));
        addRenderLayer(new MaskGlowLayer<>(this));
        shadowRadius = 0;
    }

    public static <T extends WaterKin> EntityRendererProvider<T> of(String model, boolean translucent) {
        return ctx -> new WaterKinRenderer<>(ctx, model, translucent);
    }

    @Override
    public void render(T kin, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(kin, yaw, partialTick, pose, buffers, LightTexture.pack(Math.max(SELF_LIGHT, LightTexture.block(light)), LightTexture.sky(light)));
    }

    @Override
    public void preRender(com.mojang.blaze3d.vertex.PoseStack pose, T e, software.bernie.geckolib.cache.object.BakedGeoModel model, net.minecraft.client.renderer.MultiBufferSource buffers,
            com.mojang.blaze3d.vertex.VertexConsumer buffer, boolean isReRender, float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, e, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (!isReRender) BabyLook.scale(pose, e);
    }

    /** It pitches about its middle, up or down the way it swims. */
    @Override
    protected void applyRotations(T kin, PoseStack pose, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(kin, pose, ageInTicks, rotationYaw, partialTick, nativeScale);
        float mid = kin.getBbHeight() / 2 / BabyLook.size(kin);
        pose.rotateAround(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, kin.xRotO, kin.getXRot())), 0, mid, 0);
    }

    @Override
    protected float getDeathMaxRotation(T kin) {
        return 0; // each dies by its own clip
    }
}
