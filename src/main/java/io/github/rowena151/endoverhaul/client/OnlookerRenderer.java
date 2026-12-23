package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.Color;

/**
 * The Onlooker (docs/19): a great pale eye with a glowing violet iris, dark lids and three glowing nerve threads. Full
 * of XP it is lit green from within; and it draws its own beam, square like everything here, out of the pupil.
 */
public class OnlookerRenderer extends GeoEntityRenderer<Onlooker> implements QuickCubes<Onlooker> {
    public OnlookerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("onlooker", "onlooker", true));
        addRenderLayer(new AutoGlowingGeoLayer<>(this)); // its iris, the stars in its pupil and its threads
        shadowRadius = 0.0F; // it hangs high in the open sky
    }

    /** Block light the eye never drops below: faintly lit by its own iris, not a grey ball in the End's dark; and full of XP. */
    private static final int SELF_LIGHT = 7, FULL_LIGHT = 13;
    private static final Color FULL = Color.ofRGBA(208, 255, 170, 255);

    @Override
    public Color getRenderColor(Onlooker eye, float partialTick, int light) {
        return eye.full() ? FULL : super.getRenderColor(eye, partialTick, light);
    }

    @Override
    public void render(Onlooker eye, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        int lit = LightTexture.pack(Math.max(eye.full() ? FULL_LIGHT : SELF_LIGHT, LightTexture.block(light)), LightTexture.sky(light));
        super.render(eye, yaw, partialTick, pose, buffers, lit);
        Vec3 end = eye.shownBeam(partialTick);
        if (end != null) beam(eye, end, partialTick, pose, buffers.getBuffer(RenderType.lightning()));
    }

    /** A pale core in a violet sleeve that flickers and turns slowly, widest at the pupil. */
    private static void beam(Onlooker eye, Vec3 end, float partialTick, PoseStack pose, VertexConsumer out) {
        Vec3 at = eye.getPosition(partialTick), way = end.subtract(at.add(0, eye.getEyeHeight(), 0));
        float len = (float) way.length();
        if (len < 0.1F) return;
        // Into the watcher's own face it thins out before it reaches them, or it would fill the screen.
        double near = Math.sqrt(net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(end));
        boolean faced = near < 1.5;
        if (faced) len = Math.max(len * 0.5F, len - 0.6F);
        float skip = Math.min(len * 0.5F, eye.getBbWidth() * 0.46F);
        float time = eye.tickCount + partialTick, flick = 1 + 0.12F * Mth.sin(time * 2.3F) + 0.06F * Mth.sin(time * 5.1F);
        pose.pushPose();
        pose.translate(0, eye.getEyeHeight(), 0);
        pose.mulPose(com.mojang.math.Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
        pose.mulPose(com.mojang.math.Axis.XP.rotation((float) -Mth.atan2(way.y, Math.sqrt(way.x * way.x + way.z * way.z))));
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(time * 6));
        float s = eye.getBbWidth() / 1.9F;
        Matrix4f m = pose.last().pose();
        tube(m, out, 0.05F * s * flick, skip, len, 246, 236, 255, 255, faced);
        tube(m, out, 0.11F * s * flick, skip, len, 190, 120, 255, 110, faced);
        tube(m, out, 0.19F * s * flick, skip, len, 130, 60, 235, 50, faced);
        pose.popPose();
    }

    private static void tube(Matrix4f m, VertexConsumer out, float r, float from, float to, int red, int green, int blue, int alpha, boolean faced) {
        float thin = faced ? 0.12F : 0.7F; // it narrows on its way
        float[][] c = {{-r, -r}, {r, -r}, {r, r}, {-r, r}};
        for (int i = 0; i < 4; i++) {
            float[] a = c[i], b = c[(i + 1) % 4];
            out.addVertex(m, a[0], a[1], from).setColor(red, green, blue, alpha);
            out.addVertex(m, b[0], b[1], from).setColor(red, green, blue, alpha);
            out.addVertex(m, b[0] * thin, b[1] * thin, to).setColor(red, green, blue, alpha);
            out.addVertex(m, a[0] * thin, a[1] * thin, to).setColor(red, green, blue, alpha);
        }
    }

    /** Its beam is seen even with the eye itself out of view. */
    @Override
    public boolean shouldRender(Onlooker eye, Frustum frustum, double x, double y, double z) {
        if (super.shouldRender(eye, frustum, x, y, z)) return true;
        Vec3 end = eye.beamEnd();
        return end != null && frustum.isVisible(new AABB(eye.getEyePosition(), end).inflate(0.5));
    }

    @Override
    protected float getDeathMaxRotation(Onlooker eye) {
        return 0.0F; // it falls in on its own pupil instead of toppling
    }
}
