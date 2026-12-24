package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * The two ways a creature's glow is drawn, as vanilla's and GeckoLib's are but without putting the sides in order first,
 * far to near. That sorting was a sixth of what the End cost the processor in a frame (2026-12-24), and no pixel hangs
 * on it: light that is added comes to the same sum in any order, and of sides that are not see-through the depth test
 * keeps the nearest (two that lie in one plane are drawn in the model's order). ETF swaps variants in only by {@link RenderType#eyes}
 * itself, so another pack's variants of an added texture don't show; ours has none of those.
 */
public final class GlowTypes {
    private GlowTypes() {}

    /** {@link RenderType#eyes}: its light is added to what is there. */
    private static final Function<ResourceLocation, RenderType> ADDED = Util.memoize(texture -> RenderType.create("eyes", DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS, 1536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_EYES_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
                    .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false)));

    /** GeckoLib's {@code geo_glowing_layer}, for a mask with nothing see-through in it. */
    private static final Function<ResourceLocation, RenderType> SOLID = Util.memoize(mask -> RenderType.create("geo_glowing_layer", DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS, 1536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(mask, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setOverlayState(RenderStateShard.OVERLAY)
                    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                    .createCompositeState(false)));

    public static RenderType added(ResourceLocation texture) {
        return ADDED.apply(texture);
    }

    static RenderType solid(ResourceLocation mask) {
        return SOLID.apply(mask);
    }
}
