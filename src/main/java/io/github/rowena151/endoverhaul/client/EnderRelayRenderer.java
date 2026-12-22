package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.EnderRelayBlock;
import io.github.rowena151.endoverhaul.block.EnderRelayBlockEntity;
import io.github.rowena151.endoverhaul.relay.RelayFill;
import io.github.rowena151.endoverhaul.relay.RelayView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What stands in an Ender Relay's tank, as the local player should read it: the light rises with the store it reaches (cyan
 * for their own, violet for one everybody shares), an Eye of Ender rides on it and watches them, and a lamp on the collar
 * lights with each quarter. Empty, the eye lies shut on the floor; full, the eye and the lamps turn gold.
 * Textures: scripts/ender-relay.py.
 */
public final class EnderRelayRenderer implements BlockEntityRenderer<EnderRelayBlockEntity> {
    private static final ResourceLocation OWN = EndOverhaul.id("block/ender_relay_fill"), SHARED = EndOverhaul.id("block/ender_relay_fill_shared"),
            EYE = EndOverhaul.id("block/ender_relay_eye");
    private static final float PX = 1F / 16F;
    private static final int CYAN = 0x3FE6D2, VIOLET = 0xB07CF0, GOLD = 0xFCDC5E;
    private static final float[] LAMP_ON = {10, 10, 13, 13}, LAMP_OUT = {13, 10, 16, 13};
    /** The corners in the order their lamps light, seen from the front: left to right, front then back. */
    private static final float[][] CORNERS = {{14.15F, -0.15F}, {-0.15F, -0.15F}, {14.15F, 14.15F}, {-0.15F, 14.15F}};

    public EnderRelayRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(EnderRelayBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) return;
        boolean shared = be.shared() != EnderRelayBlockEntity.OWN;
        int fill = shared ? be.shared() : RelayView.clientFill;
        float now = be.getLevel().getGameTime() % 24_000L + partialTick;
        var d = be.drawn;
        // First seen, or not for a while: it is simply that full. Otherwise it rises or sinks to it.
        float since = now - d.time;
        d.fill = d.fill < 0 || since < 0 || since > 40 ? fill : RelayFill.ease(d.fill, fill, since);
        d.time = now;

        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        TextureAtlasSprite eye = atlas.apply(EYE);
        float bob = now + (be.getBlockPos().hashCode() & 255), surface = 3F + 7.8F * RelayFill.height(d.fill);
        boolean lit = d.fill > 0;
        float lift = 2F * Mth.clamp((d.fill / RelayFill.FULL - 0.9F) * 10F, 0F, 1F); // over the last tenth the eye comes up out of the mouth
        if (lit) tank(out, pose.last(), atlas.apply(shared ? SHARED : OWN), surface);
        eye(out, pose, be, eye, lit ? surface + 1.1F + lift + 0.35F * Mth.sin(bob * 0.07F) : 5.55F, !lit ? 3 : fill >= RelayFill.FULL ? 2 : shared ? 1 : 0, light);

        pose.pushPose();
        Direction face = be.getBlockState().getValue(EnderRelayBlock.FACING);
        pose.translate(0.5F, 0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180F - face.toYRot()));
        pose.translate(-0.5F, 0F, -0.5F);
        int lamps = RelayFill.lamps(fill), colour = fill >= RelayFill.FULL ? GOLD : shared ? VIOLET : CYAN;
        for (int i = 0; i < RelayFill.LAMPS; i++) {
            float x = CORNERS[i][0], z = CORNERS[i][1];
            boolean on = i < lamps;
            cube(out, pose.last(), eye, x, 14.15F, z, x + 2F, 16.15F, z + 2F, on ? LAMP_ON : LAMP_OUT, null, on ? colour : 0xFFFFFF, on ? LightTexture.FULL_BRIGHT : light);
        }
        pose.popPose();
    }

    /** The stored light: four walls, darker toward the floor, and the surface. */
    private static void tank(VertexConsumer out, PoseStack.Pose pose, TextureAtlasSprite s, float top) {
        float a = 4.1F, b = 11.9F, y = 3.02F;
        int deep = 0x8C8C8C, high = 0xFFFFFF;
        float v0 = 16 - top, v1 = 16 - y;
        for (int side = 0; side < 4; side++) {
            float x0 = side == 0 || side == 3 ? a : b, z0 = side < 2 ? a : b, x1 = side < 2 ? b : a, z1 = side == 1 || side == 2 ? b : a;
            vertex(out, pose, s, x0, top, z0, a, v0, high, LightTexture.FULL_BRIGHT);
            vertex(out, pose, s, x0, y, z0, a, v1, deep, LightTexture.FULL_BRIGHT);
            vertex(out, pose, s, x1, y, z1, b, v1, deep, LightTexture.FULL_BRIGHT);
            vertex(out, pose, s, x1, top, z1, b, v0, high, LightTexture.FULL_BRIGHT);
        }
        vertex(out, pose, s, a, top, a, a, a, high, LightTexture.FULL_BRIGHT);
        vertex(out, pose, s, a, top, b, a, b, high, LightTexture.FULL_BRIGHT);
        vertex(out, pose, s, b, top, b, b, b, high, LightTexture.FULL_BRIGHT);
        vertex(out, pose, s, b, top, a, b, a, high, LightTexture.FULL_BRIGHT);
    }

    /** The eye at height {@code y}; {@code look} is its place on the sheet: own, shared, full or shut. Awake, it turns to the viewer. */
    private static void eye(VertexConsumer out, PoseStack pose, EnderRelayBlockEntity be, TextureAtlasSprite s, float y, int look, int light) {
        boolean shut = look == 3;
        Vec3 to = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(Vec3.atLowerCornerWithOffset(be.getBlockPos(), 0.5, y * PX, 0.5));
        pose.pushPose();
        pose.translate(0.5F, y * PX, 0.5F);
        if (shut) pose.mulPose(Axis.YP.rotationDegrees(180F - be.getBlockState().getValue(EnderRelayBlock.FACING).toYRot()));
        else {
            pose.mulPose(Axis.YP.rotation((float) Mth.atan2(-to.x, -to.z)));
            pose.mulPose(Axis.XP.rotation(Mth.clamp((float) Mth.atan2(to.y, to.horizontalDistance()), -0.5F, 1.1F)));
        }
        pose.translate(-0.5F, -0.5F, -0.5F);
        float u = shut ? 0 : 5 * look, v = shut ? 10 : 0;
        float[] gaze = {u, v, u + 5, v + 5}, back = shut ? new float[] {5, 10, 10, 15} : new float[] {u, 5, u + 5, 10};
        cube(out, pose.last(), s, 5.5F, 5.5F, 5.5F, 10.5F, 10.5F, 10.5F, back, gaze, 0xFFFFFF, shut ? light : LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** A box in pixels with {@code uv} on every face but the north one, which takes {@code front} if there is one. */
    private static void cube(VertexConsumer out, PoseStack.Pose p, TextureAtlasSprite s, float x0, float y0, float z0, float x1, float y1, float z1,
            float[] uv, float[] front, int colour, int light) {
        int dim = shade(colour, 0.8F), low = shade(colour, 0.6F);
        quad(out, p, s, front == null ? uv : front, colour, light, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        quad(out, p, s, uv, dim, light, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        quad(out, p, s, uv, dim, light, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        quad(out, p, s, uv, dim, light, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        quad(out, p, s, uv, colour, light, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(out, p, s, uv, low, light, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
    }

    private static int shade(int c, float k) {
        return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k);
    }

    /** Corners top left, bottom left, bottom right, top right as seen from outside. */
    private static void quad(VertexConsumer out, PoseStack.Pose p, TextureAtlasSprite s, float[] uv, int colour, int light, float... c) {
        vertex(out, p, s, c[0], c[1], c[2], uv[0], uv[1], colour, light);
        vertex(out, p, s, c[3], c[4], c[5], uv[0], uv[3], colour, light);
        vertex(out, p, s, c[6], c[7], c[8], uv[2], uv[3], colour, light);
        vertex(out, p, s, c[9], c[10], c[11], uv[2], uv[1], colour, light);
    }

    /** A vertex in pixels; the shading is in the colours, so every normal points up. */
    private static void vertex(VertexConsumer out, PoseStack.Pose p, TextureAtlasSprite s, float x, float y, float z, float u, float v, int colour, int light) {
        out.addVertex(p, x * PX, y * PX, z * PX).setColor(0xFF000000 | colour).setUv(s.getU(u / 16F), s.getV(v / 16F))
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0F, 1F, 0F);
    }

    @Override
    public AABB getRenderBoundingBox(EnderRelayBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(0.1);
    }
}
