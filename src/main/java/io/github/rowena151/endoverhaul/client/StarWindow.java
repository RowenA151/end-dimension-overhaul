package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;

/**
 * A window onto the void with vanilla's End-portal stars in it. Shader packs have no program for {@code RenderType.endPortal}
 * and draw nothing at all (a blink trap was then only the pixels of its edge, a ring lying on the floor), so under a pack it is
 * the portal's star texture, dark and drifting, on a plain solid surface: what Iris itself does for vanilla's portals.
 */
final class StarWindow {
    /** Blocks one tile of the star texture spans, and the milliseconds it takes to drift past. */
    private static final float TILE = 4;
    private static final long DRIFT_MS = 100_000;

    private final VertexConsumer c;
    private final Matrix4f m;
    private final boolean pack;
    private final float drift;

    private StarWindow(VertexConsumer c, Matrix4f m, boolean pack) {
        this.c = c;
        this.m = m;
        this.pack = pack;
        this.drift = Util.getMillis() % DRIFT_MS / (float) DRIFT_MS;
    }

    static StarWindow of(MultiBufferSource buffers, Matrix4f m) {
        boolean pack = DeckMesh.shaderPackInUse();
        return new StarWindow(buffers.getBuffer(pack ? RenderType.entitySolid(TheEndPortalRenderer.END_PORTAL_LOCATION) : RenderType.endPortal()), m, pack);
    }

    /** One corner of a face that looks along {@code nx, ny, nz} (one axis, one long). */
    void corner(float x, float y, float z, float nx, float ny, float nz) {
        VertexConsumer v = c.addVertex(m, x, y, z);
        if (!pack) return;
        float across = nx != 0 ? z : x, along = ny != 0 ? z : y;
        v.setColor(0.13F, 0.32F, 0.36F, 1F).setUv(across / TILE + drift, along / TILE + drift).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(nx, ny, nz);
    }
}
