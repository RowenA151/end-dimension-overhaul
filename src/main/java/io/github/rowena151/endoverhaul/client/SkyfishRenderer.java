package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The skyfish (scripts/models/skyray.py, moonfish.py, skylance.py, gloamfish.py): nose along their flight, glowing marks, the Moonfish see-through. */
public class SkyfishRenderer extends GeoEntityRenderer<Skyfish> implements QuickCubes<Skyfish> {
    /** Block light they never drop below, so a school reads against the End's black sky. */
    private static final int SELF_LIGHT = 8, BUBBLE_LIGHT = 12;

    private SkyfishRenderer(EntityRendererProvider.Context ctx, String model, boolean translucent) {
        super(ctx, new NamedGeoModel<>(model, model, translucent));
        addRenderLayer(new MaskGlowLayer<>(this));
        shadowRadius = 0;
    }

    public static SkyfishRenderer skyray(EntityRendererProvider.Context ctx) {
        return new SkyfishRenderer(ctx, "skyray", false);
    }

    public static SkyfishRenderer moonfish(EntityRendererProvider.Context ctx) {
        return new SkyfishRenderer(ctx, "moonfish", true);
    }

    public static SkyfishRenderer skylance(EntityRendererProvider.Context ctx) {
        return new SkyfishRenderer(ctx, "skylance", false);
    }

    public static SkyfishRenderer gloamfish(EntityRendererProvider.Context ctx) {
        SkyfishRenderer r = new SkyfishRenderer(ctx, "gloamfish", true);
        r.withScale(1.35F);
        return r;
    }

    @Override
    public void render(Skyfish fish, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(fish, yaw, partialTick, pose, buffers, LightTexture.pack(Math.max(fish.species() == Skyfish.Species.MOONFISH ? BUBBLE_LIGHT : SELF_LIGHT, LightTexture.block(light)), LightTexture.sky(light)));
    }

    @Override
    public void preRender(com.mojang.blaze3d.vertex.PoseStack pose, Skyfish e, software.bernie.geckolib.cache.object.BakedGeoModel model, net.minecraft.client.renderer.MultiBufferSource buffers,
            com.mojang.blaze3d.vertex.VertexConsumer buffer, boolean isReRender, float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, e, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (!isReRender) BabyLook.scale(pose, e);
    }

    /** One in a dragon's jaws is drawn there, by {@link CatchLayer}. */
    @Override
    public boolean shouldRender(Skyfish fish, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return !CatchLayer.draws(fish) && super.shouldRender(fish, frustum, x, y, z);
    }

    /** It pitches about its middle, up or down the way it swims, and a Skyray leans into its turns. */
    @Override
    protected void applyRotations(Skyfish fish, PoseStack pose, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(fish, pose, ageInTicks, rotationYaw, partialTick, nativeScale);
        float mid = fish.getBbHeight() / 2 / BabyLook.size(fish);
        pose.rotateAround(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, fish.xRotO, fish.getXRot())), 0, mid, 0);
        if (fish.species() == Skyfish.Species.SKYRAY) pose.rotateAround(Axis.ZP.rotationDegrees(-fish.lean(partialTick)), 0, mid, 0);
    }

    /** A Moonfish doesn't die red: only the blow itself tints it. */
    @Override
    public int getPackedOverlay(Skyfish fish, float u, float partialTick) {
        return fish.isDeadOrDying() && fish.hurtTime < 7 && fish.species() == Skyfish.Species.MOONFISH ? net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY
                : super.getPackedOverlay(fish, u, partialTick);
    }

    @Override
    protected float getDeathMaxRotation(Skyfish fish) {
        return 0; // each dies by its own clip
    }
}
