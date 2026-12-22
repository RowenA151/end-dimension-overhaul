package io.github.rowena151.endoverhaul.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.rowena151.endoverhaul.client.TallCull;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Turning the head makes vanilla ask of every section it could reach whether it is in view, and the End is so tall that this
 * was the dearest part of a dragon fight's frames. In the End {@link TallCull} gives the same list for less.
 */
@Mixin(SectionOcclusionGraph.class)
public abstract class SectionGraphTallMixin {
    @Shadow private ViewArea viewArea;

    /** Nothing left for vanilla's own loop. */
    @Unique private static final LinkedHashSet<Object> ENDOVERHAUL$NONE = new LinkedHashSet<>();

    @ModifyExpressionValue(method = "addSectionsInFrustum", require = 0, at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/SectionOcclusionGraph$GraphStorage;renderSections:Ljava/util/LinkedHashSet;"))
    private LinkedHashSet<?> endoverhaul$tall(LinkedHashSet<?> nodes, @Local(argsOnly = true) Frustum view, @Local(argsOnly = true) List<SectionRenderDispatcher.RenderSection> out) {
        return TallCull.fill(view, nodes, viewArea, out) ? ENDOVERHAUL$NONE : nodes;
    }
}
