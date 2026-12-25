package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * The Vaulter (GeckoLib, scripts/models/vaulter.py): a pale chorus-husk inchworm. The end-rod nubs along its spine are
 * its charge meter: an emissive layer with as many nubs lit as the synced charge allows, tail to head, and its seam.
 */
public class VaulterRenderer extends GeoEntityRenderer<Vaulter> implements QuickCubes<Vaulter> {
    /** The bones the arch bends (scripts/models/vaulter.py). */
    private static final String[] ARCH_BONES = {"seg_mid", "seg_f1", "seg_f2", "seg_f3", "head", "seg_b1", "seg_b2", "seg_b3", "tail"};
    /** The share of its rearing up in a leap that shows with a rider on its back, and to that rider in first person. */
    private static final float RIDDEN_REAR = 0.4F, FIRST_PERSON_REAR = 0.15F;
    /** The bones a leap rears: its arch, and the root they hang from. */
    private static final String[] REAR_BONES = {"root", "seg_mid", "seg_f1", "seg_f2", "seg_f3", "head", "seg_b1", "seg_b2", "seg_b3", "tail"};
    /** The legs that keep its ends level under the arch as it inches. */
    private static final String[] LEG_BONES = {"leg_head", "leg_seg_f3", "leg_seg_b3", "leg_tail"};
    private static final ResourceLocation[] NUBS = new ResourceLocation[Vaulter.NUBS + 1];

    static {
        for (int k = 0; k <= Vaulter.NUBS; k++) NUBS[k] = EndOverhaul.id("textures/entity/vaulter_nubs_" + k + ".png");
    }

    public VaulterRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("vaulter") {
            @Override
            public void setCustomAnimations(Vaulter v, long id, AnimationState<Vaulter> state) {
                super.setCustomAnimations(v, id, state);
                if (v.phase() != Vaulter.RISING || !v.isVehicle()) return;
                // Alone it rears nearly upright as it leaps (the clip, and the life layer's climb on top). Ridden, that
                // stood its body between its rider and the way ahead: it keeps its back under them.
                easePitch(riddenInFirstPerson(v) ? FIRST_PERSON_REAR : RIDDEN_REAR, REAR_BONES);
            }

            @Override
            protected void beforeLife(Vaulter v, AnimationState<Vaulter> state) {
                // The charge clip holds the full arch; drawn part way, it is that pose scaled by the charge (before the
                // life layer, so its look and sway are not scaled with it).
                if (v.phase() != Vaulter.GROUND || v.isInSittingPose()) return;
                float hump = v.hump(state.getPartialTick());
                boolean charging = v.charge() > 0;
                if (!charging && hump > 0.99F) return;
                flatten(charging ? v.arch(state.getPartialTick()) : hump, ARCH_BONES);
                flatten(hump, LEG_BONES);
            }

            /** Keeps {@code k} of these bones' bend, and of the lift that goes with it (a flatter arch is a little higher for its bend). */
            private void flatten(float k, String... bones) {
                for (String name : bones)
                    getBone(name).ifPresent(b -> {
                        b.setRotX(b.getRotX() * k);
                        if (name.equals("seg_mid")) b.setPosY(b.getPosY() * k * (1.2F - 0.2F * k));
                        b.resetStateChanges(); // the next Vaulter drawn shares these bones: its clip must still reset them
                    });
            }
        });
        addRenderLayer(new NubLayer(this));
        addRenderLayer(new SaddleLayer<>(this, "vaulter"));
        shadowRadius = 0.9F;
        new GroundFollow<Vaulter>(GroundRig.VAULTER).on((NamedGeoModel<Vaulter>) getGeoModel());
    }

    private static boolean riddenInFirstPerson(Vaulter v) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() == v && mc.options.getCameraType().isFirstPerson();
    }

    @Override
    public void preRender(PoseStack pose, Vaulter v, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender,
            float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, v, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        if (!isReRender && v.isBaby()) pose.scale(0.5F, 0.5F, 0.5F);
    }

    @Override
    protected float getDeathMaxRotation(Vaulter v) {
        return 0.0F; // it rolls over by its own death animation
    }

    private static final class NubLayer extends GeoRenderLayer<Vaulter> {
        NubLayer(GeoRenderer<Vaulter> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, Vaulter v, BakedGeoModel model, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
                float partialTick, int light, int overlay) {
            if (v.isInvisible()) return;
            RenderType glow = GlowTypes.added(NUBS[v.isBaby() ? 0 : v.litNubs()]);
            getRenderer().reRender(model, pose, buffers, v, glow, buffers.getBuffer(glow), partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        }
    }
}
