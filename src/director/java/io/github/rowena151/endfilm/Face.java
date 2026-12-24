package io.github.rowena151.endfilm;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;

/**
 * A face that moves, drawn on the front of a head whose skin has had its own eyes and mouth painted over (film/ingame/face.py, which also says where they were
 * and in which colours). Tracks: {@code eyes} [open right, open left, look aside, look up, pupil], {@code brows} [up right, up left, angry right, angry left],
 * {@code mouth} [open, width, smile, aside, teeth]. Pixels of the skin; x runs from the right of the face, as it is seen, y down from the top of the head.
 */
final class Face {
    private static final float[] EYES = {1, 1, 0, 0, 1}, BROWS = {0, 0, 0, 0}, MOUTH = {0, 1, 0, 0, 0.6F};
    private final int white, iris, brow, lip, lid;
    private final float eyeY, eyeRight, eyeLeft, eyeWide, eyeHigh, irisWide, mouthX, mouthY, mouthWide;

    Face(JsonObject o) {
        white = color(o, "white");
        iris = color(o, "iris");
        brow = color(o, "brow");
        lip = color(o, "lip");
        lid = color(o, "lid");
        eyeY = num(o, "eyeY");
        eyeRight = num(o, "eyeRight");
        eyeLeft = num(o, "eyeLeft");
        eyeWide = num(o, "eyeWide");
        eyeHigh = num(o, "eyeHigh");
        irisWide = num(o, "irisWide");
        mouthX = num(o, "mouthX");
        mouthY = num(o, "mouthY");
        mouthWide = num(o, "mouthWide");
    }

    private static int color(JsonObject o, String key) {
        return 0xFF000000 | Integer.parseInt(o.get(key).getAsString(), 16);
    }

    private static float num(JsonObject o, String key) {
        return o.get(key).getAsFloat();
    }

    void draw(PoseStack.Pose pose, VertexConsumer to, int light, int overlay, Rig rig, double t) {
        Pen p = new Pen(pose, to, light, overlay);
        float[] e = rig.at("eyes", t), b = rig.at("brows", t), m = rig.at("mouth", t);
        if (e == null) e = EYES;
        if (b == null) b = BROWS;
        if (m == null) m = MOUTH;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1, x = i == 0 ? eyeRight : eyeLeft, open = Math.max(0, e[i]), high = eyeHigh * open, low = eyeY + eyeHigh * 0.5F * Math.min(1.25F, 0.5F + open * 0.5F);
            float top = low - high;
            if (high < 0.12F) p.box(x - eyeWide / 2, x + eyeWide / 2, low - 0.22F, low, 0.03F, lid);
            else {
                p.box(x - eyeWide / 2, x + eyeWide / 2, top, low, 0.02F, white);
                float wide = irisWide * Math.min(1.3F, e[4]), room = (eyeWide - wide) / 2, tall = Math.min(high, eyeHigh * 1.15F * e[4]);
                // straight ahead, a pixel person's irises sit on the inner side of the eyes
                float at = Mth.clamp(x - side * room * 0.9F + e[2] * room * 1.9F, x - room, x + room), up = Mth.clamp(low - high / 2 - e[3] * 0.6F, top + tall / 2, low - tall / 2);
                p.box(at - wide / 2, at + wide / 2, up - tall / 2, up + tall / 2, 0.05F, iris);
                p.box(at - wide / 2 + 0.12F, at - wide / 2 + 0.4F, up - tall / 2 + 0.12F, up - tall / 2 + 0.4F, 0.07F, 0xFFFFFFFF);
                p.box(x - eyeWide / 2 - 0.05F, x + eyeWide / 2 + 0.05F, top - 0.2F, top + 0.05F, 0.12F, lid);
            }
            float by = eyeY - eyeHigh * 0.5F - 0.75F - b[i] - Math.max(0, open - 1) * 0.5F;
            p.tilted(x + side * 0.1F, by, eyeWide * 0.62F, 0.27F, side * -b[2 + i], 0.85F, brow);
        }
        mouth(p, m);
    }

    private void mouth(Pen p, float[] m) {
        int n = 10;
        float open = Math.max(0, m[0]), half = mouthWide * 0.5F * Math.max(0.2F, m[1]), x = mouthX + m[3], drop = open * 0.45F;
        for (int i = 0; i < n; i++) {
            float a = -1 + 2F * i / n, c = a + 1F / n, l = x + a * half, r = x + (a + 2F / n) * half;
            float y = mouthY - m[2] * 0.75F * (c * c - 0.25F) + drop * 0.4F, high = open * 1.25F * (float) Math.sqrt(Math.max(0.12F, 1 - c * c));
            if (high < 0.1F) {
                p.box(l, r, y - 0.17F, y + 0.17F, 0.03F, lip);
                continue;
            }
            p.box(l, r, y - high * 0.5F - 0.16F, y + high * 0.5F + 0.2F, 0.02F, lip);
            p.box(l, r, y - high * 0.5F, y + high * 0.5F, 0.04F, 0xFF2A0D10);
            if (open > 0.22F && Math.abs(c) < 0.85F) {
                p.box(l, r, y - high * 0.5F, y - high * 0.5F + Math.min(0.42F, high * 0.35F) * m[4], 0.06F, 0xFFEDE6DA);
                if (Math.abs(c) < 0.6F) p.box(l, r, y + high * 0.5F - high * 0.3F, y + high * 0.5F, 0.05F, 0xFFA9454C);
            }
        }
    }

    /** Draws on the front of the head: flat colours, as far before it as they are told. */
    private record Pen(PoseStack.Pose pose, VertexConsumer to, int light, int overlay) {
        void box(float l, float r, float top, float low, float out, int color) {
            if (r - l < 0.01F || low - top < 0.01F) return;
            if (out < 0.1F) face(l, top, r, top, r, low, l, low, out, color);
            else tilted((l + r) / 2, (top + low) / 2, (r - l) / 2, (low - top) / 2, 0, out, color);
        }

        private void face(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, float out, int color) {
            put(ax, ay, out, color, 0, 0, -1);
            put(dx, dy, out, color, 0, 0, -1);
            put(cx, cy, out, color, 0, 0, -1);
            put(bx, by, out, color, 0, 0, -1);
        }

        /** A little bar that stands off the face. */
        void tilted(float x, float y, float w, float h, float degrees, float out, int color) {
            float c = Mth.cos(Acting.rad(degrees)), s = Mth.sin(Acting.rad(degrees));
            float[] px = {x - w * c + h * s, x + w * c + h * s, x + w * c - h * s, x - w * c - h * s}, py = {y - w * s - h * c, y + w * s - h * c, y + w * s + h * c, y - w * s + h * c};
            face(px[0], py[0], px[1], py[1], px[2], py[2], px[3], py[3], out, color);
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) % 4;
                float nx = py[j] - py[i], ny = px[i] - px[j], long_ = (float) Math.sqrt(nx * nx + ny * ny);
                put(px[i], py[i], out, color, nx / long_, ny / long_, 0);
                put(px[j], py[j], out, color, nx / long_, ny / long_, 0);
                put(px[j], py[j], 0, color, nx / long_, ny / long_, 0);
                put(px[i], py[i], 0, color, nx / long_, ny / long_, 0);
            }
        }

        private void put(float x, float y, float out, int color, float nx, float ny, float nz) {
            to.addVertex(pose, (x - 4) / 16, (y - 8) / 16, (-4 - out) / 16).setColor(color).setUv(0.5F, 0.5F).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }
}
