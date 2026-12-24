package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.texture.AutoGlowingTexture;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * GeckoLib's layer for {@code <texture>_glowmask.png}, with the same picture for less: only the sides that the mask has
 * something on are drawn (often a pair of eyes out of a whole body), and they are put in order only for a mask that is
 * see-through somewhere ({@link GlowTypes}).
 */
public class MaskGlowLayer<T extends GeoAnimatable> extends AutoGlowingGeoLayer<T> {
    public MaskGlowLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack pose, T animatable, BakedGeoModel model, @Nullable RenderType type, MultiBufferSource buffers, @Nullable VertexConsumer buffer,
            float partialTick, int light, int overlay) {
        RenderType glow = getRenderType(animatable, buffers);
        if (glow == null) return;
        ResourceLocation base = getTextureResource(animatable), mask = AutoGlowingTexture.getEmissiveResource(base);
        int colour = colour(animatable, partialTick, light);
        if (colour >>> 24 == 0xFF && glow == AutoGlowingTexture.getRenderType(base) && QuickCubes.solidMask(mask)) glow = GlowTypes.solid(mask);
        QuickCubes.onlyMasked(mask);
        try {
            getRenderer().reRender(model, pose, buffers, animatable, glow, buffers.getBuffer(glow), partialTick, LightTexture.FULL_SKY, overlay, colour);
        } finally {
            QuickCubes.everySide();
        }
    }

    protected int colour(T animatable, float partialTick, int light) {
        return getRenderer().getRenderColor(animatable, partialTick, light).argbInt();
    }
}
