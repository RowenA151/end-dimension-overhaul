package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.overcharge.GoldenChorus;
import io.github.rowena151.endoverhaul.overcharge.Overcharge;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The Overcharge shimmer (T16): vanilla's glint passes (same shaders, same scrolling, same additive blend) over a
 * violet-and-gold banded texture, so an overcharged tool, armour piece, food or potion reads at a glance. Each is a
 * fixed buffer (registered in {@link OverchargeClient}), as vanilla's glints are, so it draws in the same batch.
 */
public final class OverchargeRenderTypes {
    private OverchargeRenderTypes() {}

    public static final ResourceLocation ITEM_TEXTURE = EndOverhaul.id("textures/misc/overcharge_glint_item.png");
    public static final ResourceLocation ENTITY_TEXTURE = EndOverhaul.id("textures/misc/overcharge_glint_entity.png");

    public static final RenderType GLINT = RenderType.create("endoverhaul_overcharge_glint", DefaultVertexFormat.POSITION_TEX,
            VertexFormat.Mode.QUADS, 1536, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_GLINT_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(ITEM_TEXTURE, true, false))
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.EQUAL_DEPTH_TEST)
                    .setTransparencyState(RenderStateShard.GLINT_TRANSPARENCY)
                    .setTexturingState(RenderStateShard.GLINT_TEXTURING)
                    .createCompositeState(false));

    public static final RenderType GLINT_TRANSLUCENT = RenderType.create("endoverhaul_overcharge_glint_translucent", DefaultVertexFormat.POSITION_TEX,
            VertexFormat.Mode.QUADS, 1536, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_GLINT_TRANSLUCENT_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(ITEM_TEXTURE, true, false))
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.EQUAL_DEPTH_TEST)
                    .setTransparencyState(RenderStateShard.GLINT_TRANSPARENCY)
                    .setTexturingState(RenderStateShard.GLINT_TEXTURING)
                    .setOutputState(RenderStateShard.ITEM_ENTITY_TARGET)
                    .createCompositeState(false));

    public static final RenderType ARMOR_GLINT = RenderType.create("endoverhaul_overcharge_armor_glint", DefaultVertexFormat.POSITION_TEX,
            VertexFormat.Mode.QUADS, 1536, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_ARMOR_ENTITY_GLINT_SHADER)
                    .setTextureState(new RenderStateShard.TextureStateShard(ENTITY_TEXTURE, true, false))
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.EQUAL_DEPTH_TEST)
                    .setTransparencyState(RenderStateShard.GLINT_TRANSPARENCY)
                    .setTexturingState(RenderStateShard.ENTITY_GLINT_TEXTURING)
                    .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
                    .createCompositeState(false));

    /** Whether {@code stack} shows the shimmer: an Overcharge still holding uses, or a fruit-overcharged food or potion. */
    public static boolean shimmers(ItemStack stack) {
        return !stack.isEmpty() && (Overcharge.charged(stack) || GoldenChorus.overcharged(stack));
    }
}
