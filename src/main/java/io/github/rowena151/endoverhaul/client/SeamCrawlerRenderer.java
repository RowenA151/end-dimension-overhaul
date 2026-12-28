package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.crawler.ChainboundCrawler;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * The hunting Crawlers (GeckoLib, redesigned 2026-12-22), one renderer and a model each over the same bones: the Seam
 * Crawler, a gaunt body slung between high needle legs, violet slits for a face; the Chime Crawler, heavy and round with
 * crystals on its back; the Chainbound Crawler, low under its plates with a trailing chain and one green Eye
 * (scripts/models/seam_crawler.py, chime_crawler.py, chainbound_crawler.py). A hatchling's size comes from its scale.
 */
public class SeamCrawlerRenderer<T extends SeamCrawler> extends GeoEntityRenderer<T> implements QuickCubes<T> {
    private final GroundFollow<T> ground = new GroundFollow<T>(GroundRig.HUNTER).climbing(SeamCrawler::isClimbing, c -> c.isClimbing() && c.getY() - c.yOld < -0.05);

    private SeamCrawlerRenderer(EntityRendererProvider.Context ctx, String model) {
        this(ctx, new NamedGeoModel<>(model));
    }

    private SeamCrawlerRenderer(EntityRendererProvider.Context ctx, NamedGeoModel<T> model) {
        super(ctx, model);
        addRenderLayer(new MaskGlowLayer<>(this));
        ground.on(model);
        shadowRadius = 0.7F;
    }

    public SeamCrawlerRenderer(EntityRendererProvider.Context ctx) {
        this(ctx, "seam_crawler");
    }

    public static SeamCrawlerRenderer<ChainboundCrawler> chainbound(EntityRendererProvider.Context ctx) {
        return new SeamCrawlerRenderer<>(ctx, new NamedGeoModel<ChainboundCrawler>("chainbound_crawler") {
            @Override
            public void setCustomAnimations(ChainboundCrawler c, long instanceId, software.bernie.geckolib.animation.AnimationState<ChainboundCrawler> state) {
                super.setCustomAnimations(c, instanceId, state);
                getBone("chain_2").ifPresent(b -> { // thrown, it is out there (chain/ChainShot): only its first link stays on it
                    b.setHidden(c.chainOut());
                    b.setChildrenHidden(c.chainOut());
                });
            }
        });
    }

    public static SeamCrawlerRenderer<io.github.rowena151.endoverhaul.under.ChimeCrawler> chime(EntityRendererProvider.Context ctx) {
        return new SeamCrawlerRenderer<>(ctx, "chime_crawler");
    }

    @Override
    protected void applyRotations(T crawler, com.mojang.blaze3d.vertex.PoseStack pose, float age, float yaw, float partial, float scale) {
        ground.lean(crawler, getInstanceId(crawler), pose, age, yaw, partial);
        super.applyRotations(crawler, pose, age, yaw, partial, scale);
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
