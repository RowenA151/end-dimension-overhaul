package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.Ingestor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * What a Brewer or an Ingestor was just given, on its way from the hand into it: taken at its front, held a moment, tipped in,
 * and sinking in its brew until nothing is left of it. Timed to the "take_" clips and "eat" ({@code scripts/models/brew_pastimes.py}).
 */
final class TakenItem<T extends EndBrewer> extends GeoRenderLayer<T> {
    /** Ticks, then where it is (pixels above and before the feet; the front is below 0), how big, and how far it is turned over. */
    private static final float[][] SMALL = {{0, 14, -17, 1, 35}, {5, 13.5F, -8.5F, 1, 42}, {15, 13.8F, -7.4F, 1, 30}, {19, 19.5F, -3.5F, 0.95F, 75}, {21, 19, -1, 0.85F, 110}, {24, 13, 0, 0.7F, 170}, {32, 9, 0, 0.6F, 230}, {41, 7.5F, 0, 0, 300}};
    private static final float[][] BIG = {{0, 38, -36, 1.7F, 35}, {9, 49, -18, 1.8F, 45}, {15, 51, -13, 1.8F, 38}, {21, 50.5F, -12, 1.8F, 28}, {26, 65, -5, 1.8F, 100}, {30, 48, 0, 1.6F, 170}, {36, 30, 0, 1.5F, 230}, {42, 25, 0, 1.6F, 270}};

    TakenItem(GeoRenderer<T> renderer) {
        super(renderer);
    }

    @Override
    public void renderForBone(PoseStack pose, T brewer, GeoBone bone, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (!"body".equals(bone.getName())) return;
        ItemStack what = brewer.taken();
        if (what.isEmpty() || brewer.overfull()) return;
        float[][] way = brewer instanceof Ingestor ? BIG : SMALL;
        float t = Math.max(0, brewer.takenAge(partialTick));
        int i = 0;
        while (i < way.length - 1 && t >= way[i + 1][0]) i++;
        if (i == way.length - 1) return;
        float[] a = way[i], b = way[i + 1];
        float k = (t - a[0]) / (b[0] - a[0]), size;
        k = k * k * (3 - 2 * k);
        size = Mth.lerp(k, a[3], b[3]);
        if (size < 0.02F) return;
        // the brew shines on it a little: it is a small thing before a dark body
        int lit = LightTexture.pack(Math.max(10, LightTexture.block(light)), LightTexture.sky(light));
        pose.pushPose();
        pose.translate(0, Mth.lerp(k, a[1], b[1]) / 16, Mth.lerp(k, a[2], b[2]) / 16);
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(k, a[4], b[4])));
        pose.mulPose(Axis.YP.rotationDegrees(25));
        pose.scale(size, size, size);
        pose.translate(0, -0.12, 0); // turned about its own middle
        Minecraft.getInstance().getItemRenderer().renderStatic(what, ItemDisplayContext.GROUND, lit, OverlayTexture.NO_OVERLAY, pose, buffers, brewer.level(), brewer.getId());
        pose.popPose();
    }
}
