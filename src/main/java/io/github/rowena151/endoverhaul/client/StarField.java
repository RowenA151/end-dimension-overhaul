package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.EndOverhaul;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/**
 * The End portal's star field on any surface: the void in a blink trap's hole and a Rift Gate's window. A shader pack has
 * no program for the game's own ({@code RenderType.endPortal}) and draws nothing there, so under a pack it is a
 * picture of it (scripts/void-stars.py), drifting pixel by pixel. The game's own picture won't do: its stars are so fine that a
 * pack's anti-aliasing wipes them out.
 */
record StarField(VertexConsumer to, PoseStack.Pose pose, boolean packed, float drift) {
    private static final ResourceLocation STARS = EndOverhaul.id("textures/misc/void_stars.png");
    /** The picture's pixels, and how much of it one block shows (16 of them). */
    private static final int PIXELS = 64;
    private static final float SPAN = 0.25F;
    /** It drifts by one whole pixel in this many milliseconds: sliding, a pack's anti-aliasing smears the stars into streaks. */
    private static final int STEP = 1500;

    /** The star field for block entity work: ask for it right before its quads. */
    static StarField on(MultiBufferSource buffers, PoseStack.Pose pose) {
        boolean packed = PackGlow.world() && DeckMesh.shaderPackInUse();
        return new StarField(buffers.getBuffer(packed ? RenderType.entitySolid(STARS) : RenderType.endPortal()), pose, packed,
                net.minecraft.Util.getMillis() / STEP % PIXELS / (float) PIXELS);
    }

    /** One corner of a quad that faces {@code face}, in blocks. */
    void corner(Direction face, float x, float y, float z) {
        to.addVertex(pose, x, y, z);
        if (!packed) return;
        float u = face.getAxis() == Direction.Axis.X ? z : x, v = face.getAxis() == Direction.Axis.Y ? z : y;
        to.setColor(-1).setUv(u * SPAN + drift, v * SPAN + drift).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, face.getStepX(), face.getStepY(), face.getStepZ());
    }
}
