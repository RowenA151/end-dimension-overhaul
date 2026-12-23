package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.LookConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Draws shafts of light in the world: soft strips turned to the eye, brightest at their source, that widen, fade and slowly
 * come and go. It knows nothing of what casts them: a {@link #source} hands over its shafts each frame ({@link WaterShafts}).
 * Without a shader pack they are drawn before the water, so it lies over them; with one, on the finished picture ({@link PackPass}).
 */
public final class LightShafts {
    private LightShafts() {}

    /**
     * One shaft.
     *
     * @param dir      which way it runs, one block long
     * @param length   blocks from its start to its end
     * @param from     half its width at the start, blocks
     * @param to       half its width at the end
     * @param color    0xRRGGBB
     * @param strength brightness at the start, 0 to 1
     * @param pulse    any number: shafts with different ones come and go at different times
     * @param left     how much of its light is left at its end, 0 to 1
     */
    public record Shaft(Vec3 start, Vec3 dir, double length, double from, double to, int color, float strength, long pulse, float left) {
        public Shaft(Vec3 start, Vec3 dir, double length, double from, double to, int color, float strength, long pulse) {
            this(start, dir, length, from, to, color, strength, pulse, 0);
        }
    }

    private static final List<Consumer<Consumer<Shaft>>> SOURCES = new ArrayList<>();
    /** Strips a shaft is cut into along its length, for an even fade. */
    private static final int STEPS = 4;

    /** Adds a source: called every frame with where to put its shafts. Those past the fog are dropped here. */
    static void source(Consumer<Consumer<Shaft>> source) {
        SOURCES.add(source);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(LightShafts::render);
        PackPass.replay(LightShafts::render);
    }

    private static void render(RenderLevelStageEvent e) {
        if (PackPass.replaying() ? !PackPass.afterPack() || e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS
                : DeckMesh.shaderPackInUse() || e.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 cam = e.getCamera().getPosition();
        double time = mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float fogEnd = FogReach.now().end(), dim = PackPass.afterPack() ? LookConfig.SHAFTS_PACK.f() : 1;
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Consumer<Consumer<Shaft>> source : SOURCES) source.accept(s -> shaft(b, s, cam, fogEnd, time, dim));
        MeshData mesh = b.build();
        if (mesh == null) return;
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        // light only adds, and leaves the target's own alpha be
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    private static void shaft(BufferBuilder b, Shaft s, Vec3 cam, float fogEnd, double time, float dim) {
        Vec3 at = s.start.subtract(cam), mid = at.add(s.dir.scale(s.length / 2));
        double far = mid.length();
        if (far - s.length / 2 >= fogEnd) return;
        Vec3 side = s.dir.cross(mid);
        // looked at along its own length, a flat strip would swing round: it fades
        double off = side.length();
        if (off < 1.0E-3) return;
        side = side.scale(1 / off);
        double alpha = s.strength * dim * Mth.clamp(1 - Math.max(0, far - s.length / 2) / fogEnd, 0, 1) * Mth.clamp(off / 1.5, 0, 1)
                * (0.7 + 0.3 * Math.sin(time * (0.02 + (s.pulse & 7) * 0.003) + (s.pulse >>> 3 & 63)));
        int red = s.color >> 16 & 255, green = s.color >> 8 & 255, blue = s.color & 255;
        for (int k = 0; k < STEPS; k++) {
            double t0 = k / (double) STEPS, t1 = (k + 1) / (double) STEPS;
            Vec3 p0 = at.add(s.dir.scale(t0 * s.length)), p1 = at.add(s.dir.scale(t1 * s.length));
            int a0 = (int) (255 * Mth.clamp(alpha * fade(t0, s.left), 0, 1)), a1 = (int) (255 * Mth.clamp(alpha * fade(t1, s.left), 0, 1));
            for (int half = -1; half <= 1; half += 2) {
                Vec3 q0 = p0.add(side.scale(half * Mth.lerp(t0, s.from, s.to))), q1 = p1.add(side.scale(half * Mth.lerp(t1, s.from, s.to)));
                b.addVertex((float) p0.x, (float) p0.y, (float) p0.z).setColor(red, green, blue, a0);
                b.addVertex((float) p1.x, (float) p1.y, (float) p1.z).setColor(red, green, blue, a1);
                b.addVertex((float) q1.x, (float) q1.y, (float) q1.z).setColor(red, green, blue, 0);
                b.addVertex((float) q0.x, (float) q0.y, (float) q0.z).setColor(red, green, blue, 0);
            }
        }
    }

    private static double fade(double t, float left) {
        return left + (1 - left) * Math.pow(1 - t, 1.3);
    }
}
