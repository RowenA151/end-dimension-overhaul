package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.mount.MountMath;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Void Drifter's final model (GeckoLib), translucent so the void shows through; the large kind is three times the size. */
public class VoidDrifterRenderer extends GeoEntityRenderer<VoidDrifter> implements QuickCubes<VoidDrifter> {
    public VoidDrifterRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("void_drifter", "void_drifter", true) {
            @Override
            public void setCustomAnimations(VoidDrifter d, long id, AnimationState<VoidDrifter> state) {
                super.setCustomAnimations(d, id, state);
                // The falling clip is a nose-dive. Under riders a fall is a glide, and nose down its tail stood between
                // them and the camera: it stays near level, and tips over as they dive.
                double drop = d.yo - d.getY();
                if (d.isVehicle() && d.inAir() && drop > 0)
                    easePitch((float) (GLIDE_PITCH + (1.0 - GLIDE_PITCH) * MountMath.share(drop, 0.3, 1.5)), "root");
                // Rearing up in a leap, its head stood between a rider's own eyes and what they leap at.
                else if (d.isVehicle() && d.inAir() && drop < 0 && ownEyes(d)) easePitch(LookConfig.DRIFTER_RIDER_RISE.f(), "root");
                // Nor do its filaments stand up in front of the camera as it sinks: under riders they stream out behind.
                if (d.isVehicle() && d.look().gliding()) easePitch(0.25F, FILAMENTS);
                float partial = state.getPartialTick();
                // Swimming, its whole body slants the way it goes.
                if (d.inWater()) turn("root", -Mth.clamp(d.getViewXRot(partial) * 1.2F, d.isVehicle() ? -RIDDEN_RISE : -SWIM_SLANT, SWIM_SLANT), 0.0F);
                // Its fins: flared a moment (each pair a little after the one before), or folded back for a plunge.
                float tuck = d.look().tuck(partial), flare = LookConfig.DRIFTER_FLARE.f();
                for (int i = 1; i <= 4; i++) {
                    float up = d.look().flare(partial + (1 - i) * 1.5F) * flare - tuck * 14.0F, back = tuck * 38.0F;
                    turn("fin_left_" + i, 0.0F, back, -up); // GeckoLib mirrors x: a left fin lifts by a turn below zero
                    turn("fin_right_" + i, 0.0F, -back, up);
                }
                wings(d, partial, d.look().flare(partial) * flare);
            }

            private static boolean ownEyes(VoidDrifter d) {
                var mc = net.minecraft.client.Minecraft.getInstance();
                return mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() != null && mc.getCameraEntity().getVehicle() == d;
            }

            /**
             * A small wing on each side, under the fins: it swings out from along the body, then its tip after it, a little
             * raised; away it is not drawn. Set outright each frame, for no clip moves it.
             */
            private void wings(VoidDrifter d, float partial, float flare) {
                float out = d.look().wing(partial), size = LookConfig.DRIFTER_WING.f();
                float root = Mth.clamp(out * 1.4F, 0.0F, 1.0F), end = Mth.clamp(out * 1.4F - 0.4F, 0.0F, 1.0F);
                for (int side = 1; side >= -1; side -= 2) {
                    String name = side > 0 ? "fin_wing_left" : "fin_wing_right";
                    wing(name, side, root * size, (1.0F - root) * 70.0F, 8.0F * out + flare * 0.6F, size);
                    wing(name + "_tip", side, end, (1.0F - end) * 60.0F + 8.0F, 6.0F * end + flare * 0.6F, 1.0F);
                }
            }

            private void wing(String bone, int side, float reach, float back, float up, float chord) {
                getBone(bone).ifPresent(b -> {
                    b.setHidden(reach < 0.02F);
                    b.setScaleX(reach);
                    b.setScaleZ(chord);
                    b.setRotY(side * back * Mth.DEG_TO_RAD);
                    b.setRotZ(-side * up * Mth.DEG_TO_RAD);
                });
            }

            private void turn(String bone, float x, float y) {
                turn(bone, x, y, 0.0F);
            }

            private void turn(String bone, float x, float y, float z) {
                if (x == 0 && y == 0 && z == 0) return;
                getBone(bone).ifPresent(b -> {
                    b.setRotX(b.getRotX() + x * Mth.DEG_TO_RAD);
                    b.setRotY(b.getRotY() + y * Mth.DEG_TO_RAD);
                    b.setRotZ(b.getRotZ() + z * Mth.DEG_TO_RAD);
                    b.resetStateChanges(); // as the life layer does, so the clip still resets it next frame
                });
            }
        });
        addRenderLayer(new SaddleLayer<>(this, "void_drifter"));
        addRenderLayer(new GlowLayer<VoidDrifter>(this, LookConfig.DRIFTER_GLOW::get)
                .brighter((d, partial) -> 1.0F + 0.12F * d.fed() + 1.1F * d.look().fedLight(partial))); // its markings, over its dark pool; a berry lights them
    }

    /** The share of its falling pitch a ridden one shows in a level glide. */
    private static final double GLIDE_PITCH = 0.25;
    /** Most degrees its body slants as it swims up or down. */
    private static final float SWIM_SLANT = 35.0F;
    /** As much nose up under a rider: more, and its tail fills the view behind and below them. */
    private static final float RIDDEN_RISE = 12.0F;
    private static final String[] FILAMENTS = {"filament_1_a", "filament_1_b", "filament_2_a", "filament_2_b", "filament_3_a", "filament_3_b"};

    @Override
    public void render(VoidDrifter entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float s = entity.isLarge() ? 3.0F : 1.0F;
        scaleWidth = s;
        scaleHeight = s;
        shadowRadius = entity.isLarge() ? 1.0F : 0.3F;
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    /** It sinks by its own death animation, not vanilla's sideways tip. */
    @Override
    protected float getDeathMaxRotation(VoidDrifter entity) {
        return 0.0F;
    }
}
