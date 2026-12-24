package io.github.rowena151.endoverhaul.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.client.GlowTypes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import traben.entity_texture_features.ETFApi;

/**
 * Entity Texture Features (optional, client): ETF swaps a mob's texture for its random variant on any renderer, our
 * GeckoLib ones included, but draws emissive {@code _e} layers only on vanilla models (its hook is ModelPart). This
 * layer, added to every GeckoLib renderer of ours when ETF is installed, asks ETF for the emissive texture of the
 * variant the mob wears now and draws the model again with it, full bright, as ETF would. Mobs with a GeckoLib
 * glowmask get no {@code _e} in our pack (their glowmask varies with them instead), so nothing glows twice. Only
 * class-loaded when ETF is present ({@code EndOverhaulClient.addLayers} checks {@code ModList} first).
 */
public final class EtfGlowLayer<T extends GeoAnimatable> extends GeoRenderLayer<T> {
    private static boolean broken;

    private EtfGlowLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    /** Adds the layer to every GeckoLib renderer of an entity type of ours. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void addTo(EntityRenderersEvent.AddLayers e) {
        for (var type : BuiltInRegistries.ENTITY_TYPE) {
            if (!BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(EndOverhaul.MODID)) continue;
            if (e.getRenderer(type) instanceof GeoEntityRenderer r) r.addRenderLayer(new EtfGlowLayer<>(r));
        }
    }

    @Override
    public void render(PoseStack pose, T animatable, BakedGeoModel model, RenderType renderType, MultiBufferSource buffers,
            VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (broken || !(animatable instanceof Entity entity) || entity.isInvisible()) return;
        ResourceLocation emissive;
        try {
            emissive = ETFApi.getCurrentETFEmissiveTextureOfEntityOrNull(entity, getTextureResource(animatable));
        } catch (LinkageError | RuntimeException ex) {
            // An ETF without this API (or a changed one): stop asking, keep rendering without the glow.
            broken = true;
            EndOverhaul.LOGGER.warn("Entity Texture Features emissive layers unavailable for GeckoLib mobs: {}", ex.toString());
            return;
        }
        if (emissive == null) return;
        RenderType glow = GlowTypes.added(emissive);
        getRenderer().reRender(model, pose, buffers, animatable, glow, buffers.getBuffer(glow), partialTick,
                LightTexture.FULL_BRIGHT, overlay, getRenderer().getRenderColor(animatable, partialTick, light).argbInt());
    }
}
