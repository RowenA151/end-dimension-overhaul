package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.entity.DrifterLook;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** The two thin trails off a gliding Void Drifter's fins: ribbons turned to the camera, thinning and fading behind it. */
final class DrifterTrail {
    private DrifterTrail() {}

    /** Half its width at the fin, blocks, on a large one. */
    private static final double HALF = 0.07;

    /** Drawn with {@code pose} at the Drifter's own place this frame. */
    static void render(VoidDrifter d, float partial, PoseStack pose, MultiBufferSource buffers) {
        DrifterLook look = d.look();
        double opacity = LookConfig.DRIFTER_TRAIL_OPACITY.get();
        if (look.trail().isEmpty() || opacity <= 0) return;
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        Vec3 here = d.getPosition(partial), eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        int n = look.trail().size();
        double wide = HALF * (d.isLarge() ? 1.0 : 0.4);
        for (int side = 1; side >= -1; side -= 2) {
            Vec3 a = look.gliding() ? look.tip(side, partial) : null, sideA = null;
            float solidA = 0;
            int i = 0;
            for (DrifterLook.Mark m : look.trail()) {
                float left = Math.max(0.0F, 1.0F - (i + partial) / n), solid = (float) opacity * left * left * (0.35F + 0.65F * m.speed());
                i++;
                Vec3 b = side > 0 ? m.left() : m.right();
                if (i == 1 && look.gliding()) { // the newest mark is where it will be at the end of this tick: ahead of this frame
                    solidA = solid;
                    continue;
                }
                if (a != null) {
                    Vec3 across = b.subtract(a).cross(eye.subtract(b));
                    if (across.lengthSqr() > 1.0E-8) {
                        Vec3 sideB = across.normalize().scale(wide * (0.3 + 0.7 * left));
                        if (sideA == null) sideA = sideB;
                        quad(out, pose.last().pose(), a.subtract(here), sideA, solidA, b.subtract(here), sideB, solid);
                        sideA = sideB;
                    }
                }
                a = b;
                solidA = solid;
            }
        }
    }

    private static void quad(VertexConsumer out, Matrix4f at, Vec3 a, Vec3 sideA, float solidA, Vec3 b, Vec3 sideB, float solidB) {
        vertex(out, at, a.add(sideA), solidA);
        vertex(out, at, b.add(sideB), solidB);
        vertex(out, at, b.subtract(sideB), solidB);
        vertex(out, at, a.subtract(sideA), solidA);
        vertex(out, at, a.subtract(sideA), solidA);
        vertex(out, at, b.subtract(sideB), solidB);
        vertex(out, at, b.add(sideB), solidB);
        vertex(out, at, a.add(sideA), solidA);
    }

    private static void vertex(VertexConsumer out, Matrix4f at, Vec3 p, float solid) {
        out.addVertex(at, (float) p.x, (float) p.y, (float) p.z).setColor(0.55F, 0.95F, 0.92F, solid);
    }
}
