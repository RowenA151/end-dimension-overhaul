package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.ChainPostMotion;
import io.github.rowena151.endoverhaul.block.ChainPostBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Chain Post's four iron jaws and the heart crystal in them; {@link ChainPostMotion} moves them. Boxes are in
 * pixels, a texel to the pixel, as the block model under them is. The crystal and the slits of light in the jaws are
 * full-bright, violet at rest and star-gold when the post is after a flier.
 */
public class ChainPostRenderer implements BlockEntityRenderer<ChainPostBlockEntity> {
    private static final ResourceLocation IRON = EndOverhaul.id("block/chain_post_iron"), SHEET = EndOverhaul.id("block/chain_post_chain");
    private static final int VIOLET = 0xFFB98CF5, GOLD = 0xFFFFE9A8, LINK = 0xFFFFFFFF, LINK_GOLD = 0xFFE8DFAE;
    /** The jaws' lower hinges: pixels from the middle, and up. */
    private static final float HINGE_OUT = 4.8F, HINGE_UP = 9.2F, HALF = 7F;
    /** The crystal's edge, its glass's, and what stands it on its corner. */
    private static final float CRYSTAL = 4.6F, GLASS = 6.9F, TIP = (float) Math.atan(Math.sqrt(0.5));

    /** How a post stands while {@code postAnimate} is off. */
    private static final ChainPostMotion STILL = new ChainPostMotion(0F);

    public ChainPostRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(ChainPostBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ChainPostMotion m = motion(be);
        move(be, partialTick);
        var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        TextureAtlasSprite iron = atlas.apply(IRON), sheet = atlas.apply(SHEET);
        int hue = FastColor.ARGB32.lerp(m.gold, VIOLET, GOLD), lit = shade(hue, 0.72F + 0.28F * m.beat);

        pose.pushPose();
        pose.translate(0.5F, 0F, 0.5F);
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        VertexConsumer c = buffers.getBuffer(RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS));
        for (int i = 0; i < ChainPostMotion.JAWS; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation(m.yaw + i * Mth.HALF_PI));
            pose.translate(0F, HINGE_UP, HINGE_OUT);
            pose.mulPose(Axis.XP.rotation(m.lower[i]));
            box(c, pose, iron, 0F, 3.5F, 0F, 7.6F, 7F, 2F, 0F, 4F, -1, light, overlay);
            box(c, pose, iron, 0F, 0F, 0F, 9F, 1.6F, 2.6F, 0F, 0F, -1, light, overlay);
            box(c, pose, sheet, 0F, 3.9F, 1.02F, 1.2F, 4F, 0.3F, 10F, 18F, lit, LightTexture.FULL_BRIGHT, overlay);
            pose.translate(0F, HALF, 0F);
            pose.mulPose(Axis.XP.rotation(m.upper[i]));
            box(c, pose, iron, 0F, 3F, 0F, 6.4F, 6F, 2F, 0F, 0F, -1, light, overlay);
            box(c, pose, iron, 0F, 7.2F, 0F, 3F, 2.4F, 2F, 2F, 0F, -1, light, overlay);
            pose.popPose();
        }
        crystal(c, pose, sheet, m.heart, m.spin, CRYSTAL, 16F, lit, overlay);
        pose.popPose();

        if (m.heart > 11F) { // the chain it hangs on: hidden by the shut jaws, long once it has risen
            pose.pushPose();
            pose.translate(0.5F, 0F, 0.5F);
            ChainShotRenderer.links(pose.last(), buffers, List.of(new Vec3(0, 8.8 / 16, 0), new Vec3(0, (m.heart - 2.2) / 16, 0)), 0.7F,
                    LightTexture.pack(Math.max(LightTexture.block(light), Math.round(12 * m.gold)), LightTexture.sky(light)), SHEET,
                    FastColor.ARGB32.lerp(m.gold, LINK, LINK_GOLD));
            pose.popPose();
        }
        // The glass last: it is see-through.
        pose.pushPose();
        pose.translate(0.5F, 0F, 0.5F);
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        crystal(buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS)), pose, sheet, m.heart, m.glass, GLASS, 24F,
                FastColor.ARGB32.color(Math.round(255 * (0.4F + 0.5F * m.beat)), hue), overlay);
        pose.popPose();
    }

    private static ChainPostMotion motion(ChainPostBlockEntity be) {
        return EndOverhaulConfig.postAnimate() ? be.motion : STILL;
    }

    /** Moves the post on to this frame, by what the player here and its own chain are doing. */
    private static void move(ChainPostBlockEntity be, float partialTick) {
        Level level = be.getLevel();
        if (level == null || !EndOverhaulConfig.postAnimate()) return;
        BlockPos pos = be.getBlockPos();
        long tick = level.getGameTime();
        double time = (tick + (double) partialTick) / 20.0;
        float dt = Double.isNaN(be.lastTime) ? 0F : (float) (time - be.lastTime);
        be.lastTime = time; // drawn twice in a frame (a shader's shadows) or the clock set back: no time has gone by
        if (dt <= 0F) return;
        float near = 0F, strain = 0F;
        double toX = pos.getX() + 0.5, toZ = pos.getZ() + 0.5;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && !p.isSpectator()) {
            Vec3 at = p.getPosition(partialTick);
            double dx = at.x - toX, dz = at.z - toZ, dy = at.y - pos.getY(), dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            int range = EndOverhaulConfig.postStirRange(), reach = EndOverhaulConfig.postRange();
            if (EndOverhaulConfig.postStir() && dist < range) near = (float) Mth.smoothstep(Math.min(1.0, 1.4 * (1 - dist / range)));
            if (EndOverhaulConfig.postStrain() && p.isFallFlying() && dx * dx + dz * dz <= (double) reach * reach) strain = 1F;
            if (near > 0F || strain > 0F) {
                toX = at.x;
                toZ = at.z;
            }
        }
        boolean shot = be.shot(tick);
        if (shot) { // whoever it is after, everybody sees it
            strain = 1F;
            toX = be.shotX;
            toZ = be.shotZ;
        }
        // An eighth of a turn on: a gap between two jaws faces them, so they see the crystal and its chain comes out there.
        // Nobody to mind, or right overhead (as a chain is when it starts): no bearing.
        double dx = toX - pos.getX() - 0.5, dz = toZ - pos.getZ() - 0.5;
        float toward = dx * dx + dz * dz < 0.25 ? Float.NaN : (float) Mth.atan2(dx, dz) + Mth.PI / 4F;
        be.motion.advance(dt, (float) EndOverhaulConfig.postSway(), near, strain, shot, be.hauling(tick), toward);
    }

    /** Where the chain of the post at {@code origin} (where a shot is fixed) is drawn from: its crystal, wherever that is now. */
    static Vec3 mouth(Level level, Vec3 origin) {
        BlockPos at = BlockPos.containing(origin.x, origin.y - 0.6, origin.z);
        return level.getBlockEntity(at) instanceof ChainPostBlockEntity be ? new Vec3(origin.x, at.getY() + motion(be).heart / 16.0, origin.z) : origin;
    }

    private static int shade(int argb, float k) {
        return FastColor.ARGB32.color(255, Math.round(FastColor.ARGB32.red(argb) * k), Math.round(FastColor.ARGB32.green(argb) * k),
                Math.round(FastColor.ARGB32.blue(argb) * k));
    }

    /** A cube standing on its corner, every face the 8x8 texels at u 8, v {@code v} of the sheet. */
    private static void crystal(VertexConsumer c, PoseStack pose, TextureAtlasSprite sheet, float up, float turn, float size, float v, int tint, int overlay) {
        pose.pushPose();
        pose.translate(0F, up, 0F);
        pose.mulPose(Axis.YP.rotation(turn));
        pose.mulPose(Axis.XP.rotation(TIP));
        pose.mulPose(Axis.ZP.rotation(Mth.PI / 4F));
        pose.scale(size / 8F, size / 8F, size / 8F);
        float u0 = sheet.getU(8 / 16F), u1 = sheet.getU(1F), v0 = sheet.getV(v / 32F), v1 = sheet.getV((v + 8) / 32F);
        float[] uv = {u0, v0, u1, v1};
        faces(c, pose, 0F, 0F, 0F, 8F, 8F, 8F, new float[][] {uv, uv, uv}, tint, LightTexture.FULL_BRIGHT, overlay);
        pose.popPose();
    }

    /** A box round (x, y, z), textured from texel (u, v) on, a texel to the pixel. */
    private static void box(VertexConsumer c, PoseStack pose, TextureAtlasSprite s, float x, float y, float z, float w, float h, float d, float u, float v,
            int tint, int light, int overlay) {
        float tall = s.contents().height();
        faces(c, pose, x, y, z, w, h, d, new float[][] {uv(s, tall, u, v, d, h), uv(s, tall, u, v, w, d), uv(s, tall, u, v, w, h)}, tint, light, overlay);
    }

    private static float[] uv(TextureAtlasSprite s, float tall, float u, float v, float w, float h) {
        return new float[] {s.getU(u / 16F), s.getV(v / tall), s.getU((u + w) / 16F), s.getV((v + h) / tall)};
    }

    /** The six faces of a box; {@code uv}: the patches of its sides along x, y and z. */
    private static void faces(VertexConsumer c, PoseStack pose, float x, float y, float z, float w, float h, float d, float[][] uv, int tint, int light, int overlay) {
        float x0 = x - w / 2, x1 = x + w / 2, y0 = y - h / 2, y1 = y + h / 2, z0 = z - d / 2, z1 = z + d / 2;
        PoseStack.Pose p = pose.last();
        face(c, p, uv[0], tint, light, overlay, 1, 0, 0, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        face(c, p, uv[0], tint, light, overlay, -1, 0, 0, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        face(c, p, uv[1], tint, light, overlay, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        face(c, p, uv[1], tint, light, overlay, 0, -1, 0, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
        face(c, p, uv[2], tint, light, overlay, 0, 0, 1, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        face(c, p, uv[2], tint, light, overlay, 0, 0, -1, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
    }

    /** Four corners: top left, bottom left, bottom right, top right, seen from outside. */
    private static void face(VertexConsumer c, PoseStack.Pose p, float[] uv, int tint, int light, int overlay, float nx, float ny, float nz, float... q) {
        for (int k = 0; k < 4; k++)
            c.addVertex(p, q[k * 3], q[k * 3 + 1], q[k * 3 + 2]).setColor(tint).setUv(uv[k < 2 ? 0 : 2], uv[k == 0 || k == 3 ? 1 : 3])
                    .setOverlay(overlay).setLight(light).setNormal(p, nx, ny, nz);
    }

    @Override
    public int getViewDistance() {
        return EndOverhaulConfig.postRenderDistance();
    }

    @Override
    public AABB getRenderBoundingBox(ChainPostBlockEntity be) {
        BlockPos p = be.getBlockPos();
        return new AABB(p.getX() - 0.75, p.getY(), p.getZ() - 0.75, p.getX() + 1.75, p.getY() + 2.2, p.getZ() + 1.75);
    }
}
