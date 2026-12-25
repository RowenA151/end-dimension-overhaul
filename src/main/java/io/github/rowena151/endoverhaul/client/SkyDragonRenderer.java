package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * A Veilwing, the sky dragon (docs/22), at {@code skyLife.dragonScale}, posed by {@link DragonPoser}. It rolls into its turns
 * and tips with its climb, and its eyes, wing fingers and the stars on its wings glow.
 */
public class SkyDragonRenderer extends GeoEntityRenderer<SkyDragon> implements QuickCubes<SkyDragon> {
    public SkyDragonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        shadowRadius = 0.0F;
        addRenderLayer(new GlowLayer<>(this, io.github.rowena151.endoverhaul.config.LookConfig.DRAGON_GLOW::get, true).flaring((d, partial) -> d.gathered(partial) * io.github.rowena151.endoverhaul.config.LookConfig.DRAGON_FLARE.f()));
        addRenderLayer(new CatchLayer(this));
    }

    @Override
    public void render(SkyDragon dragon, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        DragonShade.cast(dragon, pose, partialTick);
        try {
            super.render(dragon, yaw, partialTick, pose, buffers, light);
        } finally {
            DragonShade.taken(dragon, partialTick);
        }
    }

    @Override
    public void applyRenderLayers(PoseStack pose, SkyDragon dragon, software.bernie.geckolib.cache.object.BakedGeoModel model, @javax.annotation.Nullable net.minecraft.client.renderer.RenderType type,
            MultiBufferSource buffers, @javax.annotation.Nullable com.mojang.blaze3d.vertex.VertexConsumer buffer, float partialTick, int light, int overlay) {
        DragonShade.taken(dragon, partialTick);
        super.applyRenderLayers(pose, dragon, model, type, buffers, buffer, partialTick, light, overlay);
    }

    @Override
    public boolean shouldRender(SkyDragon dragon, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return super.shouldRender(dragon, frustum, x, y, z) || DragonShade.inSight(dragon, frustum);
    }

    private static final class Model extends NamedGeoModel<SkyDragon> {
        private static final DragonPoser<io.github.rowena151.endoverhaul.anim.motion.DragonMotion.Now> POSER = DragonPoser.dragon(SkyDragon.MODEL, EndOverhaul.id("animations/" + SkyDragon.MODEL + ".animation.json"), SkyDragon.NATURE, 0.13F, 1);

        Model() {
            super(SkyDragon.MODEL);
            new GroundFollow<SkyDragon>(GroundRig.DRAGON).standing(SkyDragon::isPerched).sized(SkyDragon::renderScale).on(this);
        }

        @Override
        public void setCustomAnimations(SkyDragon dragon, long instanceId, AnimationState<SkyDragon> state) {
            POSER.pose(this, dragon, instanceId, dragon.motion(state.getPartialTick()), dragon.motionCalls());
            super.setCustomAnimations(dragon, instanceId, state);
        }
    }

    @Override
    protected void applyRotations(SkyDragon dragon, PoseStack pose, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(dragon, pose, ageInTicks, rotationYaw, partialTick, nativeScale);
        float mid = dragon.getBbHeight() * 0.5F;
        pose.translate(0, mid, 0); // it turns about its body, not its feet
        pose.mulPose(Axis.ZP.rotationDegrees(dragon.renderRoll(partialTick)));
        pose.mulPose(Axis.XP.rotationDegrees(dragon.renderClimb(partialTick)));
        pose.translate(0, -mid, 0);
        float s = dragon.renderScale();
        pose.scale(s, s, s);
        pose.translate(0.0F, -dragon.renderDrop(partialTick), 0.0F);
    }

    @Override
    protected float getDeathMaxRotation(SkyDragon dragon) {
        return 0.0F; // its death clip lays it down
    }
}
