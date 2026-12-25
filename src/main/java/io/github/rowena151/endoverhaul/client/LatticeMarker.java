package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.LatticeSkyConfig;
import io.github.rowena151.endoverhaul.lattice.MarkerMind;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The marker above the origin (Rowen's pick, 2026-12-25; docs/07): the End portal's own drifting stars seen in a shape
 * with no edge, whole pixels thinning out into the dark. It watches the traveller, and is not there when they look
 * ({@link MarkerMind}). The {@code lattice_marker} shader draws it on one square; without that shader the sky is bare.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class LatticeMarker {
    private LatticeMarker() {}

    private static final float DIST = 100.0F;
    /** Longer than this between two frames (seconds): another ride, or the game stood still. */
    private static final double NEW_RIDE = 2.0;
    /** Seconds in which it turns most of the way upright again after a ride has passed under it. */
    private static final double RIGHTING = 0.8;

    @Nullable
    private static ShaderInstance shader;
    private static MarkerMind mind = new MarkerMind();
    /** Its own sideways on the sky, carried from frame to frame so that it never flips over straight overhead. */
    @Nullable
    private static Vector3f side;
    private static double last = Double.NaN;

    @SubscribeEvent
    static void shaders(RegisterShadersEvent e) {
        shader = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("lattice_marker"), DefaultVertexFormat.POSITION_TEX), s -> shader = s);
        } catch (Exception | LinkageError ex) {
            EndOverhaul.LOGGER.warn("The Lattice's marker shader did not load: nothing stands over the origin", ex);
        }
    }

    /** How much of it is there now, for the tour's log. */
    static double there() {
        return mind.there();
    }

    /** @param at its direction and angular radius ({@code LatticeSky.marker}), {@code look} where the camera looks, {@code time} in ticks */
    static void draw(Matrix4f pose, double[] at, Vector3f look, double time) {
        Vector3f n = new Vector3f((float) at[0], (float) at[1], (float) at[2]).normalize();
        double seconds = (time - last) / 20.0;
        last = time;
        if (!(seconds >= 0 && seconds < NEW_RIDE)) {
            mind = new MarkerMind();
            side = null;
            seconds = 0;
        }
        mind.step(seconds, Math.toDegrees(n.angle(look)), at[3], LatticeSkyConfig.markerMind());
        Vector3f u = upright(n, seconds);
        if (shader == null || mind.there() <= 0) return;
        float r = (float) Math.tan(Math.toRadians(at[3])) * DIST;
        Vector3f c = new Vector3f(n).mul(DIST), across = new Vector3f(u).mul(r), up = new Vector3f(u).cross(n).mul(r);
        shader.safeGetUniform("There").set((float) mind.there());
        shader.safeGetUniform("Gaze").set((float) mind.gazeX(), (float) mind.gazeY());
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, TheEndPortalRenderer.END_SKY_LOCATION);
        RenderSystem.setShaderTexture(1, TheEndPortalRenderer.END_PORTAL_LOCATION);
        RenderSystem.disableBlend(); // whole pixels, each there or not: it covers what is behind it
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        for (int[] k : new int[][] {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}})
            b.addVertex(pose, c.x + across.x * k[0] + up.x * k[1], c.y + across.y * k[0] + up.y * k[1], c.z + across.z * k[0] + up.z * k[1]).setUv(k[0], k[1]);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.enableBlend();
    }

    /** Its sideways at {@code n}: level with the horizon, but turned there smoothly from where it was. */
    private static Vector3f upright(Vector3f n, double seconds) {
        Vector3f level = new Vector3f(-n.z, 0, n.x); // to the right of one who looks at it
        if (level.lengthSquared() < 1.0E-8F) level.set(1, 0, 0);
        level.normalize();
        if (side == null) return side = level;
        Vector3f was = new Vector3f(side).sub(new Vector3f(n).mul(side.dot(n)));
        if (was.lengthSquared() < 1.0E-8F) return side = level;
        was.normalize();
        double turn = Math.atan2(new Vector3f(was).cross(level).dot(n), was.dot(level));
        return side = was.rotateAxis((float) (turn * (1 - Math.exp(-seconds / RIGHTING))), n.x, n.y, n.z).normalize();
    }
}
