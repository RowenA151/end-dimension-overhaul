package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import net.minecraft.client.model.EndermiteModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * A Chorus Crawler: vanilla's segmented endermite body in a popped-chorus husk, its joints glowing faintly violet,
 * swollen and glowing brighter when full. A nymph is half size and pale.
 */
public class ChorusCrawlerRenderer extends MobRenderer<ChorusCrawler, EndermiteModel<ChorusCrawler>> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/chorus_crawler.png");
    private static final ResourceLocation NYMPH = EndOverhaul.id("textures/entity/chorus_crawler_nymph.png");
    private static final ResourceLocation GLOW = EndOverhaul.id("textures/entity/chorus_crawler_glow.png");
    private static final ResourceLocation GLOW_FULL = EndOverhaul.id("textures/entity/chorus_crawler_glow_full.png");

    public ChorusCrawlerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new EndermiteModel<>(ctx.bakeLayer(ModelLayers.ENDERMITE)), 0.3F);
        addLayer(new Glow(this));
    }

    @Override
    protected float getFlipDegrees(ChorusCrawler e) {
        return 180.0F;
    }

    @Override
    protected void scale(ChorusCrawler e, PoseStack pose, float partialTick) {
        float s = e.isBaby() ? 0.55F : 1.0F;
        if (e.isFull()) pose.scale(s * 1.2F, s * 1.15F, s * 1.05F);
        else pose.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(ChorusCrawler e) {
        return e.isBaby() ? NYMPH : TEXTURE;
    }

    private static class Glow extends RenderLayer<ChorusCrawler, EndermiteModel<ChorusCrawler>> {
        Glow(RenderLayerParent<ChorusCrawler, EndermiteModel<ChorusCrawler>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ChorusCrawler e, float limbSwing, float limbSwingAmount, float partialTick,
                float ageInTicks, float netHeadYaw, float headPitch) {
            if (e.isInvisible()) return;
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(e.isFull() ? GLOW_FULL : GLOW));
            getParentModel().renderToBuffer(pose, vc, 0xF00000, OverlayTexture.NO_OVERLAY);
        }
    }
}
