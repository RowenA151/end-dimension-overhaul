package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;

/**
 * The End portal's star field on any surface: the void in a blink trap's hole and a Rift Gate's window. A shader pack has
 * no program for the game's own ({@code RenderType.endPortal}) and draws nothing there, so under a pack it is the portal's
 * star picture, slowly drifting, much as Iris draws the End portal itself.
 */
record StarField(VertexConsumer to, PoseStack.Pose pose, boolean packed, float drift) {
    /** How much of the picture one block shows, how fast it drifts (pictures a second), and the stars' colour. Iris takes a far darker one, which left a flat hole. */
    private static final float SPAN = 0.2F, DRIFT = 0.01F, RED = 0.45F, GREEN = 0.85F, BLUE = 0.9F;

    /** The star field for block entity work: ask for it right before its quads. */
    static StarField on(MultiBufferSource buffers, PoseStack.Pose pose) {
        boolean packed = PackGlow.world() && DeckMesh.shaderPackInUse();
        return new StarField(buffers.getBuffer(packed ? RenderType.entitySolid(TheEndPortalRenderer.END_PORTAL_LOCATION) : RenderType.endPortal()), pose, packed,
                net.minecraft.Util.getMillis() % 100_000 / 1000F * DRIFT);
    }

    /** One corner of a quad that faces {@code face}, in blocks. */
    void corner(Direction face, float x, float y, float z) {
        to.addVertex(pose, x, y, z);
        if (!packed) return;
        float u = face.getAxis() == Direction.Axis.X ? z : x, v = face.getAxis() == Direction.Axis.Y ? z : y;
        to.setColor(RED, GREEN, BLUE, 1).setUv(u * SPAN + drift, v * SPAN + drift).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, face.getStepX(), face.getStepY(), face.getStepZ());
    }
}
