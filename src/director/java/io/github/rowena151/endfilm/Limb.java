package io.github.rowena151.endfilm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * An arm or a leg with a joint in its middle, from the same skin. The two halves meet on the plane that halves the bend, so that the skin has no gap;
 * the skin's outer layer stands on it in cubes, as the 3D Skin Layers mod builds it on the straight ones.
 */
final class Limb {
    enum Side {
        ARM(-2, 4, 10), LEG(0, 6, 12);

        final float top, joint, end;

        Side(float top, float joint, float end) {
            this.top = top;
            this.joint = joint;
            this.end = end;
        }
    }

    private final PoseStack.Pose pose;
    private final VertexConsumer to;
    private final int light, overlay;
    private final Side kind;
    /** Its box from the shoulder or hip (pixels), and how far it is bent: forward for an arm, back for a leg. */
    private final float x0, x1, bend, cos, sin;

    private Limb(PoseStack.Pose pose, VertexConsumer to, int light, int overlay, Side kind, float x0, float x1, float degrees) {
        this.pose = pose;
        this.to = to;
        this.light = light;
        this.overlay = overlay;
        this.kind = kind;
        this.x0 = x0;
        this.x1 = x1;
        bend = Acting.rad(kind == Side.ARM ? -degrees : degrees);
        cos = Mth.cos(bend);
        sin = Mth.sin(bend);
    }

    /** {@code u, v}: where its skin begins; {@code ou, ov}: where the outer layer's does; {@code outer}: which of its pixels are there. */
    static void draw(PoseStack.Pose pose, VertexConsumer to, int light, int overlay, Side kind, float x0, float x1, float degrees, int u, int v, int ou, int ov, Skin skin) {
        Limb l = new Limb(pose, to, light, overlay, kind, x0, x1, degrees);
        int w = Math.round(x1 - x0);
        // right side, front, left side, back, as they lie in the skin
        for (int half = 0; half < 2; half++) {
            float a = half == 0 ? kind.top : kind.joint, b = half == 0 ? kind.joint : kind.end;
            int row = v + 4 + half * 6;
            l.wall(x0, 2, x0, -2, a, b, u, row, 4, half);
            l.wall(x0, -2, x1, -2, a, b, u + 4, row, w, half);
            l.wall(x1, -2, x1, 2, a, b, u + 4 + w, row, 4, half);
            l.wall(x1, 2, x0, 2, a, b, u + 8 + w, row, w, half);
        }
        l.cap(kind.top, u + 4, v, w, 0);
        l.cap(kind.end, u + 4 + w, v, w, 1);
        for (int y = 0; y < 12; y++) {
            float top = kind.top + y;
            for (int i = 0; i < 8 + 2 * w; i++) {
                if (!skin.solid(ou + i, ov + 4 + y)) continue;
                float px, pz, qx, qz, nx = 0, nz = 0;
                if (i < 4) { px = qx = x0; pz = 2 - i; qz = pz - 1; nx = -1; }
                else if (i < 4 + w) { px = x0 + i - 4; qx = px + 1; pz = qz = -2; nz = -1; }
                else if (i < 8 + w) { px = qx = x1; pz = -2 + i - 4 - w; qz = pz + 1; nx = 1; }
                else { px = x1 - (i - 8 - w); qx = px - 1; pz = qz = 2; nz = 1; }
                l.cube(px, pz, qx, qz, nx, nz, top, ou + i, ov + 4 + y, y < 6 ? 0 : 1);
            }
        }
        for (int i = 0; i < w * 4; i++) { // its two ends
            int cx = i % w, cz = i / w;
            for (int e = 0; e < 2; e++) if (skin.solid(ou + 4 + cx + e * w, ov + cz)) {
                float y = e == 0 ? kind.top : kind.end, out = e == 0 ? -0.5F : 0.5F;
                l.box(x0 + cx, x0 + cx + 1, Math.min(y, y + out), Math.max(y, y + out), 2 - cz - 1, 2 - cz, ou + 4 + cx + e * w, ov + cz, e);
            }
        }
    }

    /** Where a point of the straight limb is once it is bent. */
    private Vector3f at(float x, float y, float z, int half) {
        // the plane where the halves meet
        float meet = Mth.clamp(z * (float) Math.tan(bend / 2), -4.5F, 4.5F);
        if (half == 0) return new Vector3f(x, Math.min(y, kind.joint - meet), z);
        float d = Math.max(y - kind.joint, meet);
        return new Vector3f(x, kind.joint + d * cos - z * sin, d * sin + z * cos);
    }

    private void wall(float ax, float az, float bx, float bz, float top, float end, float u, float v, float w, int half) {
        // at the joint both halves reach the same line
        float upper = half == 1 ? -99 : top, lower = half == 0 ? 99 : end;
        quad(at(ax, upper, az, half), at(bx, upper, bz, half), at(bx, lower, bz, half), at(ax, lower, az, half), u, v, w, 6);
    }

    private void cap(float y, float u, float v, float w, int half) {
        quad(at(x0, y, 2, half), at(x1, y, 2, half), at(x1, y, -2, half), at(x0, y, -2, half), u, v, w, 4);
    }

    /** One pixel of the outer layer, half a pixel thick, on a wall from (px, pz) to (qx, qz) that looks to (nx, nz). */
    private void cube(float px, float pz, float qx, float qz, float nx, float nz, float top, int u, int v, int half) {
        box(Math.min(px, qx) + Math.min(0, nx) * 0.5F, Math.max(px, qx) + Math.max(0, nx) * 0.5F, top, top + 1, Math.min(pz, qz) + Math.min(0, nz) * 0.5F, Math.max(pz, qz) + Math.max(0, nz) * 0.5F, u, v, half);
    }

    private void box(float ax, float bx, float ay, float by, float az, float bz, int u, int v, int half) {
        Vector3f[] p = new Vector3f[8];
        for (int i = 0; i < 8; i++) p[i] = at((i & 1) == 0 ? ax : bx, (i & 2) == 0 ? ay : by, (i & 4) == 0 ? az : bz, half);
        if (p[0].distanceSquared(p[2]) + p[4].distanceSquared(p[6]) < 1.0E-4F) return; // inside the bend
        quad(p[0], p[1], p[3], p[2], u, v, 1, 1);
        quad(p[5], p[4], p[6], p[7], u, v, 1, 1);
        quad(p[4], p[0], p[2], p[6], u, v, 1, 1);
        quad(p[1], p[5], p[7], p[3], u, v, 1, 1);
        quad(p[4], p[5], p[1], p[0], u, v, 1, 1);
        quad(p[2], p[3], p[7], p[6], u, v, 1, 1);
    }

    /** From the top left of its piece of skin, clockwise as seen from outside. */
    private void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u, float v, float w, float h) {
        Vector3f n = new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
        if (n.lengthSquared() < 1.0E-9F) return;
        n.normalize();
        float in = 0.02F;
        corner(a, u + in, v + in, n);
        corner(d, u + in, v + h - in, n);
        corner(c, u + w - in, v + h - in, n);
        corner(b, u + w - in, v + in, n);
    }

    private void corner(Vector3f p, float u, float v, Vector3f n) {
        to.addVertex(pose, p.x / 16, p.y / 16, p.z / 16).setColor(-1).setUv(u / 64, v / 64).setOverlay(overlay).setLight(light).setNormal(pose, n.x, n.y, n.z);
    }

    /** Which pixels of a skin are there. */
    interface Skin {
        boolean solid(int x, int y);
    }
}
