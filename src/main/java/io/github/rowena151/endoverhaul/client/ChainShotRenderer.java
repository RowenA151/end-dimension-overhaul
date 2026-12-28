package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chain.ChainShot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;

/**
 * The drawn chain shot: a real chain of links (the Chain Post's own chain texture, two crossed planes like vanilla's
 * chain block) from where it is fixed to its head, or to whatever it has caught, tinted pale star-gold. Nothing is drawn
 * at the head itself: the chain is the projectile.
 */
public class ChainShotRenderer extends EntityRenderer<ChainShot> {
    private static final ResourceLocation TEXTURE = EndOverhaul.id("block/chain_post_chain");
    /** Half the chain's width, and the length one link of the texture covers (blocks). */
    private static final float HALF_W = 2.5F / 16F, LINK = 0.375F;
    /** Pale star-gold (#E8DFAE). */
    private static final int GOLD = 0xFFE8DFAE;

    public ChainShotRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldRender(ChainShot shot, Frustum frustum, double camX, double camY, double camZ) {
        // the chain is long and its head small: drawn whenever either end is near, never culled by the head's box
        return shot.origin().distanceToSqr(camX, camY, camZ) < 160 * 160 || shot.distanceToSqr(camX, camY, camZ) < 160 * 160;
    }

    @Override
    public void render(ChainShot shot, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 here = shot.getPosition(partialTick);
        Entity held = shot.held();
        Vec3 end = held != null ? held.getPosition(partialTick).add(0, held.getBbHeight() * 0.5, 0) : here;
        var crawler = shot.bearer();
        if (crawler != null) { // up off its tail end, over its back and away
            Vec3 root = crawler.chainRoot(partialTick), over = crawler.getPosition(partialTick).add(0, crawler.getBbHeight() * 1.9, 0).lerp(end, 0.08);
            links(pose.last(), buffers, java.util.List.of(root.subtract(here), over.subtract(here), end.subtract(here)), 0.8F, lit(light));
            return;
        }
        Vec3 fixed = shot.kind() == ChainShot.Kind.POST ? ChainPostRenderer.mouth(shot.level(), shot.origin()) : shot.origin();
        Vec3 from = fixed.subtract(here), to = end.subtract(here);
        if (to.distanceToSqr(from) < 0.05 * 0.05) return;
        links(pose.last(), buffers, java.util.List.of(from, to), 1F, lit(light));
        super.render(shot, yaw, partialTick, pose, buffers, light);
    }

    private static int lit(int light) {
        return LightTexture.pack(Math.max(LightTexture.block(light), 10), LightTexture.sky(light));
    }

    /** Draws a chain of links through {@code points} (relative to the pose), {@code thick} times the thrown chain's size. */
    static void links(PoseStack.Pose pose, MultiBufferSource buffers, java.util.List<Vec3> points, float thick, int light) {
        links(pose, buffers, points, thick, light, TEXTURE, GOLD);
    }

    /** The same of another chain: {@code texture} has six links as the Chain Post's does, times {@code tint}. */
    static void links(PoseStack.Pose pose, MultiBufferSource buffers, java.util.List<Vec3> points, float thick, int light, ResourceLocation texture, int tint) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
        VertexConsumer c = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        Vec3 last = null;
        double linkLen = LINK * thick, run = 0; // how much chain there has been: the texture runs on through every bend
        for (int j = 1; j < points.size(); j++) {
            Vec3 from = points.get(j - 1), d = points.get(j).subtract(from);
            double len = d.length();
            if (len < 1.0E-4) continue;
            Vec3 dir = d.scale(1.0 / len);
            // two crossed planes round the chain's line, turned as little as may be from one stretch to the next
            Vec3 up = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 a1 = last == null ? dir.cross(up) : last.subtract(dir.scale(last.dot(dir)));
            if (a1.lengthSqr() < 1.0E-4) a1 = dir.cross(up);
            last = a1 = a1.normalize();
            Vec3 a2 = dir.cross(a1).normalize();
            for (double at = 0; at < len - 1.0E-4; ) {
                double link = Math.floor((run + at) / linkLen + 1.0E-4), next = Math.min(len, (link + 1) * linkLen - run);
                float f0 = (float) ((run + at) / linkLen - link), f1 = (float) ((run + next) / linkLen - link);
                int k = (int) (link % 6); // the texture holds six links
                Vec3 p0 = from.add(dir.scale(at)), p1 = from.add(dir.scale(next));
                float v0 = sprite.getV((k + f0) * 4 / 32F), v1 = sprite.getV((k + f1) * 4 / 32F);
                plane(c, pose, p0, p1, a1.scale(thick), sprite.getU(0F), sprite.getU(3 / 16F), v0, v1, light, tint);
                plane(c, pose, p0, p1, a2.scale(thick), sprite.getU(3 / 16F), sprite.getU(6 / 16F), v0, v1, light, tint);
                if (next <= at) break;
                at = next;
            }
            run += len;
        }
    }

    private static void plane(VertexConsumer c, PoseStack.Pose pose, Vec3 p0, Vec3 p1, Vec3 w, float u0, float u1, float v0, float v1, int light, int tint) {
        vertex(c, pose, p0, w, -1, u0, v0, light, tint);
        vertex(c, pose, p0, w, 1, u1, v0, light, tint);
        vertex(c, pose, p1, w, 1, u1, v1, light, tint);
        vertex(c, pose, p1, w, -1, u0, v1, light, tint);
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose pose, Vec3 p, Vec3 w, float side, float u, float v, int light, int tint) {
        c.addVertex(pose, (float) (p.x + w.x * HALF_W * side), (float) (p.y + w.y * HALF_W * side), (float) (p.z + w.z * HALF_W * side))
                .setColor(tint).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0F, 1F, 0F);
    }

    @Override
    public ResourceLocation getTextureLocation(ChainShot shot) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
