package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.shell.SeekingBullet;
import net.minecraft.client.model.ShulkerBulletModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A Shulker Bullet in flight: vanilla's shape, tumbling, in shell and pearl, with a thin glow round it. */
final class SeekingBulletRenderer extends EntityRenderer<SeekingBullet> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/projectiles/shulker_bullet.png");
    private final ShulkerBulletModel<SeekingBullet> model;

    SeekingBulletRenderer(EntityRendererProvider.Context c) {
        super(c);
        model = new ShulkerBulletModel<>(c.bakeLayer(ModelLayers.SHULKER_BULLET));
    }

    @Override
    protected int getBlockLightLevel(SeekingBullet e, BlockPos at) {
        return 15;
    }

    @Override
    public void render(SeekingBullet e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (e.tickCount < 2 && entityRenderDispatcher.camera.getEntity().distanceToSqr(e) < 12.25) return; // not in the shooter's face
        pose.pushPose();
        float t = e.tickCount + partial;
        pose.translate(0, 0.15F, 0);
        pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(t * 0.1F) * 180));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.cos(t * 0.1F) * 180));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 0.15F) * 360));
        pose.scale(-0.5F, -0.5F, 0.5F);
        model.setupAnim(e, 0, 0, 0, e.getViewYRot(partial), e.getViewXRot(partial));
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.scale(1.5F, 1.5F, 1.5F);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)), light, OverlayTexture.NO_OVERLAY, 0x26FFFFFF);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SeekingBullet e) {
        return TEXTURE;
    }
}
