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

/** A sky dragon's catch, drawn crosswise in its jaws so that it goes wherever its head does, then thrown up over
 * them, turning, caught again end on and gone down its throat ({@code toss_gulp}); the fish's own drawing is left out. */
final class CatchLayer extends GeoRenderLayer<SkyDragon> {
    /** Between the teeth, near the tip of the jaw, in the model's blocks; and at the root of its tongue. */
    private static final float UP = 77F / 16, OUT = -113F / 16, THROAT = -86F / 16;

    private static final float HELD = 1.4F;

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
        float t = dragon.tossed(partialTick);
        if (t < 0 || t > SkyDragon.GONE + 20) t = -1; // it only holds it
        else if (t >= SkyDragon.GONE) return;
        float fly = Mth.clamp((t - SkyDragon.RELEASE) / (SkyDragon.CAUGHT - SkyDragon.RELEASE), 0, 1), down = Mth.clamp((t - SkyDragon.CAUGHT) / (SkyDragon.GONE - SkyDragon.CAUGHT), 0, 1);
        pose.pushPose();
        // up from its jaws in the world's own up, whichever way its head points
        if (fly > 0 && fly < 1) pose.last().pose().m31(pose.last().pose().m31() + (float) io.github.rowena151.endoverhaul.config.SkyLifeConfig.tossHeight() * 4 * fly * (1 - fly));
        pose.translate(0, UP, Mth.lerp(down, OUT, THROAT));
        float s = 1 / dragon.renderScale(); // the fish keeps its own size, or a little more: it has to be seen in jaws this long
        s *= HELD;
        s *= 1 - 0.72F * down * down; // folded up small on its way down
        pose.scale(s, s, s);
        // GeckoLib draws a passenger the way its mount faces: undo that, then hold it crosswise, struggling
        float struggle = Mth.sin((dragon.tickCount + partialTick) * 0.9F) * 14 * (1 - fly), turned = fly * fly * (3 - 2 * fly);
        pose.mulPose(Axis.XP.rotationDegrees(360 * turned));
        pose.mulPose(Axis.YP.rotationDegrees(90 * (1 - turned) + struggle + Mth.rotLerp(partialTick, dragon.yBodyRotO, dragon.yBodyRot)));
        pose.translate(0, -fish.getBbHeight() * 0.5F, 0);
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(fish).render(fish, fish.getYRot(), partialTick, pose, buffers, light);
        pose.popPose();
    }
}
