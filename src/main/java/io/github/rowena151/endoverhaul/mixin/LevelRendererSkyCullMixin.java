package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.client.Starveil;
import io.github.rowena151.endoverhaul.client.TallCull;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Starveil (docs/22): from under the veil, the End's sky sections (at or above {@code skyLayer.biomeBottom}) are not
 * drawn, so the sky layer can't be seen through the cylindrical fog. Optional: under a renderer that replaces this one
 * (Sodium) it does nothing: {@link SodiumSkyCullMixin} does the same there.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererSkyCullMixin {
    @Shadow @Final private ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;

    /** What the list was when the sky was last taken out: as long again, and filled without the sky ({@link TallCull}), it needs no second look. */
    @Unique private int endoverhaul$size = -1, endoverhaul$cut;

    @Inject(method = "setupRender", at = @At("TAIL"), require = 0)
    private void endoverhaul$cullSky(Camera camera, Frustum frustum, boolean captured, boolean spectator, CallbackInfo ci) {
        int cut = Starveil.cullFrom(camera);
        if (cut == Integer.MAX_VALUE) {
            endoverhaul$size = -1;
            return;
        }
        if (cut == endoverhaul$cut && visibleSections.size() == endoverhaul$size && TallCull.leftOut(cut)) return;
        visibleSections.removeIf(s -> s.getOrigin().getY() >= cut);
        endoverhaul$size = visibleSections.size();
        endoverhaul$cut = cut;
    }
}
