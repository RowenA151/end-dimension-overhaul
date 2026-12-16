package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.mount.ChorusSaddleable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * A worn Chorus Saddle (T17): the model drawn again with {@code textures/entity/<model>_saddle.png}, clear but for the
 * seat and girth painted on the saddle bone's faces (scripts/t17-mount-textures.py), as vanilla draws a pig's saddle.
 */
public class SaddleLayer<T extends LivingEntity & GeoAnimatable & ChorusSaddleable> extends GeoRenderLayer<T> {
    private final ResourceLocation texture;

    public SaddleLayer(GeoRenderer<T> renderer, String model) {
        super(renderer);
        this.texture = EndOverhaul.id("textures/entity/" + model + "_saddle.png");
    }

    @Override
    public void render(PoseStack pose, T mount, BakedGeoModel model, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
            float partialTick, int light, int overlay) {
        if (!mount.isChorusSaddled() || mount.isInvisible()) return;
        RenderType saddle = RenderType.entityCutoutNoCull(texture);
        getRenderer().reRender(model, pose, buffers, mount, saddle, buffers.getBuffer(saddle), partialTick, light,
                LivingEntityRenderer.getOverlayCoords(mount, 0.0F), -1);
    }
}
