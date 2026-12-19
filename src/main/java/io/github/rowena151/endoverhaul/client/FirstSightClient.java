package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.enchant.RareVoidEnchants;
import io.github.rowena151.endoverhaul.firstsight.FirstSight;
import io.github.rowena151.endoverhaul.firstsight.GateLine;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

/**
 * First-sight on the client (docs/20): while the player looks through a First-sight spyglass (raised, or zoomed from a
 * Curios slot with Spyglass Improvements' key), the world takes the violet grade and every gate the server sent
 * ({@link FirstSight.Lines}) draws a glowing line toward its pair, pulses running outward; straight up when the pair is in
 * another dimension.
 *
 * <p>The grade is a screen pass after the level: the frame's colour and depth are copied to a target of our own and the
 * {@code first_sight_grade} shader writes the graded colour back, leaving the depth as it was, so the lines drawn after
 * it are still hidden behind terrain and keep their own colours. With an Iris shader pack drawing the world the pass
 * still runs: {@code AFTER_LEVEL} comes after the pack's final pass, onto its finished frame and the world's depth
 * ({@link PackPass}). Only with {@code shaderPackPostEffects} off is the fog tinted violet instead
 * ({@code firstSight.fallbackFogTint}) and a violet wash laid over the frame under the HUD ({@code firstSight.fallbackWash}),
 * since the End's sky ignores the fog.
 * Iris is looked up by reflection ({@link DeckMesh#shaderPackInUse}), so none of this needs it installed.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FirstSightClient {
    private FirstSightClient() {}

    @Nullable
    private static ShaderInstance grade;
    @Nullable
    private static RenderTarget copy;
    /** The grade eases in and out over a few frames rather than snapping. */
    private static float shown;
    private static long lastNanos;

    private static final float[] RIFT_CORE = {0.93F, 0.84F, 1.0F}, RIFT_GLOW = {0.62F, 0.38F, 1.0F};
    private static final float[] FRAME_CORE = {0.85F, 1.0F, 0.96F}, FRAME_GLOW = {0.25F, 0.9F, 0.8F};

    @SubscribeEvent
    static void shaders(RegisterShadersEvent e) {
        grade = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("first_sight_grade"), DefaultVertexFormat.POSITION), s -> grade = s);
        } catch (Exception | LinkageError ex) {
            EndOverhaul.LOGGER.warn("First-sight's grade shader did not load: First-sight shows its gate lines without the violet grade", ex);
        }
    }

    @SubscribeEvent
    static void layers(RegisterGuiLayersEvent e) {
        e.registerBelow(VanillaGuiLayers.CAMERA_OVERLAYS, EndOverhaul.id("first_sight_wash"), FirstSightClient::wash);
    }

    /**
     * The shader-pack fallback's wash: a violet layer over the whole frame (below the spyglass's scope and the HUD).
     * Drawn as part of the GUI, after the pack has finished the frame, so it works whatever the pack does.
     */
    private static void wash(GuiGraphics g, DeltaTracker delta) {
        if (shown <= 0 || Minecraft.getInstance().level == null || !fallback()) return;
        float a = (float) (EndOverhaulConfig.firstSightWash() * shown);
        if (a <= 0.004F) return;
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), (Math.round(a * 255) << 24) | 0x38146B);
    }

    /** A shader pack draws the world and the effects are left to it (client/PackPass): the fallback stands in for the grade. */
    private static boolean fallback() {
        return DeckMesh.shaderPackInUse() && !PackPass.ranLast();
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(FirstSightClient::render);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            FirstSight.clientLines = new FirstSight.Lines("", java.util.List.of());
            shown = 0;
            lastNanos = 0;
            // The copy target is the frame's size and only needed in a world: free it on the way out.
            RenderTarget c = copy;
            copy = null;
            if (c != null) RenderSystem.recordRenderCall(c::destroyBuffers);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> {
            if (shown <= 0 || !fallback()) return;
            float t = (float) (EndOverhaulConfig.firstSightFogTint() * shown);
            e.setRed(e.getRed() + (0.22F - e.getRed()) * t);
            e.setGreen(e.getGreen() + (0.08F - e.getGreen()) * t);
            e.setBlue(e.getBlue() + (0.42F - e.getBlue()) * t);
        });
    }

    /** Whether the player looks through a First-sight spyglass now. */
    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && RareVoidEnchants.firstSight(mc.player);
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0.05F : Math.min(0.25F, (now - lastNanos) / 1.0e9F);
        lastNanos = now;
        boolean on = active();
        shown = on ? Math.min(1F, shown + dt * 4F) : Math.max(0F, shown - dt * 4F);
        if (shown <= 0 || mc.level == null) return;
        // Under a shader pack the grade runs too once the pack's depth is in the main target (client/PackPass).
        if (!DeckMesh.shaderPackInUse() || PackPass.ranLast()) grade(mc, (float) (EndOverhaulConfig.firstSightGrade() * shown));
        if (on) lines(mc, e);
    }

    /** The violet grade over the frame so far, its depth left untouched. */
    private static void grade(Minecraft mc, float strength) {
        ShaderInstance shader = grade;
        if (shader == null || strength <= 0.001F) return;
        RenderTarget main = mc.getMainRenderTarget();
        if (copy == null) copy = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        else if (copy.width != main.width || copy.height != main.height) copy.resize(main.width, main.height, Minecraft.ON_OSX);
        if (main.isStencilEnabled() && !copy.isStencilEnabled()) copy.enableStencil(); // a blit of depth needs matching formats
        GlStateManager._glBindFramebuffer(36008, main.frameBufferId); // GL_READ_FRAMEBUFFER
        GlStateManager._glBindFramebuffer(36009, copy.frameBufferId); // GL_DRAW_FRAMEBUFFER
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, copy.width, copy.height, 16384 | 256, 9728); // colour + depth, nearest
        main.bindWrite(true);
        shader.setSampler("DiffuseSampler", copy.getColorTextureId());
        shader.setSampler("DepthSampler", copy.getDepthTextureId());
        shader.safeGetUniform("Strength").set(strength);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        b.addVertex(0, 0, 0);
        b.addVertex(1, 0, 0);
        b.addVertex(1, 1, 0);
        b.addVertex(0, 1, 0);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    /** Each gate's line toward its pair, drawn as two camera-facing ribbons (a wide faint glow round a bright core). */
    private static void lines(Minecraft mc, RenderLevelStageEvent e) {
        FirstSight.Lines lines = FirstSight.clientLines;
        if (lines.lines().isEmpty() || !lines.dimension().equals(mc.level.dimension().location().toString())) return;
        Vec3 cam = e.getCamera().getPosition();
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = (mc.level.getGameTime() + partial) / 20.0;
        // The configured widths are for an unzoomed view (70 degrees): through the glass's narrow field they shrink in
        // step, so a line reads as the same thin thread on the screen however far the glass zooms.
        double zoom = Math.min(1.0, 1.4281 / Math.max(1.0e-3, e.getProjectionMatrix().m11()));
        double width = EndOverhaulConfig.firstSightLineWidth() * zoom, perBlock = EndOverhaulConfig.firstSightWidthPerBlock() * zoom;
        float alpha = (float) EndOverhaulConfig.firstSightLineAlpha();
        double speed = EndOverhaulConfig.firstSightPulseSpeed();

        Matrix4fStack mv = RenderSystem.getModelViewStack();
        mv.pushMatrix();
        mv.mul(e.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f(e.getProjectionMatrix()), VertexSorting.DISTANCE_TO_ORIGIN);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int quads = 0;
        for (GateLine l : lines.lines()) {
            boolean frame = l.kind() == GateLine.FRAME;
            float[] core = frame ? FRAME_CORE : RIFT_CORE, glow = frame ? FRAME_GLOW : RIFT_GLOW;
            int steps = (int) Math.max(4, Math.min(96, Math.ceil(l.length() / 2.0)));
            double step = l.length() / steps;
            for (int i = 0; i < steps; i++) {
                double s0 = i * step, s1 = (i + 1) * step;
                float x0 = (float) (l.x() + l.dx() * s0 - cam.x), y0 = (float) (l.y() + l.dy() * s0 - cam.y), z0 = (float) (l.z() + l.dz() * s0 - cam.z);
                float x1 = (float) (l.x() + l.dx() * s1 - cam.x), y1 = (float) (l.y() + l.dy() * s1 - cam.y), z1 = (float) (l.z() + l.dz() * s1 - cam.z);
                float a0 = (float) GateLine.brightness(s0, l.length(), l.up(), time, speed, 10.0) * alpha;
                float a1 = (float) GateLine.brightness(s1, l.length(), l.up(), time, speed, 10.0) * alpha;
                // Across the line, facing the eye; wider the further it is, so a far gate's line still reads.
                Vector3f dir = new Vector3f(x1 - x0, y1 - y0, z1 - z0);
                Vector3f mid = new Vector3f((x0 + x1) * 0.5F, (y0 + y1) * 0.5F, (z0 + z1) * 0.5F);
                Vector3f side = dir.cross(mid, new Vector3f());
                if (side.lengthSquared() < 1.0e-8F) continue;
                side.normalize();
                float w0 = (float) (width + perBlock * Math.sqrt(x0 * x0 + y0 * y0 + z0 * z0));
                float w1 = (float) (width + perBlock * Math.sqrt(x1 * x1 + y1 * y1 + z1 * z1));
                ribbon(b, x0, y0, z0, x1, y1, z1, side, w0 * 3.0F, w1 * 3.0F, glow, a0 * 0.4F, a1 * 0.4F);
                ribbon(b, x0, y0, z0, x1, y1, z1, side, w0 * 0.8F, w1 * 0.8F, core, a0, a1);
                quads += 2;
            }
        }
        var mesh = b.build();
        if (mesh != null && quads > 0) BufferUploader.drawWithShader(mesh);
        else if (mesh != null) mesh.close();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.restoreProjectionMatrix();
        mv.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static void ribbon(BufferBuilder b, float x0, float y0, float z0, float x1, float y1, float z1, Vector3f side, float w0, float w1,
            float[] c, float a0, float a1) {
        float h0 = w0 * 0.5F, h1 = w1 * 0.5F;
        b.addVertex(x0 - side.x * h0, y0 - side.y * h0, z0 - side.z * h0).setColor(c[0], c[1], c[2], a0);
        b.addVertex(x0 + side.x * h0, y0 + side.y * h0, z0 + side.z * h0).setColor(c[0], c[1], c[2], a0);
        b.addVertex(x1 + side.x * h1, y1 + side.y * h1, z1 + side.z * h1).setColor(c[0], c[1], c[2], a1);
        b.addVertex(x1 - side.x * h1, y1 - side.y * h1, z1 - side.z * h1).setColor(c[0], c[1], c[2], a1);
    }
}
