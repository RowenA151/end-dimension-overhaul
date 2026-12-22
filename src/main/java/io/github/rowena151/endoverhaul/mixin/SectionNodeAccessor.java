package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The chunk section of a node in the occlusion graph (its class can't be named from here). */
@Mixin(targets = "net.minecraft.client.renderer.SectionOcclusionGraph$Node")
public interface SectionNodeAccessor {
    @Accessor("section")
    SectionRenderDispatcher.RenderSection endoverhaul$section();
}
