package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * A Seam Crawler's final model (GeckoLib): a flat body the colour of end stone in shadow on six long legs jointed
 * twice, too thin for its size; no eyes, a row of faint violet slits along its front (glowing). A hatchling's size
 * comes from its scale attribute.
 */
public class SeamCrawlerRenderer extends GeoEntityRenderer<SeamCrawler> {
    public SeamCrawlerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new NamedGeoModel<>("seam_crawler"));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        shadowRadius = 0.7F;
    }

    @Override
    protected float getShadowRadius(SeamCrawler crawler) {
        return super.getShadowRadius(crawler) * crawler.getScale(); // a hatchling's is small
    }

    @Override
    protected float getDeathMaxRotation(SeamCrawler crawler) {
        return 0.0F; // it flips over by its own death animation
    }
}
