package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** A sky dragon's catch, drawn crosswise in its jaws so that it goes wherever its head does; the fish's own drawing is left out. */
final class CatchLayer extends GeoRenderLayer<SkyDragon> {
    /** Between the teeth, near the tip of the jaw, in the model's blocks. */
    private static final float UP = 73.5F / 16, OUT = -101F / 16;

    CatchLayer(GeoRenderer<SkyDragon> renderer) {
        super(renderer);
    }

    /** Whether {@code e} is a catch this layer draws. */
    static boolean draws(Entity e) {
        return e instanceof Skyfish && e.getVehicle() instanceof SkyDragon;
    }

    @Override
    public void renderForBone(PoseStack pose, SkyDragon dragon, GeoBone bone, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
            float partialTick, int light, int overlay) {
        Entity fish = dragon.getFirstPassenger();
        if (fish == null || !draws(fish) || !bone.getName().equals("jaw")) return;
        pose.pushPose();
        pose.translate(0, UP, OUT);
        float s = 1 / dragon.renderScale(); // the fish keeps its own size
        pose.scale(s, s, s);
        // GeckoLib draws a passenger the way its mount faces: undo that, then hold it crosswise, struggling
        float struggle = Mth.sin((dragon.tickCount + partialTick) * 0.9F) * 14;
        pose.mulPose(Axis.YP.rotationDegrees(90 + struggle + Mth.rotLerp(partialTick, dragon.yBodyRotO, dragon.yBodyRot)));
        pose.translate(0, -fish.getBbHeight() * 0.5F, 0);
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(fish).render(fish, fish.getYRot(), partialTick, pose, buffers, light);
        pose.popPose();
    }
}
