package io.github.rowena151.endfilm;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endfilm.Limb.Side;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The arms, legs and face of a person who acts ({@link Acting}). */
final class ActingLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("endfilm", "white");
    private final boolean slim;

    private ActingLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, boolean slim) {
        super(parent);
        this.slim = slim;
    }

    @SuppressWarnings("unchecked")
    static void add(EntityRenderersEvent.AddLayers e) {
        NativeImage white = new NativeImage(16, 16, false);
        white.fillRect(0, 0, 16, 16, -1);
        Minecraft.getInstance().getTextureManager().register(WHITE, new DynamicTexture(white));
        for (PlayerSkin.Model kind : e.getSkins()) {
            var r = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) (Object) e.getSkin(kind);
            if (r != null) r.addLayer(new ActingLayer(r, kind == PlayerSkin.Model.SLIM));
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer who, float swing, float amount, float partial, float age, float yaw, float pitch) {
        Actor a = Acting.now;
        if (a == null || a.entity != who || who.isInvisible() || a.skin == null) return;
        PlayerModel<AbstractClientPlayer> m = getParentModel();
        int overlay = LivingEntityRenderer.getOverlayCoords(who, 0);
        VertexConsumer to = buffers.getBuffer(RenderType.entityCutoutNoCull(who.getSkin().texture()));
        Limb.Skin solid = (x, y) -> (a.skin.getPixelRGBA(x, y) >>> 24) > 100;
        float w = slim ? 3 : 4;
        if (Acting.arms) {
            limb(pose, to, light, overlay, m.rightArm, Side.ARM, 1 - w, 1, 0, Acting.elbow, 40, 16, 40, 32, solid);
            limb(pose, to, light, overlay, m.leftArm, Side.ARM, -1, w - 1, 1, Acting.elbow, 32, 48, 48, 48, solid);
        }
        if (Acting.legs) {
            limb(pose, to, light, overlay, m.rightLeg, Side.LEG, -2, 2, 0, Acting.knee, 0, 16, 0, 32, solid);
            limb(pose, to, light, overlay, m.leftLeg, Side.LEG, -2, 2, 1, Acting.knee, 16, 48, 0, 48, solid);
        }
        if (a.features == null) return;
        pose.pushPose();
        m.head.translateAndRotate(pose);
        a.features.draw(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE)), light, overlay, a.rig, Director.now());
        pose.popPose();
    }

    private static void limb(PoseStack pose, VertexConsumer to, int light, int overlay, ModelPart part, Side kind, float x0, float x1, int i, float[] bend, int u, int v, int ou, int ov, Limb.Skin solid) {
        pose.pushPose();
        part.translateAndRotate(pose);
        Limb.draw(pose.last(), to, light, overlay, kind, x0, x1, bend[i], u, v, ou, ov, solid);
        pose.popPose();
    }
}
