package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.motion.CrewMotion;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.entity.KeeperCrew;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** The Threshold Keeper's final model (GeckoLib): end stone, chains and the Eye's keystone. */
public class ThresholdKeeperRenderer extends GeoEntityRenderer<ThresholdKeeper> implements QuickCubes<ThresholdKeeper> {
    public ThresholdKeeperRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        shadowRadius = 0.9F;
        addRenderLayer(new Holes(this));
        addRenderLayer(new GlowLayer<>(this, () -> 0.0).of("threshold_keeper_chain").flaring((k, partial) -> k.chainGlow(partial) * LookConfig.GLOW_FLARE.f()));
        addRenderLayer(new GlowLayer<>(this, () -> 0.0).of("threshold_keeper_eye").flaring((k, partial) -> k.eyeGlow(partial) * LookConfig.GLOW_FLARE.f()));
    }

    /** It falls by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(ThresholdKeeper keeper) {
        return 0.0F;
    }

    /** None on the floor it sleeps under. */
    @Override
    protected float getShadowRadius(ThresholdKeeper keeper) {
        return keeper.syncedPhase() == ThresholdKeeper.DORMANT ? 0 : super.getShadowRadius(keeper);
    }

    public static class Model extends GeoModel<ThresholdKeeper> {
        private static final ResourceLocation GEO = EndOverhaul.id("geo/threshold_keeper.geo.json"),
                TEXTURE = EndOverhaul.id("textures/entity/threshold_keeper.png"),
                ANIMATIONS = EndOverhaul.id("animations/threshold_keeper.animation.json");

        private final GroundFollow<ThresholdKeeper> footing = new GroundFollow<ThresholdKeeper>(GroundRig.KEEPER).sized(k -> 1).except(k -> k.syncedPhase() == ThresholdKeeper.DORMANT);

        @Override
        public ResourceLocation getModelResource(ThresholdKeeper keeper) {
            return GEO;
        }

        @Override
        public ResourceLocation getTextureResource(ThresholdKeeper keeper) {
            return TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(ThresholdKeeper keeper) {
            return ANIMATIONS;
        }

        @Override
        public void setCustomAnimations(ThresholdKeeper e, long instanceId, software.bernie.geckolib.animation.AnimationState<ThresholdKeeper> state) {
            super.setCustomAnimations(e, instanceId, state);
            ClipEase.apply(this, e, instanceId, state);
            LifeLayer.apply(this, e, instanceId, state, "threshold_keeper");
            crew(e, state.getPartialTick());
            footing.pose(this, e, instanceId, state.getPartialTick());
            getBone("chain_1").ifPresent(b -> { // thrown, it is out there (chain/ChainShot), not in its hand
                b.setHidden(e.chainThrown());
                b.setChildrenHidden(e.chainThrown());
            });
        }

        /** Its limbs, each moved by one of its crew (anim/motion/CrewMotion). */
        private void crew(ThresholdKeeper e, float partialTick) {
            if (e.isDeadOrDying() || e.syncedPhase() == ThresholdKeeper.DORMANT || !EndOverhaulConfig.animLife()) return;
            float t = (e.tickCount % 24000 + partialTick) / 20F, much = (e.isAggressive() ? 0.45F : 1) * (e.gathering() ? 0 : 1);
            int seed = e.getUUID().hashCode();
            if (e.crew() > 3) turn("upper_arm_left", -13 * much * CrewMotion.jerk(t, seed, CrewMotion.LEFT), 0, -7 * much * Math.abs(CrewMotion.jerk(t, seed, CrewMotion.LEFT)));
            if (e.crew() > 2) turn("upper_arm_right", -11 * much * CrewMotion.jerk(t, seed, CrewMotion.RIGHT), 0, 6 * much * Math.abs(CrewMotion.jerk(t, seed, CrewMotion.RIGHT)));
            if (e.crew() > 0) turn("waist", 0, 4 * much * CrewMotion.jerk(t, seed, CrewMotion.HIPS), 2.5F * much * CrewMotion.jerk(t, seed, CrewMotion.HIPS));
            if (e.slackArm() == KeeperCrew.NONE) return;
            boolean left = e.slackArm() == KeeperCrew.FREE_ARM;
            String side = left ? "_left" : "_right";
            float since = e.slackFor(partialTick) / 20F, slack = CrewMotion.slack(since, e.slackTicks() / 20F), out = left ? 1 : -1;
            // the whole of it sinks to that side; the arm hangs from the shoulder and swings
            turn("chest", 9 * slack, 0, out * 11 * slack);
            turn("head", 8 * slack, out * -14 * slack, 0);
            hang("upper_arm" + side, slack, -9 + CrewMotion.swing(since), out * -11, 0);
            hang("forearm" + side, slack, -4 + 0.6F * CrewMotion.swing(since - 0.12F), 0, 0);
            hang("hand" + side, slack, 0.8F * CrewMotion.swing(since - 0.24F), 0, 0);
            getBone("upper_arm" + side).ifPresent(b -> {
                b.updatePosition(b.getPosX(), b.getPosY() - 2.2F * slack, b.getPosZ());
                b.resetStateChanges();
            });
        }

        private void turn(String bone, float x, float y, float z) {
            if (x == 0 && y == 0 && z == 0) return;
            getBone(bone).ifPresent(b -> {
                b.updateRotation(b.getRotX() + x * Mth.DEG_TO_RAD, b.getRotY() + y * Mth.DEG_TO_RAD, b.getRotZ() + z * Mth.DEG_TO_RAD);
                b.resetStateChanges();
            });
        }

        /** From what its clip has it do towards just hanging there. */
        private void hang(String bone, float slack, float x, float z, float y) {
            getBone(bone).ifPresent(b -> {
                b.updateRotation(Mth.lerp(slack, b.getRotX(), x * Mth.DEG_TO_RAD), Mth.lerp(slack, b.getRotY(), y * Mth.DEG_TO_RAD), Mth.lerp(slack, b.getRotZ(), z * Mth.DEG_TO_RAD));
                b.resetStateChanges();
            });
        }
    }

    /** The broken plates its crew got out through: the model drawn again with nothing on it but the cracks and the dark inside. */
    private static final class Holes extends GeoRenderLayer<ThresholdKeeper> {
        private static final ResourceLocation ONE = EndOverhaul.id("textures/entity/threshold_keeper_broken_1.png"), BOTH = EndOverhaul.id("textures/entity/threshold_keeper_broken_2.png");

        Holes(GeoRenderer<ThresholdKeeper> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, ThresholdKeeper k, BakedGeoModel model, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
            if (k.crew() >= KeeperCrew.ABOARD || k.isInvisible() || type == null) return;
            RenderType holes = RenderType.entityCutoutNoCull(k.crew() == KeeperCrew.ABOARD - 1 ? ONE : BOTH);
            getRenderer().reRender(model, pose, buffers, k, holes, buffers.getBuffer(holes), partialTick, light, overlay, getRenderer().getRenderColor(k, partialTick, light).argbInt());
        }
    }
}
