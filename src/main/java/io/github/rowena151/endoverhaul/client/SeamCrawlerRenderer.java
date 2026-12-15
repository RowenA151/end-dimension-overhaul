package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * A Seam Crawler: the spider's model squashed flat and stretched long and thin, in end stone in shadow, with a row of
 * faint violet slits for eyes (its own glow layer in place of the spider's red eyes). A GeckoLib model can replace it.
 */
public class SeamCrawlerRenderer extends SpiderRenderer<SeamCrawler> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("textures/entity/seam_crawler.png");
    private static final RenderType EYES = RenderType.eyes(EndOverhaul.id("textures/entity/seam_crawler_eyes.png"));

    public SeamCrawlerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        layers.clear(); // the spider's red eyes
        addLayer(new EyesLayer<SeamCrawler, SpiderModel<SeamCrawler>>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
        shadowRadius = 0.7F;
    }

    @Override
    protected void scale(SeamCrawler crawler, PoseStack pose, float partialTick) {
        pose.scale(0.95F, 0.65F, 1.15F); // flat, long, too thin for its size
    }

    @Override
    public ResourceLocation getTextureLocation(SeamCrawler crawler) {
        return TEXTURE;
    }
}
