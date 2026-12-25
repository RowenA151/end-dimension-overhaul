package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Rasp's model (scripts/models/rasp.py), turned to the face it clings to or to the back it lies on. */
public class RaspRenderer extends GeoEntityRenderer<Rasp> implements QuickCubes<Rasp> {
    public RaspRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("rasp"));
        addRenderLayer(new MaskGlowLayer<>(this));
        new GroundFollow<Rasp>(GroundRig.RASP).except(r -> r.mode() == Rasp.CARRIED || r.mode() == Rasp.GROOMING || r.mode() == Rasp.GLIDING).lying(new GroundFollow.Lies<>() {
            @Override
            public Vec3 at(Rasp r, float partial) {
                return r.shownAt(partial);
            }

            @Override
            public org.joml.Quaternionf turn(Rasp r, float partial) {
                return r.shownTurn(partial);
            }
        }).on((NamedGeoModel<Rasp>) getGeoModel());
    }

    @Override
    public void preRender(com.mojang.blaze3d.vertex.PoseStack pose, Rasp e, software.bernie.geckolib.cache.object.BakedGeoModel model, net.minecraft.client.renderer.MultiBufferSource buffers,
            com.mojang.blaze3d.vertex.VertexConsumer buffer, boolean isReRender, float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, e, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (!isReRender) BabyLook.scale(pose, e);
    }

    /** From behind their own eyes, whoever carries it does not see it. */
    @Override
    public boolean shouldRender(Rasp r, Frustum frustum, double x, double y, double z) {
        if (r.mode() == Rasp.CARRIED && r.host() == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) return false;
        return super.shouldRender(r, frustum, x, y, z);
    }

    @Override
    protected void applyRotations(Rasp r, PoseStack pose, float age, float yaw, float partial, float scale) {
        Vec3 off = r.shownAt(partial).subtract(r.getPosition(partial)).scale(1 / BabyLook.size(r)); // drawn small already
        pose.translate(off.x, off.y, off.z);
        pose.mulPose(r.shownTurn(partial));
    }

    /** It casts a shadow only where it lies on the ground. */
    @Override
    protected float getShadowRadius(Rasp r) {
        return r.mode() == Rasp.CARRIED || r.mode() == Rasp.GROOMING || r.face() != net.minecraft.core.Direction.UP ? 0 : 0.3F * BabyLook.size(r);
    }

    @Override
    protected float getDeathMaxRotation(Rasp r) {
        return 0;
    }
}
