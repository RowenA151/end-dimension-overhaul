package io.github.rowena151.endoverhaul.compat;

import com.mojang.logging.LogUtils;
import io.github.rowena151.endoverhaul.client.EndFolkPoses;
import traben.entity_model_features.EMFAnimationApi;

/**
 * Entity Model Features (optional, client): plays the entity animations of packs such as Fresh Animations, which set every
 * part of vanilla's models anew after vanilla has. Its own hook lets our poses go on last, over theirs. Only loaded with it.
 */
public final class EmfPoses {
    private EmfPoses() {}

    public static void register() {
        try {
            EMFAnimationApi.registerAnimationHook(new EMFAnimationApi.EMFAnimationHook() {
                @Override
                public void onAnimationEnd(AnimationContext ctx, boolean paused) {
                    EndFolkPoses.afterPack(ctx.animatingModelRoot().getAllVanillaPartsEMF());
                }
            });
            EndFolkPoses.pack = EMFAnimationApi::isModelAnimatedByEMF;
        } catch (Exception | LinkageError e) {
            // an EMF with another API: the pack's animations play without our poses, as they would without the mod
            LogUtils.getLogger().warn("Entity Model Features took no animation hook: Endermen keep the pack's poses only", e);
        }
    }
}
