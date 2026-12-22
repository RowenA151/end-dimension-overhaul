package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.motion.SerpentMotion;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** The Wyrm (scripts/models/wyrm.py), posed by {@link DragonPoser}: its long body goes where its head went. */
public class WyrmRenderer extends GeoEntityRenderer<Wyrm> implements QuickCubes<Wyrm> {
    public WyrmRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        shadowRadius = 0.5F;
        addRenderLayer(new GlowLayer<>(this, io.github.rowena151.endoverhaul.config.LookConfig.WYRM_GLOW::get));
        addRenderLayer(new MawLight(this));
    }

    private static final class Model extends NamedGeoModel<Wyrm> {
        private static final DragonPoser<SerpentMotion.Now> POSER = DragonPoser.serpent(Wyrm.MODEL, EndOverhaul.id("animations/" + Wyrm.MODEL + ".animation.json"), Wyrm.NATURE, 0.08F);

        Model() {
            super(Wyrm.MODEL);
        }

        @Override
        public void setCustomAnimations(Wyrm wyrm, long instanceId, AnimationState<Wyrm> state) {
            POSER.pose(this, wyrm, instanceId, wyrm.motion(state.getPartialTick()), wyrm.motionCalls());
            super.setCustomAnimations(wyrm, instanceId, state);
        }
    }

    @Override
    protected float getDeathMaxRotation(Wyrm entity) {
        return 0.0F; // its death clip lays it down
    }
}
