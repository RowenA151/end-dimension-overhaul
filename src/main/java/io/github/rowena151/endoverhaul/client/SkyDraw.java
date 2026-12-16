package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Shapes on the sky sphere (100 blocks out, camera-relative) shared by the Overworld's network sky and the Lattice's:
 * soft round lights, thin threads between stars, broken arcs, and names. Triangles in POSITION_COLOR, except names.
 */
final class SkyDraw {
    private SkyDraw() {}

    static final float DIST = 100.0F;

    /** A frame on the sky at direction n: u along the horizon, w up the sky. */
    static Vector3f[] frame(Vector3f n) {
        Vector3f up = Math.abs(n.y) > 0.99F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        Vector3f u = new Vector3f(up).cross(n).normalize(), w = new Vector3f(n).cross(u).normalize();
        return new Vector3f[] {u, w};
    }

    /** A soft round light: a fan, full at the centre and clear at the rim. {@code size} is its radius at 100 blocks. */
    static void glow(BufferBuilder b, Matrix4f pose, double dx, double dy, double dz, float size, float[] c, float a, int seg) {
        if (a <= 0.003F || size <= 0) return;
        Vector3f n = new Vector3f((float) dx, (float) dy, (float) dz).normalize();
        Vector3f centre = new Vector3f(n).mul(DIST);
        Vector3f[] f = frame(n);
        Vector3f u = f[0].mul(size), v = f[1].mul(size);
        for (int k = 0; k < seg; k++) {
            double a0 = k * Math.PI * 2 / seg, a1 = (k + 1) * Math.PI * 2 / seg;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            b.addVertex(pose, centre.x, centre.y, centre.z).setColor(c[0], c[1], c[2], a);
            b.addVertex(pose, centre.x + u.x * c1 + v.x * s1, centre.y + u.y * c1 + v.y * s1, centre.z + u.z * c1 + v.z * s1).setColor(c[0], c[1], c[2], 0);
            b.addVertex(pose, centre.x + u.x * c0 + v.x * s0, centre.y + u.y * c0 + v.y * s0, centre.z + u.z * c0 + v.z * s0).setColor(c[0], c[1], c[2], 0);
        }
    }

    /** A faint thread between two stars, {@code width} wide at 100 blocks, fading toward both ends' cores. */
    static void line(BufferBuilder b, Matrix4f pose, double fx, double fy, double fz, double tx, double ty, double tz, float width, float[] c, float a) {
        if (a <= 0.003F) return;
        Vector3f p = new Vector3f((float) fx, (float) fy, (float) fz).normalize().mul(DIST);
        Vector3f q = new Vector3f((float) tx, (float) ty, (float) tz).normalize().mul(DIST);
        Vector3f along = new Vector3f(q).sub(p);
        if (along.lengthSquared() < 1e-6F) return;
        Vector3f side = new Vector3f(along).cross(new Vector3f(p).normalize()).normalize().mul(width);
        // Start and end a little way off each star, so the thread reads as joining them, not crossing them.
        float gap = Math.min(0.25F, width * 6 / along.length());
        Vector3f p1 = new Vector3f(along).mul(gap).add(p), q1 = new Vector3f(along).mul(-gap).add(q);
        b.addVertex(pose, p1.x - side.x, p1.y - side.y, p1.z - side.z).setColor(c[0], c[1], c[2], a);
        b.addVertex(pose, p1.x + side.x, p1.y + side.y, p1.z + side.z).setColor(c[0], c[1], c[2], a);
        b.addVertex(pose, q1.x + side.x, q1.y + side.y, q1.z + side.z).setColor(c[0], c[1], c[2], a);
        b.addVertex(pose, p1.x - side.x, p1.y - side.y, p1.z - side.z).setColor(c[0], c[1], c[2], a);
        b.addVertex(pose, q1.x + side.x, q1.y + side.y, q1.z + side.z).setColor(c[0], c[1], c[2], a);
        b.addVertex(pose, q1.x - side.x, q1.y - side.y, q1.z - side.z).setColor(c[0], c[1], c[2], a);
    }

    /**
     * A thin broken ring {@code radiusDeg} round a direction: {@code dashes} soft-ended dashes filling {@code fill} of the
     * circle, turned by {@code turn} (radians). Each dash fades out at its ends, so it never reads as a hard band.
     */
    static void arcs(BufferBuilder b, Matrix4f pose, double dx, double dy, double dz, double radiusDeg, float width, int dashes, float fill, double turn,
            float[] c, float a) {
        if (a <= 0.003F) return;
        Vector3f n = new Vector3f((float) dx, (float) dy, (float) dz).normalize();
        Vector3f mid = new Vector3f(n).mul(DIST);
        Vector3f[] f = frame(n);
        float r = (float) Math.tan(Math.toRadians(Math.min(radiusDeg, 60))) * DIST;
        int seg = 8;
        for (int d = 0; d < dashes; d++) {
            double start = turn + d * Math.PI * 2 / dashes, span = Math.PI * 2 / dashes * fill;
            for (int k = 0; k < seg; k++) {
                double t0 = k / (double) seg, t1 = (k + 1) / (double) seg;
                float a0 = a * (float) Math.sin(Math.PI * t0), a1 = a * (float) Math.sin(Math.PI * t1);
                double g0 = start + span * t0, g1 = start + span * t1;
                Vector3f i0 = at(mid, f, g0, r - width), o0 = at(mid, f, g0, r + width), i1 = at(mid, f, g1, r - width), o1 = at(mid, f, g1, r + width);
                b.addVertex(pose, i0.x, i0.y, i0.z).setColor(c[0], c[1], c[2], a0);
                b.addVertex(pose, o0.x, o0.y, o0.z).setColor(c[0], c[1], c[2], a0);
                b.addVertex(pose, o1.x, o1.y, o1.z).setColor(c[0], c[1], c[2], a1);
                b.addVertex(pose, i0.x, i0.y, i0.z).setColor(c[0], c[1], c[2], a0);
                b.addVertex(pose, o1.x, o1.y, o1.z).setColor(c[0], c[1], c[2], a1);
                b.addVertex(pose, i1.x, i1.y, i1.z).setColor(c[0], c[1], c[2], a1);
            }
        }
    }

    private static Vector3f at(Vector3f mid, Vector3f[] f, double angle, float r) {
        return new Vector3f(mid).add(new Vector3f(f[0]).mul((float) Math.cos(angle) * r)).add(new Vector3f(f[1]).mul((float) Math.sin(angle) * r));
    }

    /**
     * A name on the sky, centred {@code belowDeg} degrees under a direction, facing the camera, {@code height} blocks
     * tall at 100 blocks. Drawn through the given buffers; the caller ends the batch.
     */
    static void name(Matrix4f modelView, Camera camera, MultiBufferSource buffers, double dx, double dy, double dz, double belowDeg, Component text,
            float height, int rgb, float a) {
        if (a <= 0.02F) return;
        Vector3f n = new Vector3f((float) dx, (float) dy, (float) dz).normalize();
        Vector3f w = frame(n)[1];
        Vector3f at = new Vector3f(n).mul(DIST).sub(w.mul((float) Math.tan(Math.toRadians(belowDeg)) * DIST));
        PoseStack ps = new PoseStack();
        ps.mulPose(modelView);
        ps.translate(at.x, at.y, at.z);
        ps.mulPose(camera.rotation());
        float s = height / 9.0F;
        ps.scale(s, -s, s);
        Font font = Minecraft.getInstance().font;
        int alpha = Math.max(4, Math.min(255, (int) (a * 255)));
        font.drawInBatch(text, -font.width(text) / 2.0F, 0, (alpha << 24) | (rgb & 0xFFFFFF), false, ps.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
    }
}
