package io.github.rowena151.endfilm;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import traben.entity_model_features.EMFAnimationApi;

/** Entity Model Features moves a model for a resource pack after the game has: the acting goes on last. Only loaded with it. */
final class PackHook {
    private PackHook() {}

    static void register() {
        try {
            EMFAnimationApi.registerAnimationHook(new EMFAnimationApi.EMFAnimationHook() {
                @Override
                public void onAnimationEnd(AnimationContext ctx, boolean paused) {
                    if (Acting.now == null || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(Acting.now.entity) instanceof LivingEntityRenderer<?, ?> r)) return;
                    if (r.getModel() instanceof HumanoidModel<?> m && ctx.animatingModelRoot().getAllVanillaPartsEMF().contains(m.body)) Acting.lay(m);
                }
            });
        } catch (Exception e) {
            throw new IllegalStateException("Entity Model Features took no animation hook", e);
        }
    }
}
