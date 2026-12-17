package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.crawler.ChainboundCrawler;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * A Seam Crawler's final model (GeckoLib): a flat body the colour of end stone in shadow on six long legs jointed
 * twice, too thin for its size; no eyes, a row of faint violet slits along its front (glowing). A hatchling's size
 * comes from its scale attribute. A Chainbound Crawler wears its own geo and skin (scripts/models/chainbound_crawler.py:
 * plate, collar, trailing chain, one green Eye) over the same bones, so it plays the Seam Crawler's clips.
 */
public class SeamCrawlerRenderer<T extends SeamCrawler> extends GeoEntityRenderer<T> {
    private SeamCrawlerRenderer(EntityRendererProvider.Context ctx, String geo) {
        super(ctx, new NamedGeoModel<>("seam_crawler", geo, geo, false));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        shadowRadius = 0.7F;
    }

    public SeamCrawlerRenderer(EntityRendererProvider.Context ctx) {
        this(ctx, "seam_crawler");
    }

    public static SeamCrawlerRenderer<ChainboundCrawler> chainbound(EntityRendererProvider.Context ctx) {
        return new SeamCrawlerRenderer<>(ctx, "chainbound_crawler");
    }

    @Override
    protected float getShadowRadius(T crawler) {
        return super.getShadowRadius(crawler) * crawler.getScale(); // a hatchling's is small
    }

    @Override
    protected float getDeathMaxRotation(T crawler) {
        return 0.0F; // it flips over by its own death animation
    }
}
