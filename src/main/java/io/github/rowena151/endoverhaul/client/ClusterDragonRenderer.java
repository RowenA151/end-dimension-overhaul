package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The Cluster Dragon's final model (GeckoLib) in place of vanilla's. It turns and pitches the way vanilla's dragon
 * renderer does (the dragon's own lagged heading, so the body follows the head round a turn), and keeps the
 * healing beam from the nearest End Crystal, drawn as a chain ({@link CrystalChain}). The model is built standing on its feet; in flight it is lowered so the
 * body sits on the dragon's body hitbox.
 */
public class ClusterDragonRenderer extends GeoEntityRenderer<ClusterDragon> implements QuickCubes<ClusterDragon> {
    public ClusterDragonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        shadowRadius = 0.0F;
        addRenderLayer(new GlowLayer<>(this, io.github.rowena151.endoverhaul.config.LookConfig.DRAGON_GLOW::get, true)); // readable in the dark (polish Dec 21)
    }

    @Override
    public void render(ClusterDragon dragon, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (dragon.nearestCrystal != null) {
            pose.pushPose();
            float dx = (float) (dragon.nearestCrystal.getX() - Mth.lerp(partialTick, dragon.xo, dragon.getX()));
            float dy = (float) (dragon.nearestCrystal.getY() - Mth.lerp(partialTick, dragon.yo, dragon.getY()));
            float dz = (float) (dragon.nearestCrystal.getZ() - Mth.lerp(partialTick, dragon.zo, dragon.getZ()));
            CrystalChain.draw(pose, buffers, new net.minecraft.world.phys.Vec3(dx, dy + EndCrystalRenderer.getY(dragon.nearestCrystal, partialTick) + 2.0, dz),
                    dragon.renderScale(), dragon.tickCount + partialTick);
            pose.popPose();
        }
        DragonShade.cast(dragon, pose, partialTick);
        try {
            super.render(dragon, yaw, partialTick, pose, buffers, light);
        } finally {
            DragonShade.taken(dragon, partialTick);
        }
    }

    @Override
    public void applyRenderLayers(PoseStack pose, ClusterDragon dragon, software.bernie.geckolib.cache.object.BakedGeoModel model, @javax.annotation.Nullable net.minecraft.client.renderer.RenderType type,
            MultiBufferSource buffers, @javax.annotation.Nullable com.mojang.blaze3d.vertex.VertexConsumer buffer, float partialTick, int light, int overlay) {
        DragonShade.taken(dragon, partialTick);
        super.applyRenderLayers(pose, dragon, model, type, buffers, buffer, partialTick, light, overlay);
    }

    @Override
    protected void applyRotations(ClusterDragon dragon, PoseStack pose, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        float heading = (float) dragon.getLatencyPos(7, partialTick)[0];
        float climb = (float) (dragon.getLatencyPos(5, partialTick)[1] - dragon.getLatencyPos(10, partialTick)[1]);
        pose.mulPose(Axis.YP.rotationDegrees(-heading));
        // Eased with the flight pose (see ClusterDragon.renderDrop), so landing and takeoff never jump.
        float flight = dragon.renderDrop(partialTick) / ClusterDragon.DROP;
        // Banks into its turns: rolled by how fast its heading is swinging (as vanilla's renderer does, by -1.5x the heading swing).
        float turn = net.minecraft.util.Mth.wrapDegrees((float) (dragon.getLatencyPos(5, partialTick)[0] - dragon.getLatencyPos(10, partialTick)[0]));
        pose.mulPose(Axis.ZP.rotationDegrees(net.minecraft.util.Mth.clamp(-turn * 1.5F, -25.0F, 25.0F) * flight));
        // Its body leans into a climb by itself, and rears where it hangs (DragonMotion): less is left to do here.
        climb = Mth.clamp(climb * 0.7F, -3.2F, 2.4F) * dragon.levelling(partialTick);
        pose.mulPose(Axis.XP.rotationDegrees(climb * 10.0F * flight));
        // A wild dragon (V1-A) has its own model on the same rig, drawn smaller; its drop into the hitbox shrinks with it.
        float s = dragon.renderScale();
        if (s != 1.0F) pose.scale(s, s, s);
        pose.translate(0.0F, -dragon.renderDrop(partialTick), 0.0F);
    }

    /** The Eyrie Dragon's model, or a wild dragon's own (wild_dragon: same rig, its own look and clips). */
    public static class Model extends GeoModel<ClusterDragon> {
        private static final ResourceLocation GEO = EndOverhaul.id("geo/cluster_dragon.geo.json"),
                TEXTURE = EndOverhaul.id("textures/entity/cluster_dragon.png"),
                ANIMATIONS = EndOverhaul.id("animations/cluster_dragon.animation.json"),
                WILD_GEO = EndOverhaul.id("geo/wild_dragon.geo.json"),
                WILD_TEXTURE = EndOverhaul.id("textures/entity/wild_dragon.png"),
                WILD_ANIMATIONS = EndOverhaul.id("animations/wild_dragon.animation.json");
        /** Its look by age (docs/20): paler while young, darker and scarred when old (scripts/dragon-age-textures.py). */
        private static final ResourceLocation[] AGED = {EndOverhaul.id("textures/entity/dragon_age/cluster_dragon_young.png"), TEXTURE,
                EndOverhaul.id("textures/entity/dragon_age/cluster_dragon_old.png")},
                WILD_AGED = {EndOverhaul.id("textures/entity/dragon_age/wild_dragon_young.png"), WILD_TEXTURE,
                        EndOverhaul.id("textures/entity/dragon_age/wild_dragon_old.png")};

        private static final DragonPoser<io.github.rowena151.endoverhaul.anim.motion.DragonMotion.Now> SOVEREIGN = DragonPoser.dragon("cluster_dragon", ANIMATIONS, ClusterDragon.SOVEREIGN, 0.13F, 1),
                RAGWING = DragonPoser.dragon("wild_dragon", WILD_ANIMATIONS, ClusterDragon.RAGWING, 0.10F, 1);

        private final GroundFollow<ClusterDragon> ground = new GroundFollow<ClusterDragon>(GroundRig.DRAGON).standing(d -> d.getPhaseManager().getCurrentPhase().isSitting()).sized(ClusterDragon::renderScale)
                .facing((d, partial) -> 180 + (float) d.getLatencyPos(7, partial)[0]);

        @Override
        public ResourceLocation getModelResource(ClusterDragon dragon) {
            return dragon.isWild() ? WILD_GEO : GEO;
        }

        @Override
        public ResourceLocation getTextureResource(ClusterDragon dragon) {
            return (dragon.isWild() ? WILD_AGED : AGED)[dragon.ageLook()];
        }

        @Override
        public ResourceLocation getAnimationResource(ClusterDragon dragon) {
            return dragon.isWild() ? WILD_ANIMATIONS : ANIMATIONS;
        }

        @Override
        public void setCustomAnimations(ClusterDragon e, long instanceId, software.bernie.geckolib.animation.AnimationState<ClusterDragon> state) {
            super.setCustomAnimations(e, instanceId, state);
            (e.isWild() ? RAGWING : SOVEREIGN).pose(this, e, instanceId, e.motion(state.getPartialTick()), e.motionCalls());
            LifeLayer.apply(this, e, instanceId, state, e.isWild() ? "wild_dragon" : "cluster_dragon");
            // Its wings sweep back and fold toward the perch pose while a probe has them tucked (dragonCollision.wingTuckSpan).
            float t = e.tuck(state.getPartialTick());
            if (t > 0.001F) {
                tuck("wing_arm_left", 25.0F * t, 45.0F * t, 0.0F);
                tuck("wing_arm_right", 25.0F * t, -45.0F * t, 0.0F);
                tuck("wing_fore_left", 0.0F, 0.0F, 90.0F * t);
                tuck("wing_fore_right", 0.0F, 0.0F, -90.0F * t);
            }
            ground.pose(this, e, instanceId, state.getPartialTick());
        }

        /** Adds a turn (degrees) to a bone on top of what its clips posed this frame (cleared next frame, as LifeLayer). */
        private void tuck(String bone, float x, float y, float z) {
            getBone(bone).ifPresent(b -> {
                b.updateRotation(b.getRotX() + x * Mth.DEG_TO_RAD, b.getRotY() + y * Mth.DEG_TO_RAD, b.getRotZ() + z * Mth.DEG_TO_RAD);
                b.resetStateChanges();
            });
        }
    }
}
