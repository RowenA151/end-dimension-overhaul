package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.entity.DrifterLook;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The two thin trails off a gliding Void Drifter's fins: ribbons turned to the camera, thinning and fading behind it. */
final class DrifterTrail {
    private DrifterTrail() {}

    /** Half its width at the fin, blocks, on a large one. */
    private static final double HALF = 0.09;

    static void register() {
        NeoForge.EVENT_BUS.addListener(DrifterTrail::render);
        PackPass.replay(DrifterTrail::render);
    }

    /** After the sky's sheets and the water, which would cover a ribbon drawn with the Drifter itself. */
    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred()) return;
        Minecraft mc = Minecraft.getInstance();
        double opacity = LookConfig.DRIFTER_TRAIL_OPACITY.get();
        if (mc.level == null || opacity <= 0) return;
        BufferBuilder out = null;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof VoidDrifter d) || d.look().trail().isEmpty() || d.isInvisible()) continue;
            if (out == null) out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            ribbons(d, e.getPartialTick().getGameTimeDeltaPartialTick(false), opacity, out, e.getCamera().getPosition());
        }
        MeshData mesh = out == null ? null : out.build();
        if (mesh == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void ribbons(VoidDrifter d, float partial, double opacity, VertexConsumer out, Vec3 eye) {
        DrifterLook look = d.look();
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
                        quad(out, a.subtract(eye), sideA, solidA, b.subtract(eye), sideB, solid);
                        sideA = sideB;
                    }
                }
                a = b;
                solidA = solid;
            }
        }
    }

    private static void quad(VertexConsumer out, Vec3 a, Vec3 sideA, float solidA, Vec3 b, Vec3 sideB, float solidB) {
        vertex(out, a.add(sideA), solidA);
        vertex(out, b.add(sideB), solidB);
        vertex(out, b.subtract(sideB), solidB);
        vertex(out, a.subtract(sideA), solidA);
    }

    private static void vertex(VertexConsumer out, Vec3 p, float solid) {
        out.addVertex((float) p.x, (float) p.y, (float) p.z).setColor(0.45F, 1.0F, 0.95F, solid);
    }
}
