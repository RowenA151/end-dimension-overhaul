package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.motion.SerpentMotion;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Elder Wyrm (scripts/models/elder_wyrm.py), posed by {@link DragonPoser}: its long body goes where its head went. */
public class ElderWyrmRenderer extends GeoEntityRenderer<ElderWyrm> implements QuickCubes<ElderWyrm> {
    public ElderWyrmRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        shadowRadius = 1.1F;
        addRenderLayer(new GlowLayer<>(this, io.github.rowena151.endoverhaul.config.LookConfig.WYRM_GLOW::get));
    }

    private static final class Model extends NamedGeoModel<ElderWyrm> {
        private static final DragonPoser<SerpentMotion.Now> POSER = DragonPoser.serpent(ElderWyrm.MODEL, EndOverhaul.id("animations/" + ElderWyrm.MODEL + ".animation.json"), ElderWyrm.NATURE, 0.12F);

        Model() {
            super(ElderWyrm.MODEL);
        }

        @Override
        public void setCustomAnimations(ElderWyrm wyrm, long instanceId, AnimationState<ElderWyrm> state) {
            POSER.pose(this, wyrm, instanceId, wyrm.motion(state.getPartialTick()), wyrm.motionCalls());
            super.setCustomAnimations(wyrm, instanceId, state);
        }
    }

    @Override
    protected float getDeathMaxRotation(ElderWyrm entity) {
        return 0.0F; // its death clip lays it down
    }
}
