package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.ChainPostPose;
import io.github.rowena151.endoverhaul.block.ChainPostBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Draws a Chain Post's four chains and its heart crystal, alive (see {@link ChainPostPose}): the chains sway, a glow
 * climbs them, the crystal spins and beats; they perk up toward a player close by and strain toward one fall-flying in
 * the post's reach. Each chain is a strip of segments drawn as two crossed planes, like vanilla's chain block, joined
 * at the joints so the strip bends without gaps. Lit links get block light from the glow; the crystal is full-bright.
 * Chain normals point up: the planes are seen from both sides (no culling), and entity lighting on a side-facing or
 * back-facing normal would draw them near black.
 */
public class ChainPostRenderer implements BlockEntityRenderer<ChainPostBlockEntity> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("block/chain_post_chain");
    /** Half a chain's width (2 px: the 3 px links drawn a little heavy), the crystal's half size (1.6 px) and its glass shell's (2.6 px). */
    private static final float HALF_W = 2F / 16F, CRYSTAL = 1.6F / 16F, SHELL = 2.6F / 16F, HEART_Y = 14.6F / 16F;
    private static final int S = ChainPostPose.SEGMENTS;
    /** Scratch pose: rendering happens on the render thread only. */
    private static final float[][][] JOINTS = new float[ChainPostPose.CHAINS][S + 1][3];
    private static final float[][] A1 = new float[S + 1][3], A2 = new float[S + 1][3];
    private static final float[] D = new float[3], SHADES = new float[S + 1];
    private static final int[] LIGHTS = new int[S + 1];

    public ChainPostRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(ChainPostBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        boolean animate = EndOverhaulConfig.postAnimate();
        float time = level == null || !animate ? 0F : ((level.getGameTime() % 480_000L) + partialTick) / 20F;
        float phase = ChainPostPose.phaseOf(pos.getX(), pos.getY(), pos.getZ());
        float[] toward = react(be, pos, time, partialTick, animate);
        float stir = be.stir, strain = be.strain;

        ChainPostPose.pose(time, phase, animate ? (float) EndOverhaulConfig.postSway() : 0F, stir, strain,
                toward[0], toward[1], toward[2], JOINTS);
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(TEXTURE);
        VertexConsumer c = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        PoseStack.Pose last = pose.last();
        for (int ch = 0; ch < ChainPostPose.CHAINS; ch++)
            chain(c, last, sprite, ch, time, phase, stir, strain, light, overlay);

        // Heart crystal: spins, bobs, beats; a glass shell turns the other way round it.
        float beat = ChainPostPose.heart(time, phase, stir, strain);
        float spin = time * (0.6F + 1.4F * strain) + phase;
        pose.pushPose();
        pose.translate(0.5F, HEART_Y + (float) Math.sin(time * 1.3F + phase) * (0.45F / 16F), 0.5F);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(spin));
        pose.mulPose(Axis.XP.rotationDegrees(35.26F));
        pose.mulPose(Axis.ZP.rotationDegrees(45F));
        cube(c, pose.last(), sprite, CRYSTAL, 0, beat, 1F, LightTexture.FULL_BRIGHT, overlay);
        pose.popPose();
        pose.mulPose(Axis.YP.rotation(-spin * 0.7F));
        pose.mulPose(Axis.XP.rotationDegrees(35.26F));
        pose.mulPose(Axis.ZP.rotationDegrees(45F));
        cube(buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS)), pose.last(), sprite, SHELL, 8, 1F,
                0.35F + 0.4F * (beat - 0.55F) / 0.45F, LightTexture.FULL_BRIGHT, overlay);
        pose.popPose();
    }

    /** Updates the post's smoothed stir and strain from the local player; returns the point the chains lean toward. */
    private static float[] react(ChainPostBlockEntity be, BlockPos pos, float time, float partialTick, boolean animate) {
        float dt = Float.isNaN(be.lastTime) ? 0F : Math.max(0F, Math.min(0.25F, time - be.lastTime));
        be.lastTime = time;
        float stirTo = 0F, strainTo = 0F;
        float[] toward = {0.5F, 3F, 0.5F};
        LocalPlayer p = Minecraft.getInstance().player;
        if (animate && p != null && !p.isSpectator()) {
            Vec3 at = p.getPosition(partialTick);
            float tx = (float) (at.x - pos.getX()), ty = (float) (at.y + 1.0 - pos.getY()), tz = (float) (at.z - pos.getZ());
            toward[0] = tx;
            toward[1] = ty;
            toward[2] = tz;
            double dx = tx - 0.5, dz = tz - 0.5, dy = ty - 1.0;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            int range = EndOverhaulConfig.postStirRange();
            if (EndOverhaulConfig.postStir() && dist < range) {
                float k = 1F - (float) (dist / range);
                stirTo = k * k * (3 - 2 * k);
            }
            int reach = EndOverhaulConfig.postRange();
            if (EndOverhaulConfig.postStrain() && p.isFallFlying() && dx * dx + dz * dz <= (double) reach * reach) {
                strainTo = 1F;
                stirTo = 1F;
            }
        }
        be.stir += (stirTo - be.stir) * (1F - (float) Math.exp(-dt * 2.5F));
        // Strain snaps taut quickly and lets go slowly.
        be.strain += (strainTo - be.strain) * (1F - (float) Math.exp(-dt * (strainTo > be.strain ? 5F : 1.2F)));
        return toward;
    }

    private static void chain(VertexConsumer c, PoseStack.Pose pose, TextureAtlasSprite sprite, int ch, float time, float phase,
            float stir, float strain, int light, int overlay) {
        float[][] j = JOINTS[ch];
        float sx = (ch & 1) == 0 ? -1 : 1, sz = (ch & 2) == 0 ? -1 : 1;
        float qx = -sz, qz = sx; // across the chain's diagonal (unnormalised; only its direction matters)
        float[][] a1 = A1, a2 = A2;
        float[] d = D;
        for (int i = 0; i <= S; i++) {
            d[0] = d[1] = d[2] = 0F;
            if (i > 0) add(d, j[i], j[i - 1], 1);
            if (i < S) add(d, j[i + 1], j[i], 1);
            norm(d);
            // a1 = d x q, a2 = d x a1
            float[] x1 = a1[i], x2 = a2[i];
            x1[0] = d[1] * qz;
            x1[1] = d[2] * qx - d[0] * qz;
            x1[2] = -d[1] * qx;
            norm(x1);
            x2[0] = d[1] * x1[2] - d[2] * x1[1];
            x2[1] = d[2] * x1[0] - d[0] * x1[2];
            x2[2] = d[0] * x1[1] - d[1] * x1[0];
            norm(x2);
        }
        int bl = LightTexture.block(light), sl = LightTexture.sky(light);
        int[] lights = LIGHTS;
        float[] shades = SHADES;
        for (int i = 0; i <= S; i++) {
            float g = ChainPostPose.glow(time, phase, ch, i, stir, strain);
            int lit = Math.round(15 * g);
            lights[i] = LightTexture.pack(Math.max(bl, lit), Math.max(sl, lit));
            shades[i] = g;
        }
        for (int i = 0; i < S; i++) {
            float v0 = sprite.getV(i * 4 / 32F), v1 = sprite.getV((i + 1) * 4 / 32F);
            plane(c, pose, j[i], j[i + 1], a1[i], a1[i + 1], sprite.getU(0F), sprite.getU(3 / 16F), v0, v1, lights[i], lights[i + 1],
                    shades[i], shades[i + 1], overlay);
            plane(c, pose, j[i], j[i + 1], a2[i], a2[i + 1], sprite.getU(3 / 16F), sprite.getU(6 / 16F), v0, v1, lights[i], lights[i + 1],
                    shades[i], shades[i + 1], overlay);
        }
    }

    private static void plane(VertexConsumer c, PoseStack.Pose pose, float[] p0, float[] p1, float[] w0, float[] w1,
            float u0, float u1, float v0, float v1, int l0, int l1, float g0, float g1, int overlay) {
        vertex(c, pose, p0, w0, -1, u0, v0, l0, g0, overlay);
        vertex(c, pose, p0, w0, 1, u1, v0, l0, g0, overlay);
        vertex(c, pose, p1, w1, 1, u1, v1, l1, g1, overlay);
        vertex(c, pose, p1, w1, -1, u0, v1, l1, g1, overlay);
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose pose, float[] p, float[] w, float side, float u, float v, int light,
            float glow, int overlay) {
        float k = 0.66F + 0.34F * glow;
        c.addVertex(pose, p[0] + w[0] * HALF_W * side, p[1] + w[1] * HALF_W * side, p[2] + w[2] * HALF_W * side)
                .setColor(k, k * (1F - 0.1F * glow), k, 1F).setUv(u, v).setOverlay(overlay).setLight(light)
                .setNormal(pose, 0F, 1F, 0F);
    }

    /** A cube of half size {@code h} round the pose origin, every face the 8x8 texture region at u 8, v {@code v}. */
    private static void cube(VertexConsumer c, PoseStack.Pose pose, TextureAtlasSprite sprite, float h, int v, float bright, float alpha,
            int light, int overlay) {
        float u0 = sprite.getU(8 / 16F), u1 = sprite.getU(1F), v0 = sprite.getV(v / 32F), v1 = sprite.getV((v + 8) / 32F);
        Matrix4f m = pose.pose();
        float[][] f = {
                {-h, -h, h, h, -h, h, h, h, h, -h, h, h, 0, 0, 1},
                {h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, 0, 0, -1},
                {h, -h, h, h, -h, -h, h, h, -h, h, h, h, 1, 0, 0},
                {-h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h, -1, 0, 0},
                {-h, h, h, h, h, h, h, h, -h, -h, h, -h, 0, 1, 0},
                {-h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, 0, -1, 0}};
        float[][] uv = {{u0, v1}, {u1, v1}, {u1, v0}, {u0, v0}};
        for (float[] q : f)
            for (int k = 0; k < 4; k++)
                c.addVertex(m, q[k * 3], q[k * 3 + 1], q[k * 3 + 2]).setColor(bright, bright, bright, alpha).setUv(uv[k][0], uv[k][1])
                        .setOverlay(overlay).setLight(light).setNormal(pose, q[12], q[13], q[14]);
    }

    private static void add(float[] d, float[] a, float[] b, float s) {
        d[0] += (a[0] - b[0]) * s;
        d[1] += (a[1] - b[1]) * s;
        d[2] += (a[2] - b[2]) * s;
    }

    private static void norm(float[] d) {
        float l = (float) Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
        if (l < 1e-6F) {
            d[0] = 0;
            d[1] = 1;
            d[2] = 0;
            return;
        }
        d[0] /= l;
        d[1] /= l;
        d[2] /= l;
    }

    @Override
    public int getViewDistance() {
        return EndOverhaulConfig.postRenderDistance();
    }

    @Override
    public AABB getRenderBoundingBox(ChainPostBlockEntity be) {
        BlockPos p = be.getBlockPos();
        return new AABB(p.getX() - 1.5, p.getY() - 0.75, p.getZ() - 1.5, p.getX() + 2.5, p.getY() + 2.6, p.getZ() + 2.5);
    }
}
