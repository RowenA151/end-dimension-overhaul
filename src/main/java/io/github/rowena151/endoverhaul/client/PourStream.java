package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.brewer.Ingestor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/**
 * What an Ingestor pours: a blocky arc of its brew, in the brew's colour, from its lip to the opening it pours into, in three surges, with the ingredient tumbling down it. Its timing is {@code pour_into}'s.
 */
final class PourStream {
    private static final ResourceLocation WATER = ResourceLocation.withDefaultNamespace("block/water_still");
    private static final int LINKS = 22;

    private PourStream() {}

    /** Draws it to {@code b}, in {@code from}'s own space (its feet at the origin, unturned). */
    static void draw(Ingestor from, Vec3 b, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = from.pourAge(partialTick);
        float head = (age - Ingestor.STREAM_FROM) / Ingestor.FALL, tail = (age - Ingestor.STREAM_TO) / Ingestor.FALL;
        if (head <= 0 || tail >= 1) return;
        Vec3 a = ahead(Mth.rotLerp(partialTick, from.yBodyRotO, from.yBodyRot), Ingestor.SPOUT_OUT, Ingestor.SPOUT_UP);

        TextureAtlasSprite water = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(WATER);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        int rgb = from.liquidColor();
        for (int i = 0; i <= LINKS; i++) {
            float u = i / (float) LINKS;
            if (u > head || u < tail) continue;
            // Thick at the lip, thinner as it falls faster, with a surge running down it; its torn ends are thin.
            float w = Mth.lerp(u, 0.15F, 0.095F) * (1 + 0.3F * Mth.sin(u * 7 - age * 0.83F));
            w *= Mth.clamp(Math.min(head < 1 ? (head - u) * 5 + 0.4F : 1, tail > 0 ? (u - tail) * 5 + 0.4F : 1), 0.4F, 1);
            pose.pushPose();
            Vec3 p = at(a, b, u);
            pose.translate(p.x, p.y, p.z);
            cube(out, pose.last(), water, w, rgb, light);
            pose.popPose();
        }

        // The one ingredient it gives up, riding the middle of the stream.
        float u = (age - Ingestor.STREAM_FROM - 6) / (Ingestor.FALL + 5F);
        if (u > 0 && u < 1 && !from.seed().isEmpty()) {
            pose.pushPose();
            Vec3 p = at(a, b, u);
            pose.translate(p.x, p.y + 0.12, p.z);
            pose.mulPose(Axis.YP.rotationDegrees(age * 23));
            pose.mulPose(Axis.XP.rotationDegrees(age * 31));
            Minecraft.getInstance().getItemRenderer().renderStatic(from.seed(), ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, from.level(), 0);
            pose.popPose();
        }
    }

    private static Vec3 ahead(float yaw, double out, double up) {
        float r = yaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(r) * out, up, Mth.cos(r) * out);
    }

    /** The arc: it leaves the lip a little upward, then falls. */
    private static Vec3 at(Vec3 a, Vec3 b, float u) {
        double rise = 0.2;
        return new Vec3(Mth.lerp(u, a.x, b.x), a.y + rise * u - (rise + a.y - b.y) * u * u, Mth.lerp(u, a.z, b.z));
    }

    private static void cube(VertexConsumer out, PoseStack.Pose pose, TextureAtlasSprite s, float w, int rgb, int light) {
        float u0 = s.getU0(), v0 = s.getV0(), u1 = s.getU(0.3F), v1 = s.getV(0.3F);
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
            // Two axes across the face, wound to look outward.
            var n = d.step();
            var x = d.getAxis() == net.minecraft.core.Direction.Axis.Y ? new org.joml.Vector3f(1, 0, 0) : new org.joml.Vector3f(0, 1, 0);
            var y = new org.joml.Vector3f(n).cross(x);
            for (int k = 0; k < 4; k++) {
                float i = k == 1 || k == 2 ? w : -w, j = k >= 2 ? w : -w;
                out.addVertex(pose, n.x * w + x.x * i + y.x * j, n.y * w + x.y * i + y.y * j, n.z * w + x.z * i + y.z * j)
                        .setColor(0xFF000000 | rgb).setUv(k == 1 || k == 2 ? u1 : u0, k >= 2 ? v1 : v0).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light).setNormal(pose, n.x, n.y, n.z);
            }
        }
    }
}
