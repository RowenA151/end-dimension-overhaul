package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.aberrant.Aberrant;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EndermanRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.phys.Vec3;

/** An Aberrant Enderman: an Enderman in every way but its skin, seamed with the First's teal, so others can tell the story. */
public class AberrantRenderer extends EndermanRenderer {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/aberrant_enderman.png");

    public AberrantRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        // Its own body language (T13a); the layers ask for the model each frame, so they draw over this one.
        this.model = new AberrantModel(ctx.bakeLayer(net.minecraft.client.model.geom.ModelLayers.ENDERMAN));
    }

    /** Winding up a blink, a copy of it flickers in where it will stand, more solid by the tick. */
    @Override
    public void render(EnderMan e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, light);
        if (!(e instanceof Aberrant a) || a.copyAt() == null || a.isInvisible()) return;
        Vec3 at = a.copyAt().subtract(a.getPosition(partial));
        float solid = a.copySolid(partial), flicker = 0.6F + 0.4F * Mth.sin((a.tickCount + partial) * 2.7F) * (1 - solid);
        int alpha = (int) (200 * solid * flicker);
        if (alpha < 8) return;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        // it faces the way back to itself: past the one it is after
        pose.mulPose(Axis.YP.rotationDegrees(180 - (float) (Mth.atan2(-at.z, -at.x) * Mth.RAD_TO_DEG - 90)));
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.501F, 0);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, alpha << 24 | 0xB48CFF);
        pose.popPose();
    }

    /** The copy can be in view when it is not. */
    @Override
    public boolean shouldRender(EnderMan e, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(e, frustum, x, y, z) || e instanceof Aberrant a && a.copyAt() != null;
    }

    @Override
    public ResourceLocation getTextureLocation(EnderMan e) {
        return TEXTURE;
    }
}
