package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.telegraph.TelegraphParticle;
import io.github.rowena151.endoverhaul.telegraph.TelegraphParticle.Shape;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * An attack's warning on the client ({@code telegraph/Telegraph}): a dark bed that shows on pale End Stone, a bright fill
 * that spreads until the hit lands, a navy and bright edge that thickens with distance, and a low curtain of light on the
 * edge so it reads at eye level. When the hit lands it flashes white-pale, taller, and fades.
 */
final class TelegraphMark extends GroundDraw {
    private static final int FADE = 5;
    /** Every warning up now, for cancelling an attacker's. Render thread only. */
    private static final List<WeakReference<TelegraphMark>> LIVE = new ArrayList<>();

    private final TelegraphParticle o;
    private final TextureAtlasSprite fill, curtain, arrow, solid;
    private final float[] color, light, bed;
    private Vec3 from, to, fromO, toO;
    /** A strip's way and length on the ground; a swing's change as its owner turns. */
    private double fx, fz, len;
    private int fadeFrom = Integer.MAX_VALUE;

    private TelegraphMark(ClientLevel level, double x, double y, double z, TelegraphParticle o, SpriteSet sprites) {
        super(level, x, y, z);
        this.o = o;
        fill = sprites.get(0, 3);
        curtain = sprites.get(1, 3);
        arrow = sprites.get(2, 3);
        solid = sprites.get(3, 3);
        color = new float[] {(o.color() >> 16 & 255) / 255F, (o.color() >> 8 & 255) / 255F, (o.color() & 255) / 255F};
        light = mix(color, WHITE, 0.65F);
        bed = mix(color, new float[] {0, 0, 0.06F}, 0.6F);
        lifetime = Math.max(1, o.warn()) + Math.max(o.flash(), FADE);
        from = new Vec3(x, y, z);
        to = from.add(o.dx(), o.dy(), o.dz());
        if (o.shape() == Shape.BEAM) {
            to = from;
            aim();
        }
        len = Math.hypot(o.dx(), o.dz());
        if (len > 0) {
            fx = o.dx() / len;
            fz = o.dz() / len;
        }
        if (o.shape() == Shape.SWING) follow(1);
        fromO = from;
        toO = to;
    }

    /** A new warning, or null when {@code o} only takes its owner's down. */
    @Nullable
    static TelegraphMark of(ClientLevel level, double x, double y, double z, TelegraphParticle o, SpriteSet sprites) {
        LIVE.removeIf(r -> r.get() == null || !r.get().isAlive() || r.get().level != level);
        if (o.shape() == Shape.CANCEL) {
            for (var r : LIVE) {
                TelegraphMark m = r.get();
                if (m != null && m.o.owner() == o.owner()) m.drop();
            }
            return null;
        }
        var m = new TelegraphMark(level, x, y, z, o, sprites);
        LIVE.add(new WeakReference<>(m));
        return m;
    }

    private static float[] mix(float[] a, float[] b, float t) {
        return new float[] {Mth.lerp(t, a[0], b[0]), Mth.lerp(t, a[1], b[1]), Mth.lerp(t, a[2], b[2])};
    }

    /** Broken off: fades where it is, with no flash. One whose hit has landed plays out. */
    private void drop() {
        if (age < o.warn() && fadeFrom == Integer.MAX_VALUE) fadeFrom = age;
    }

    @Override
    public void tick() {
        if (age++ >= lifetime || age > (long) fadeFrom + FADE) {
            remove();
            return;
        }
        Entity owner = o.owner() < 0 ? null : level.getEntity(o.owner());
        // an owner that is only out of sight keeps its warnings: its hit still lands
        if (owner != null && !owner.isAlive()) drop();
        if (o.shape() != Shape.BEAM) return;
        fromO = from;
        toO = to;
        aim();
    }

    /** A beam's ends now: the spot on its owner it leaves from, turned as its owner is, and its target's middle until it fires. */
    private void aim() {
        Entity owner = o.owner() < 0 ? null : level.getEntity(o.owner()), t = o.target() < 0 ? null : level.getEntity(o.target());
        if (owner != null) from = owner.position().add(new Vec3(o.dx(), o.dy(), o.dz()).yRot(-owner.getYRot() * Mth.DEG_TO_RAD));
        if (t != null && age <= o.warn()) to = t.getBoundingBox().getCenter();
    }

    /** A swing's start and way now: its owner's, until it lands. */
    private void follow(float partial) {
        Entity owner = level.getEntity(o.owner());
        if (owner == null || age > o.warn()) return;
        Vec3 at = owner.getPosition(partial);
        if (Math.abs(at.y - y) > 0.5) forgetGround(); // it climbed: look for the ground round there
        else at = new Vec3(at.x, y, at.z);
        x = at.x;
        y = at.y;
        z = at.z;
        float yaw = Mth.rotLerp(partial, owner.yRotO, owner.getYRot()) * Mth.DEG_TO_RAD;
        fx = -Mth.sin(yaw);
        fz = Mth.cos(yaw);
    }

    @Override
    double expected(double px, double pz) {
        double len2 = o.dx() * o.dx() + o.dz() * o.dz();
        if (o.shape() != Shape.STRIP || len2 < 0.01) return y;
        return y + o.dy() * Mth.clamp(((px - x) * o.dx() + (pz - z) * o.dz()) / len2, 0, 1);
    }

    @Override
    public AABB getRenderBoundingBox(float partial) {
        return switch (o.shape()) {
            case SWING -> new AABB(x, y, z, x, y, z).inflate(o.dx() + 3, 12, o.dx() + 3);
            case BAND -> new AABB(x, y, z, x, y + o.dy(), z).inflate(o.size() + 3, 1, o.size() + 3);
            case STRIP, BEAM -> new AABB(from, to).inflate(o.size() + 3, 12, o.size() + 3);
            default -> new AABB(x, y, z, x, y, z).inflate(o.size() + 3, 12, o.size() + 3);
        };
    }

    @Override
    public void render(VertexConsumer b, Camera camera, float partial) {
        Vec3 cam = camera.getPosition();
        float t = age + partial, warn = Math.max(1, o.warn());
        float full = Mth.clamp(t / warn, 0, 1), show = Mth.clamp(t / 3F, 0, 1);
        boolean landed = t >= warn && fadeFrom == Integer.MAX_VALUE;
        if (landed) show = Mth.clamp(1 - (t - warn) / Math.max(o.flash(), FADE), 0, 1);
        else if (fadeFrom != Integer.MAX_VALUE) show *= Mth.clamp(1 - (t - fadeFrom) / FADE, 0, 1);
        boolean flash = landed && o.flash() > 0;
        // the last third blinks faster, so the moment to move is felt
        float blink = landed || full < 0.66F ? 1 : 0.88F + 0.12F * Mth.sin(t * 1.5F);
        switch (o.shape()) {
            case DISC -> disc(b, cam, full, show * blink, flash, t);
            case RING -> edge(b, cam, o.size(), show, 0.6F, t);
            case WAVE -> {
                double r = Mth.lerp(full, o.dx(), o.size());
                edge(b, cam, r, show, 1.4F, t);
                hoop(b, cam, r, 0.06, color, show * 0.6F, Math.min(1.5, r - o.dx())); // its trail
            }
            case BAND -> band(b, cam, full, show * blink, flash, t);
            case STRIP -> strip(b, cam, full, show * blink, flash, t);
            case SWING -> {
                follow(partial);
                strip(b, cam, full, show * blink, flash, t);
            }
            case BEAM -> beam(b, cam, fromO.lerp(from, partial), toO.lerp(to, partial), full, show, flash, t);
            default -> { }
        }
    }

    /** The edge line's width for something {@code dist} from the eye. */
    private float line(double dist) {
        return LookConfig.TELE_LINE.f() + LookConfig.TELE_FAR.f() * (float) dist;
    }

    /** The height of the light on an edge {@code dist} from the eye, before a warning's own {@code times}. */
    private float high(double dist, float times) {
        float h = LookConfig.TELE_EDGE.f();
        return h <= 0.01F ? 0 : (h * Math.min(1, o.size() / LookConfig.TELE_SMALL.f()) + LookConfig.TELE_EDGE_FAR.f() * (float) dist) * times;
    }

    private static int around(double r) {
        return Mth.clamp(Mth.ceil(r * Mth.TWO_PI / 0.8), 12, 160);
    }

    private void disc(VertexConsumer b, Vec3 cam, float full, float show, boolean flash, float t) {
        float body = LookConfig.TELE_BODY.f();
        int rings = Math.max(1, Mth.ceil(o.size()));
        for (int k = 0; k < rings; k++) {
            double r0 = o.size() * k / rings, r1 = o.size() * (k + 1.0) / rings;
            int n = Mth.clamp(Mth.ceil(r1 * Mth.TWO_PI / 1.2), 10, 110);
            for (int i = 0; i < n; i++) {
                double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
                piece(b, solid, cam, a0, a1, r0, r1, 0.04, flash ? light : bed, show * (flash ? 0.8F : body));
                double f1 = Math.min(r1, o.size() * full);
                if (!flash && f1 > r0) piece(b, fill, cam, a0, a1, r0, f1, 0.06, color, show * Math.min(1, body + 0.25F));
            }
        }
        // the front of the fill: a bright line that meets the edge as the hit lands
        if (!flash && full < 1) hoop(b, cam, o.size() * full, 0.07, light, show, line(cam.distanceTo(new Vec3(x, y, z))) * 0.7);
        edge(b, cam, o.size(), show, flash ? 2.5F : 0.7F + 0.6F * full, t);
    }

    /** A circle's edge: navy outside, bright inside, a curtain of light standing on it ({@code times} its usual height). */
    private void edge(VertexConsumer b, Vec3 cam, double r, float show, float times, float t) {
        double dist = Math.max(0, cam.distanceTo(new Vec3(x, y, z)) - r), w = Math.min(line(dist), r / 3);
        float high = high(dist, times);
        hoop(b, cam, r + w * 0.75, 0.07, NAVY, show, w * 0.75);
        hoop(b, cam, r, 0.08, light, show, w);
        if (high <= 0.01F) return;
        int n = around(r);
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            wall(b, cam, x + Math.cos(a0) * r, z + Math.sin(a0) * r, x + Math.cos(a1) * r, z + Math.sin(a1) * r, high, color, show * 0.85F, i, t);
        }
    }

    /** A sheet of light round the centre from its foot to {@code dy} above, a bright line at both rims, filling upward. */
    private void band(VertexConsumer b, Vec3 cam, float full, float show, boolean flash, float t) {
        double r = o.size(), high = o.dy(), y0 = y - cam.y, dist = Math.max(0, cam.distanceTo(new Vec3(x, y, z)) - r), w = Math.min(line(dist), high / 4);
        float body = LookConfig.TELE_BODY.f() * 0.7F;
        int n = around(r);
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            double x0 = x + Math.cos(a0) * r - cam.x, z0 = z + Math.sin(a0) * r - cam.z, x1 = x + Math.cos(a1) * r - cam.x, z1 = z + Math.sin(a1) * r - cam.z;
            upright(b, x0, z0, x1, z1, y0, y0 + high, flash ? light : bed, show * (flash ? 0.7F : body));
            if (!flash) upright(b, x0, z0, x1, z1, y0, y0 + high * full, color, show * body);
            upright(b, x0, z0, x1, z1, y0, y0 + w, light, show);
            upright(b, x0, z0, x1, z1, y0 + high - w, y0 + high, light, show);
        }
    }

    private void upright(VertexConsumer b, double x0, double z0, double x1, double z1, double y0, double y1, float[] c, float alpha) {
        quad(b, solid, x0, y0, z0, x0, y1, z0, x1, y1, z1, x1, y0, z1, c, alpha, alpha, 0);
    }

    /** A line round the centre whose outer rim is at {@code r}. */
    private void hoop(VertexConsumer b, Vec3 cam, double r, double lift, float[] c, float alpha, double width) {
        int n = around(r);
        for (int i = 0; i < n; i++) piece(b, solid, cam, Math.PI * 2 * i / n, Math.PI * 2 * (i + 1) / n, Math.max(0, r - width), r, lift, c, alpha);
    }

    private void piece(VertexConsumer b, TextureAtlasSprite s, Vec3 cam, double a0, double a1, double r0, double r1, double lift, float[] c, float alpha) {
        double c0 = Mth.cos((float) a0), s0 = Mth.sin((float) a0), c1 = Mth.cos((float) a1), s1 = Mth.sin((float) a1); // the table: thousands a frame
        flat(b, s, cam, x + c0 * r0, z + s0 * r0, x + c0 * r1, z + s0 * r1, x + c1 * r1, z + s1 * r1, x + c1 * r0, z + s1 * r0, lift, c, alpha);
    }

    /** A flat quad on the highest ground under its corners. */
    private void flat(VertexConsumer b, TextureAtlasSprite s, Vec3 cam, double x0, double z0, double x1, double z1, double x2, double z2, double x3, double z3,
            double lift, float[] c, float alpha) {
        double h = Math.max(Math.max(top(x0, z0), top(x1, z1)), Math.max(top(x2, z2), top(x3, z3))) + lift - cam.y;
        floor(b, s, x0 - cam.x, z0 - cam.z, x1 - cam.x, z1 - cam.z, x2 - cam.x, z2 - cam.z, x3 - cam.x, z3 - cam.z, h, c, alpha);
    }

    private void wall(VertexConsumer b, Vec3 cam, double x0, double z0, double x1, double z1, float high, float[] c, float alpha, int k, float t) {
        double h = Math.max(top(x0, z0), top(x1, z1)) + 0.05 - cam.y;
        float up = high * (0.85F + 0.15F * Mth.sin(k * 1.7F + t * 0.25F));
        quad(b, curtain, x0 - cam.x, h, z0 - cam.z, x0 - cam.x, h + up, z0 - cam.z, x1 - cam.x, h + up, z1 - cam.z, x1 - cam.x, h, z1 - cam.z, c, alpha, alpha, 0);
    }

    private void strip(VertexConsumer b, Vec3 cam, float full, float show, boolean flash, float t) {
        if (len < 0.1) return;
        double sx = -fz, sz = fx, half = o.size() / 2.0;
        double dist = near(cam, len, fx, fz);
        float body = LookConfig.TELE_BODY.f(), high = high(dist, flash ? 2.2F : 0.6F + 0.5F * full);
        int n = Math.max(1, Mth.ceil(len)), across = Math.max(1, Mth.ceil(o.size()));
        double step = len / n, w = Math.min(line(dist), half / 2);
        for (int k = 0; k < n; k++) {
            double r0 = k * step, r1 = r0 + step;
            for (int p = 0; p < across; p++) {
                double w0 = -half + o.size() * p / across, w1 = -half + o.size() * (p + 1) / across;
                lane(b, solid, cam, fx, fz, sx, sz, r0, r1, w0, w1, 0.04, flash ? light : bed, show * (flash ? 0.8F : body));
                double f1 = Math.min(r1, len * full);
                if (!flash && f1 > r0) lane(b, fill, cam, fx, fz, sx, sz, r0, f1, w0, w1, 0.06, color, show * Math.min(1, body + 0.25F));
            }
            for (int side = -1; side <= 1; side += 2) {
                double e = side * half, out = side * w * 0.75, in = -side * w;
                lane(b, solid, cam, fx, fz, sx, sz, r0, r1, Math.min(e, e + out), Math.max(e, e + out), 0.07, NAVY, show);
                lane(b, solid, cam, fx, fz, sx, sz, r0, r1, Math.min(e, e + in), Math.max(e, e + in), 0.08, light, show);
                wall(b, cam, x + fx * r0 + sx * e, z + fz * r0 + sz * e, x + fx * r1 + sx * e, z + fz * r1 + sz * e, high, color, show * 0.85F, k, t);
            }
        }
        if (flash) return;
        // arrows running the way it will come
        double size = Mth.clamp(o.size() * 0.7, 0.5, 4.0), gap = size * 1.8;
        for (double r = t * 0.12 % 1 * gap; r + size <= len; r += gap)
            lane(b, arrow, cam, fx, fz, sx, sz, r, r + size, -size / 2, size / 2, 0.1, WHITE, show * 0.9F);
    }

    /** How far the eye is from the lane's line. */
    private double near(Vec3 cam, double len, double fx, double fz) {
        double along = Mth.clamp((cam.x - x) * fx + (cam.z - z) * fz, 0, len);
        return cam.distanceTo(new Vec3(x + fx * along, y, z + fz * along));
    }

    private void lane(VertexConsumer b, TextureAtlasSprite s, Vec3 cam, double fx, double fz, double sx, double sz, double r0, double r1, double w0, double w1,
            double lift, float[] c, float alpha) {
        flat(b, s, cam, x + fx * r0 + sx * w0, z + fz * r0 + sz * w0, x + fx * r1 + sx * w0, z + fz * r1 + sz * w0,
                x + fx * r1 + sx * w1, z + fz * r1 + sz * w1, x + fx * r0 + sx * w1, z + fz * r0 + sz * w1, lift, c, alpha);
    }

    /** A thin steady line that shows the whole aim, a thick one growing along it to the target, then a bar of light. */
    private void beam(VertexConsumer b, Vec3 cam, Vec3 p, Vec3 q, float full, float show, boolean flash, float t) {
        Vec3 d = q.subtract(p);
        double len = d.length();
        if (len < 0.1) return;
        double w = o.size() / 2;
        if (flash) {
            box(b, cam, p, d, 1, w * 1.8, color, show * 0.6F);
            box(b, cam, p, d, 1, w, light, show);
            return;
        }
        double thin = Math.max(0.02, Math.min(w * 0.35, 0.02 + LookConfig.TELE_FAR.f() * Math.max(0, cam.distanceTo(p.add(d.scale(0.5))) - 4) * 0.3));
        box(b, cam, p, d, 1, thin, light, show * 0.7F);
        box(b, cam, p, d, full, w * (0.45 + 0.35 * full) * (1 + 0.12 * Mth.sin(t * 1.3F)), color, show * 0.5F);
        box(b, cam, p, d, full, w * 0.35, light, show);
    }

    /** A square bar from {@code p} along {@code d}, the first {@code part} of it, {@code r} out from its middle; it narrows toward an eye at its end, so the one it aims at still sees past it. */
    private void box(VertexConsumer b, Vec3 cam, Vec3 p, Vec3 d, double part, double r, float[] c, float alpha) {
        Vec3 f = d.normalize(), side = Math.abs(f.y) > 0.98 ? new Vec3(1, 0, 0) : f.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(f);
        Vec3 a = p.subtract(cam), e = a.add(d.scale(part));
        double most = LookConfig.TELE_BEAM_NEAR.get(), ra = Math.min(r, most * a.length()), re = Math.min(r, most * e.length());
        for (int i = 0; i < 4; i++) {
            Vec3 u = corner(side, up, i, ra), v = corner(side, up, i + 1, ra), g = corner(side, up, i, re), h = corner(side, up, i + 1, re);
            quad(b, solid, a.x + u.x, a.y + u.y, a.z + u.z, e.x + g.x, e.y + g.y, e.z + g.z, e.x + h.x, e.y + h.y, e.z + h.z, a.x + v.x, a.y + v.y, a.z + v.z, c, alpha, alpha, 0);
        }
    }

    private static Vec3 corner(Vec3 side, Vec3 up, int i, double r) {
        int q = i & 3;
        return side.scale(q == 0 || q == 3 ? r : -r).add(up.scale(q < 2 ? r : -r));
    }
}
