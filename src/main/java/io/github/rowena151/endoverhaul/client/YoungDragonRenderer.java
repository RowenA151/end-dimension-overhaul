package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * An Eyas, a young dragon (docs/20), drawn small ({@code youngDragons.renderScale}), posed by {@link DragonPoser}. In flight the model is lowered as the
 * Eyrie dragon's is, so its body sits on its box.
 */
public class YoungDragonRenderer extends GeoEntityRenderer<YoungDragon> implements QuickCubes<YoungDragon> {
    public YoungDragonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        shadowRadius = 0.0F;
        addRenderLayer(new GlowLayer<>(this, io.github.rowena151.endoverhaul.config.LookConfig.DRAGON_GLOW::get)); // its eyes
    }

    private static final class Model extends NamedGeoModel<YoungDragon> {
        private static final DragonPoser<io.github.rowena151.endoverhaul.anim.motion.DragonMotion.Now> POSER = DragonPoser.dragon(YoungDragon.MODEL, EndOverhaul.id("animations/" + YoungDragon.MODEL + ".animation.json"), YoungDragon.NATURE, 0.07F, 1.7F);

        Model() {
            super(YoungDragon.MODEL);
            new GroundFollow<YoungDragon>(GroundRig.DRAGON).standing(YoungDragon::isPerched).sized(YoungDragon::renderScale).on(this);
        }

        private static final net.minecraft.resources.ResourceLocation VEIL = EndOverhaul.id("textures/entity/veilwing_eyas.png");

        @Override
        public net.minecraft.resources.ResourceLocation getTextureResource(YoungDragon dragon) {
            return dragon.isVeil() ? VEIL : super.getTextureResource(dragon);
        }

        @Override
        public void setCustomAnimations(YoungDragon dragon, long instanceId, AnimationState<YoungDragon> state) {
            POSER.pose(this, dragon, instanceId, dragon.motion(state.getPartialTick()), dragon.motionCalls());
            super.setCustomAnimations(dragon, instanceId, state);
        }
    }

    @Override
    protected void applyRotations(YoungDragon dragon, PoseStack pose, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(dragon, pose, ageInTicks, rotationYaw, partialTick, nativeScale);
        float s = dragon.renderScale();
        pose.scale(s, s, s);
        pose.translate(0.0F, -dragon.renderDrop(partialTick), 0.0F);
    }

    @Override
    protected float getDeathMaxRotation(YoungDragon dragon) {
        return 0.0F; // its death clip lays it down
    }
}
