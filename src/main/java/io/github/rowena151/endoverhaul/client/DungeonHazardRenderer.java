package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.DungeonHazards;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Draws an arena's traps, for {@link TrialCoreRenderer}, so a fighter can read them (gallery finding 7, Dec 21: a blink trap was a few specks, a beam a
 * dotted line). A blink trap is a dark well in a bright violet ring with a wall of light standing on it; stepped on, a
 * second ring closes on its middle until it blinks. A pushing beam lights its whole lane on the floor, chevrons running
 * the way it will shove, filling as the shot nears, then stands as a wall of cyan light as it fires. Cyan is always where
 * a hit lands (pulses, falls, lifts); a violet ring is only a creature about to step out, a star-gold one the wave's leader.
 */
final class DungeonHazardRenderer {
    private static final int VIOLET = 0xB77BFF, PALE = 0xEBDCFF, CYAN = 0x3FE6D2, ICE = 0xC8FFF6, DARK = 0x12061F, GOLD = 0xF2DA8A;
    /** Ticks a falling block is in sight before it lands. */
    private static final float FALL_TICKS = 14;
    private static final int SEGMENTS = 40;

    private DungeonHazardRenderer() {}

    /** Whether {@code core}'s arena has anything of this to draw. */
    static boolean any(TrialCoreBlockEntity core) {
        return !core.arrivals().isEmpty() || !core.hazards().strikes().isEmpty() || !core.hazards().traps().isEmpty() || !core.hazards().beams().isEmpty() || !core.hazards().fired().isEmpty();
    }

    static void render(TrialCoreBlockEntity core, float partial, PoseStack pose, MultiBufferSource buffers) {
        DungeonHazards h = core.hazards();
        if (core.getLevel() == null || !any(core)) return;
        float now = (core.getLevel().getGameTime() % 1_000_000L) + partial;
        long base = core.getLevel().getGameTime() - core.getLevel().getGameTime() % 1_000_000L;
        Vec3 o = Vec3.atLowerCornerOf(core.getBlockPos());
        Matrix4f m = pose.last().pose();
        // the dark of the wells first, then everything that glows
        VertexConsumer flat = buffers.getBuffer(RenderType.debugQuads());
        for (DungeonHazards.Trap t : h.traps()) well(flat, m, t, o, now, base);
        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        for (DungeonHazards.Trap t : h.traps()) ring(glow, m, t, o, now, base);
        for (DungeonHazards.Beam b : h.beams()) lane(glow, m, b, o, now, base);
        for (DungeonHazards.Beam b : h.fired()) shot(glow, m, b, o, now, base);
        for (TrialCoreBlockEntity.Arrival a : core.arrivals()) arrival(glow, m, a, o, now, base);
        for (DungeonHazards.Strike s : h.strikes())
            switch (s.kind()) {
                case PULSE -> pulse(glow, m, s, o, now, base);
                case FALL -> fallMark(glow, m, s, o, now, base);
                case LIFT -> lift(glow, m, s, o, now, base);
            }
        // the falling blocks themselves, last: they are drawn from the block atlas
        for (DungeonHazards.Strike s : h.strikes()) if (s.kind() == DungeonHazards.Kind.FALL) falling(core, s, h.fall(), o, now, base, pose, buffers);
    }

    /** Where a creature is about to step out: a thin violet ring closing on its spot under a rising thread of light; a leader's is wider, in star-gold. */
    private static void arrival(VertexConsumer c, Matrix4f m, TrialCoreBlockEntity.Arrival a, Vec3 o, float now, long base) {
        float all = Math.max(1, a.lands() - a.marked()), f = (now - (a.marked() - base)) / all;
        if (f < 0) return;
        f = Mth.clamp(f, 0, 1);
        float x = (float) (a.at().getX() + 0.5 - o.x), y = (float) (a.at().getY() - o.y) + 0.03F, z = (float) (a.at().getZ() + 0.5 - o.z);
        float r = a.lead() ? 1.3F : 0.7F, q = r + (1 - f) * 0.9F;
        int rgb = a.lead() ? GOLD : VIOLET;
        annulus(c, m, x, y, z, 0, r, rgb, 0.1F + 0.5F * f, rgb, 0.12F * f);
        arc(c, m, x, y + 0.01F, z, r - 0.07F, r, rgb, 0.9F, 0, 1);
        arc(c, m, x, y + 0.02F, z, q - 0.08F, q, PALE, 0.35F + 0.6F * f, 0, 1);
        curtain(c, m, x, y, z, r * 0.9F, 0.3F + 1.3F * f, rgb, 0.45F * f);
        curtain(c, m, x, y, z, 0.1F, (a.lead() ? 5F : 3F) * f, PALE, 0.7F * f);
    }

    /** A pulse: rings gathering on the core while it warns, then a low wall of light running out over the floor. */
    private static void pulse(VertexConsumer c, Matrix4f m, DungeonHazards.Strike s, Vec3 o, float now, long base) {
        float x = (float) (s.at().x - o.x), y = (float) (s.at().y - o.y) + 0.04F, z = (float) (s.at().z - o.z);
        float start = (float) DungeonHazards.PULSE_START, h = (float) DungeonConfig.pulseHeight();
        double front = s.front(now + (double) base);
        if (front < 0) {
            float f = Mth.clamp((now - (s.marked() - base)) / Math.max(1, s.lands() - s.marked()), 0, 1);
            for (int k = 0; k < 3; k++) {
                float g = (now * 0.05F + k / 3F) % 1, q = start + (1 - g) * 2.2F;
                arc(c, m, x, y, z, q - 0.1F, q, CYAN, (0.25F + 0.6F * f) * g, 0, 1);
            }
            arc(c, m, x, y + 0.01F, z, start - 0.1F, start + 0.12F, ICE, 0.4F + 0.6F * f, 0, 1);
            curtain(c, m, x, y, z, start, 0.3F + 0.9F * f, CYAN, 0.7F * f);
            return;
        }
        float rim = DungeonConfig.islandRadius() + 1F, q = Math.min(rim, (float) front), a = Mth.clamp((rim - q) / 2F, 0.25F, 1);
        annulus(c, m, x, y, z, Math.max(0, q - 1.4F), q, CYAN, 0, CYAN, 0.6F * a);
        arc(c, m, x, y + 0.01F, z, q - 0.12F, q + 0.06F, ICE, a, 0, 1);
        curtain(c, m, x, y, z, q, h * 1.5F, ICE, 0.9F * a);
        curtain(c, m, x, y, z, Math.max(0, q - 0.25F), h, CYAN, 0.7F * a);
    }

    /** Where a loose block will land: a cyan ring filling from its edge to its middle. */
    private static void fallMark(VertexConsumer c, Matrix4f m, DungeonHazards.Strike s, Vec3 o, float now, long base) {
        float f = Mth.clamp((now - (s.marked() - base)) / Math.max(1, s.lands() - s.marked()), 0, 1), r = (float) DungeonConfig.fallRadius();
        float x = (float) (s.at().x - o.x), y = (float) (s.at().y - o.y) + 0.04F, z = (float) (s.at().z - o.z);
        annulus(c, m, x, y, z, r * (1 - f), r, CYAN, 0.25F, CYAN, 0.55F);
        arc(c, m, x, y + 0.01F, z, r - 0.1F, r + 0.02F, ICE, 0.95F, 0, 1);
        curtain(c, m, x, y, z, r, 0.45F, CYAN, 0.5F);
    }

    /** The loose block on its way down, in the last ticks of its mark. */
    private static void falling(TrialCoreBlockEntity core, DungeonHazards.Strike s, String block, Vec3 o, float now, long base, PoseStack pose, MultiBufferSource buffers) {
        float left = s.lands() - base - now;
        if (left > FALL_TICKS || left < -1 || core.getLevel() == null) return;
        float up = 0.04F * left * left + 0.1F * left;
        var state = DungeonHazards.fallState(block);
        int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(core.getLevel(), net.minecraft.core.BlockPos.containing(s.at().x, s.at().y + up, s.at().z));
        pose.pushPose();
        pose.translate(s.at().x - o.x, s.at().y - o.y + up + 0.6, s.at().z - o.z);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float) (s.at().x * 37 % 360)));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(left * 9));
        pose.scale(1.2F, 1.2F, 1.2F);
        pose.translate(-0.5, -0.5, -0.5);
        net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffers, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** A lift about to go: rings climbing off its spot, faster as it nears; it stands as a column the moment it throws. */
    private static void lift(VertexConsumer c, Matrix4f m, DungeonHazards.Strike s, Vec3 o, float now, long base) {
        float f = Mth.clamp((now - (s.marked() - base)) / Math.max(1, s.lands() - s.marked()), 0, 1), r = (float) DungeonConfig.liftRadius();
        float x = (float) (s.at().x - o.x), y = (float) (s.at().y - o.y) + 0.04F, z = (float) (s.at().z - o.z);
        annulus(c, m, x, y, z, 0, r, CYAN, 0.05F + 0.5F * f, CYAN, 0.35F);
        arc(c, m, x, y + 0.01F, z, r - 0.1F, r + 0.02F, ICE, 0.95F, 0, 1);
        for (int k = 0; k < 3; k++) {
            float g = (now * (0.03F + 0.05F * f) + k / 3F) % 1;
            arc(c, m, x, y + g * (0.8F + 2.2F * f), z, r * (0.9F - 0.3F * g) - 0.07F, r * (0.9F - 0.3F * g), ICE, (1 - g) * (0.4F + 0.6F * f), 0, 1);
        }
        if (f > 0.9F) curtain(c, m, x, y, z, r * 0.8F, 6F * (f - 0.9F) * 10F, CYAN, 0.8F);
    }

    /** How ready a trap is: 0 just spent, 1 armed. */
    private static float ready(DungeonHazards.Trap t, float now, long base) {
        float left = t.armedAt() - base - now, all = Math.max(1, DungeonConfig.blinkRearmTicks());
        return left <= 0 ? 1 : Mth.clamp(1 - left / all, 0, 1);
    }

    private static void well(VertexConsumer c, Matrix4f m, DungeonHazards.Trap t, Vec3 o, float now, long base) {
        float x = (float) (t.at.getX() + 0.5 - o.x), y = (float) (t.at.getY() - o.y) + 0.02F, z = (float) (t.at.getZ() + 0.5 - o.z);
        float r = (float) DungeonConfig.blinkTrapRadius(), on = ready(t, now, base);
        annulus(c, m, x, y, z, 0, r, DARK, on >= 1 ? 0.92F : 0.35F, DARK, on >= 1 ? 0.8F : 0.25F);
    }

    private static void ring(VertexConsumer c, Matrix4f m, DungeonHazards.Trap t, Vec3 o, float now, long base) {
        float x = (float) (t.at.getX() + 0.5 - o.x), y = (float) (t.at.getY() - o.y) + 0.035F, z = (float) (t.at.getZ() + 0.5 - o.z);
        float r = (float) DungeonConfig.blinkTrapRadius(), on = ready(t, now, base);
        if (on < 1) { // spent: a faint ring filling back up
            arc(c, m, x, y, z, r - 0.1F, r, VIOLET, 0.12F, 0, 1);
            arc(c, m, x, y, z, r - 0.1F, r, VIOLET, 0.4F, 0, on);
            return;
        }
        float wind = t.blinkAt() < 0 ? 0 : Mth.clamp(1 - (t.blinkAt() - base - now) / Math.max(1, DungeonConfig.blinkWindupTicks()), 0.02F, 1);
        float pulse = 0.8F + 0.2F * Mth.sin(now * 0.2F);
        arc(c, m, x, y, z, r - 0.16F, r + 0.02F, wind > 0 ? PALE : VIOLET, pulse, 0, 1);
        annulus(c, m, x, y, z, r, r + 0.7F, VIOLET, 0.45F * pulse, VIOLET, 0);
        // arms turning down into the well
        for (int a = 0; a < 3; a++) {
            float from = now * (0.05F + wind * 0.25F) + a * Mth.TWO_PI / 3;
            for (int i = 0; i < 12; i++) {
                float f0 = i / 12F, f1 = (i + 1) / 12F, a0 = from + f0 * 3.2F, a1 = from + f1 * 3.2F, r0 = r * 0.92F * (1 - f0), r1 = r * 0.92F * (1 - f1), w = 0.17F * (1 - f0) + 0.03F;
                quad(c, m, x + Mth.cos(a0) * r0, y, z + Mth.sin(a0) * r0, x + Mth.cos(a1) * r1, y, z + Mth.sin(a1) * r1,
                        x + Mth.cos(a1 + w) * r1, y, z + Mth.sin(a1 + w) * r1, x + Mth.cos(a0 + w * 1.6F) * r0, y, z + Mth.sin(a0 + w * 1.6F) * r0, VIOLET, 0.75F * (1 - f0 * 0.4F), 0.75F * (1 - f1 * 0.4F));
            }
        }
        curtain(c, m, x, y, z, r, 0.9F + wind * 1.6F, wind > 0 ? PALE : VIOLET, (0.42F + 0.4F * wind) * pulse);
        if (wind > 0) {
            float q = r * 1.9F * (1 - wind);
            arc(c, m, x, y + 0.02F, z, Math.max(0, q - 0.14F), q, PALE, 1, 0, 1);
            curtain(c, m, x, y, z, q, 0.5F, PALE, 0.7F);
        }
    }

    /** A beam's lane while it warns: chevrons run the way it will shove, thickening as the shot nears. */
    private static void lane(VertexConsumer c, Matrix4f m, DungeonHazards.Beam b, Vec3 o, float now, long base) {
        float warn = Math.max(1, DungeonConfig.beamWarnTicks()), f = Mth.clamp(1 - (b.firesAt() - base - now) / warn, 0, 1);
        Line l = Line.of(b, o);
        if (l == null) return;
        float w = (float) DungeonConfig.beamWidth(), y = l.y + 0.04F, blink = f > 0.7F ? 0.75F + 0.25F * Mth.sin(now * 1.6F) : 1;
        // the lane, brighter as it fills, and its two edges
        l.strip(c, m, y, -w, w, CYAN, (0.16F + 0.34F * f) * blink);
        l.strip(c, m, y + 0.01F, -w - 0.06F, -w + 0.08F, ICE, 0.95F * blink);
        l.strip(c, m, y + 0.01F, w - 0.08F, w + 0.06F, ICE, 0.95F * blink);
        l.wall(c, m, y, -w, 0.55F + 0.6F * f, CYAN, 0.4F * blink);
        l.wall(c, m, y, w, 0.55F + 0.6F * f, CYAN, 0.4F * blink);
        // what charges it: a thread of light at chest height
        l.wall2(c, m, l.y + 1.1F, 0, 0.05F + 0.12F * f, ICE, 0.5F + 0.5F * f);
        float step = 1.8F;
        for (float s = l.from + step / 2; s < l.to; s += step) {
            float run = (now * 0.09F) % 1;
            for (int k = 0; k < 2; k++) {
                float v = -w + ((k + run) / 2) * 2 * w; // across the lane, always moving the way it shoves
                boolean pos = l.offset + (l.offset > w ? 0 : l.offset < -w ? 0 : v) >= 0;
                float at = pos ? v : -v, tip = pos ? 0.42F : -0.42F, fade = 1 - Math.abs(v) / w * 0.6F;
                l.chevron(c, m, y + 0.02F, s, at, tip, 0.55F, ICE, (0.5F + 0.5F * f) * fade * blink);
            }
        }
    }

    /** A beam as it fires: a wall of light the lane's width, thinning away. */
    private static void shot(VertexConsumer c, Matrix4f m, DungeonHazards.Beam b, Vec3 o, float now, long base) {
        float f = (now - (b.firesAt() - base)) / Math.max(1, DungeonConfig.beamShowTicks());
        Line l = Line.of(b, o);
        if (l == null || f < -0.5F || f >= 1) return;
        float left = 1 - Math.max(0, f), w = (float) DungeonConfig.beamWidth() * (0.35F + 0.65F * left), y = l.y + 0.04F;
        l.strip(c, m, y, -w, w, CYAN, 0.9F * left);
        for (float v : new float[] {-w, -w / 2, 0, w / 2, w}) l.wall(c, m, y, v, (float) DungeonConfig.beamHeight() * (0.6F + 0.4F * left), v == 0 ? ICE : CYAN, 0.85F * left);
        l.wall2(c, m, l.y + 1.1F, 0, 0.45F * left, ICE, left);
    }

    /** A beam's line over the arena, in the core's space: a point and unit along it, the stretch over the floor, and how far off the core it runs. */
    private record Line(float px, float y, float pz, float ux, float uz, float from, float to, float offset) {
        static Line of(DungeonHazards.Beam b, Vec3 o) {
            double dx = b.b().x - b.a().x, dz = b.b().z - b.a().z, len = Math.hypot(dx, dz);
            if (len < 0.01) return null;
            double ux = dx / len, uz = dz / len, ax = b.a().x - o.x - 0.5, az = b.a().z - o.z - 0.5;
            double foot = -(ax * ux + az * uz), fx = ax + ux * foot, fz = az + uz * foot;
            double off = fx * -uz + fz * ux, half = DungeonHazards.halfLength(off);
            // the core stands on the floor: its own y is where fighters' feet are
            return new Line((float) fx + 0.5F, 0, (float) fz + 0.5F, (float) ux, (float) uz, (float) Math.max(-half, -foot), (float) Math.min(half, len - foot), (float) off);
        }

        float x(float s, float v) {
            return px + ux * s - uz * v;
        }

        float z(float s, float v) {
            return pz + uz * s + ux * v;
        }

        void strip(VertexConsumer c, Matrix4f m, float y, float v0, float v1, int rgb, float a) {
            quad(c, m, x(from, v0), y, z(from, v0), x(to, v0), y, z(to, v0), x(to, v1), y, z(to, v1), x(from, v1), y, z(from, v1), rgb, a, a);
        }

        /** An upright sheet along the lane at {@code v}, fading out at its top. */
        void wall(VertexConsumer c, Matrix4f m, float y, float v, float h, int rgb, float a) {
            quadV(c, m, x(from, v), z(from, v), x(to, v), z(to, v), y, y + h, rgb, a, 0);
        }

        /** An upright band centred on {@code y}. */
        void wall2(VertexConsumer c, Matrix4f m, float y, float v, float half, int rgb, float a) {
            quadV(c, m, x(from, v), z(from, v), x(to, v), z(to, v), y - half, y + half, rgb, a, a);
            strip(c, m, y, v - half, v + half, rgb, a);
        }

        void chevron(VertexConsumer c, Matrix4f m, float y, float s, float v, float tip, float half, int rgb, float a) {
            float t = tip * 0.55F;
            for (int side = -1; side <= 1; side += 2)
                quad(c, m, x(s, v + tip), y, z(s, v + tip), x(s + side * half, v), y, z(s + side * half, v), x(s + side * half, v - t), y, z(s + side * half, v - t), x(s, v + tip - t), y, z(s, v + tip - t), rgb, a, a);
        }
    }

    // ---- shapes; every quad is drawn from both sides ----

    private static void vertex(VertexConsumer c, Matrix4f m, float x, float y, float z, int rgb, float a) {
        c.addVertex(m, x, y, z).setColor((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, (int) (Mth.clamp(a, 0, 1) * 255));
    }

    /** Corners 0..3; the first and last at alpha {@code a0}, the middle two at {@code a1}. */
    private static void quad(VertexConsumer c, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3,
            int rgb, float a0, float a1) {
        vertex(c, m, x0, y0, z0, rgb, a0);
        vertex(c, m, x1, y1, z1, rgb, a1);
        vertex(c, m, x2, y2, z2, rgb, a1);
        vertex(c, m, x3, y3, z3, rgb, a0);
        vertex(c, m, x3, y3, z3, rgb, a0);
        vertex(c, m, x2, y2, z2, rgb, a1);
        vertex(c, m, x1, y1, z1, rgb, a1);
        vertex(c, m, x0, y0, z0, rgb, a0);
    }

    private static void quadV(VertexConsumer c, Matrix4f m, float x0, float z0, float x1, float z1, float y0, float y1, int rgb, float low, float high) {
        quad(c, m, x0, y0, z0, x0, y1, z0, x1, y1, z1, x1, y0, z1, rgb, low, high);
    }

    private static void annulus(VertexConsumer c, Matrix4f m, float x, float y, float z, float r0, float r1, int in, float a0, int out, float a1) {
        for (int i = 0; i < SEGMENTS; i++) {
            float t0 = i * Mth.TWO_PI / SEGMENTS, t1 = (i + 1) * Mth.TWO_PI / SEGMENTS;
            float c0 = Mth.cos(t0), s0 = Mth.sin(t0), c1 = Mth.cos(t1), s1 = Mth.sin(t1);
            for (int side = 0; side < 2; side++) {
                float ca = side == 0 ? c0 : c1, sa = side == 0 ? s0 : s1, cb = side == 0 ? c1 : c0, sb = side == 0 ? s1 : s0;
                vertex(c, m, x + ca * r0, y, z + sa * r0, in, a0);
                vertex(c, m, x + ca * r1, y, z + sa * r1, out, a1);
                vertex(c, m, x + cb * r1, y, z + sb * r1, out, a1);
                vertex(c, m, x + cb * r0, y, z + sb * r0, in, a0);
            }
        }
    }

    private static void arc(VertexConsumer c, Matrix4f m, float x, float y, float z, float r0, float r1, int rgb, float a, float from, float to) {
        for (int i = 0; i < SEGMENTS; i++) {
            float f0 = i / (float) SEGMENTS, f1 = (i + 1) / (float) SEGMENTS;
            if (f0 < from || f0 >= to) continue;
            float t0 = f0 * Mth.TWO_PI, t1 = f1 * Mth.TWO_PI;
            quad(c, m, x + Mth.cos(t0) * r0, y, z + Mth.sin(t0) * r0, x + Mth.cos(t0) * r1, y, z + Mth.sin(t0) * r1, x + Mth.cos(t1) * r1, y, z + Mth.sin(t1) * r1,
                    x + Mth.cos(t1) * r0, y, z + Mth.sin(t1) * r0, rgb, a, a);
        }
    }

    /** A round sheet of light standing on the floor, fading out upward. */
    private static void curtain(VertexConsumer c, Matrix4f m, float x, float y, float z, float r, float h, int rgb, float a) {
        for (int i = 0; i < SEGMENTS; i++) {
            float t0 = i * Mth.TWO_PI / SEGMENTS, t1 = (i + 1) * Mth.TWO_PI / SEGMENTS;
            quadV(c, m, x + Mth.cos(t0) * r, z + Mth.sin(t0) * r, x + Mth.cos(t1) * r, z + Mth.sin(t1) * r, y, y + h, rgb, a, 0);
        }
    }
}
