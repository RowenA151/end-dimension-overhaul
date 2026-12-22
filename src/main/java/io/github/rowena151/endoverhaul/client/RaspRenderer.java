package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The Rasp's model (scripts/models/rasp.py), turned to the face it clings to or to the back it lies on. */
public class RaspRenderer extends GeoEntityRenderer<Rasp> implements QuickCubes<Rasp> {
    public RaspRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("rasp"));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** From behind their own eyes, whoever carries it does not see it. */
    @Override
    public boolean shouldRender(Rasp r, Frustum frustum, double x, double y, double z) {
        if (r.mode() == Rasp.CARRIED && r.host() == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) return false;
        return super.shouldRender(r, frustum, x, y, z);
    }

    @Override
    protected void applyRotations(Rasp r, PoseStack pose, float age, float yaw, float partial, float scale) {
        Vec3 off = r.shownAt(partial).subtract(r.getPosition(partial));
        pose.translate(off.x, off.y, off.z);
        pose.mulPose(r.shownTurn(partial));
    }

    /** It casts a shadow only where it lies on the ground. */
    @Override
    protected float getShadowRadius(Rasp r) {
        return r.mode() == Rasp.CARRIED || r.mode() == Rasp.GROOMING || r.face() != net.minecraft.core.Direction.UP ? 0 : 0.3F;
    }

    @Override
    protected float getDeathMaxRotation(Rasp r) {
        return 0;
    }
}
