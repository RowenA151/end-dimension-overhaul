package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.LookConfig;
import javax.annotation.Nullable;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The End's own sky (polish, Dec 21: "make the surface genuinely read abyss cyan, still dark and moody"). In place of
 * vanilla's flat grey-violet box: a round dome in the biome's sky colour (navy and abyss cyan, each biome its own), darker
 * overhead, melting into the fog at the horizon so the islands stand in a cyan haze, with a fine
 * grain, and a field of faint pale-cyan and star-gold stars. Below the horizon it is the fog: the void.
 * How alive a place is shifts it all: where living dragons give life the air leans to a brighter abyss cyan; where
 * there is none it greys toward a cold navy ({@code look.endSky.*}). The fog colour gets the same shift
 * ({@link #fog}, before the veils' own fogs, which win where they apply). Reads no world data but the life value.
 *
 * <p>The dome is worked out per pixel from the direction looked in (the {@code abyss_sky} shader), so it has no faces,
 * edges or corners (Rowen 2026-12-22: the sky was "clearly a cube"). Without that shader it is a plain sphere, no grain.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AbyssSky {
    private AbyssSky() {}

    private static final float[] PALE = {0xC8 / 255F, 0xFF / 255F, 0xF6 / 255F}, GOLD = {0xE8 / 255F, 0xDF / 255F, 0xAE / 255F};

    /** The life at the camera, eased in time. */
    private static float life = Float.NaN;
    private static long lastNanos;

    /** Stars: direction xyz, size, brightness, gold (1) or pale (0), phase; rebuilt when the count, size or gold share changes. */
    private static float[] stars = new float[0];
    private static int starsFor = -1;
    private static float starsSize = Float.NaN, starsGold = Float.NaN;

    @Nullable
    private static ShaderInstance shader;
    /** The box the shader is drawn on: it only carries the directions, its shape never shows. */
    @Nullable
    private static VertexBuffer box;

    @SubscribeEvent
    static void shaders(RegisterShadersEvent e) {
        shader = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("abyss_sky"), DefaultVertexFormat.POSITION), s -> shader = s);
        } catch (Exception | LinkageError ex) {
            EndOverhaul.LOGGER.warn("The End sky's shader did not load: the sky has no grain", ex);
        }
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> release());
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (ViewportEvent.ComputeFogColor e) -> {
            if (!applies(e.getCamera())) return;
            float[] c = shift(e.getRed(), e.getGreen(), e.getBlue(), lifeAt(e.getCamera()));
            e.setRed(c[0]);
            e.setGreen(c[1]);
            e.setBlue(c[2]);
        });
    }

    /** The End's fog from a biome fog colour (vanilla: 0.15 of it). */
    public static Vec3 fogScale(Vec3 fog) {
        return fog.scale(LookConfig.endSky() ? Mth.lerp(EndLight.open(), LookConfig.FOG_SCALE_CAVE.get(), LookConfig.FOG_SCALE.get()) : 0.15);
    }

    private static boolean applies(Camera camera) {
        var level = Minecraft.getInstance().level;
        return LookConfig.endSky() && level != null && level.dimension() == Level.END && camera.getFluidInCamera() == FogType.NONE;
    }

    /** The life at the camera as last eased, 0..1. */
    static float life() {
        return Float.isNaN(life) ? 0 : life;
    }

    /** The life at the camera (0 quiet .. 1 a living domain), eased over {@code look.endSky.easeSeconds}. */
    private static float lifeAt(Camera camera) {
        var level = Minecraft.getInstance().level;
        var p = camera.getPosition();
        float want = (float) Mth.clamp(io.github.rowena151.endoverhaul.domain.DomainSync.clientLife(level.dimension(), p.x, p.z), 0, 1);
        long now = System.nanoTime();
        double dt = lastNanos == 0 ? 0 : Math.min(0.25, (now - lastNanos) / 1.0E9);
        lastNanos = now;
        double ease = LookConfig.EASE.get();
        if (Float.isNaN(life) || ease <= 0 || dt == 0) life = want;
        else life += (want - life) * (float) Math.min(1.0, dt / ease);
        return life;
    }

    /**
     * A colour shifted by how alive the place is: toward {@code aliveTint} (lifted) with life, toward a grey navy of its
     * own brightness without.
     */
    static float[] shift(float r, float g, float b, float life) {
        float q = (float) LookConfig.QUIET_GREY.get() * (1 - life);
        float lum = r * 0.3F + g * 0.59F + b * 0.11F;
        r = Mth.lerp(q, r, lum * 0.75F);
        g = Mth.lerp(q, g, lum * 0.95F);
        b = Mth.lerp(q, b, lum * 1.2F);
        float a = Mth.clamp((float) LookConfig.ALIVE_LIFT.get() * life, 0, 1);
        int t = LookConfig.ALIVE_TINT.i();
        float tr = (t >> 16 & 255) / 255F, tg = (t >> 8 & 255) / 255F, tb = (t & 255) / 255F;
        // the tint at a moody brightness: about the fog's own, a little over
        float k = Math.max(lum * 1.6F, 0.12F) / Math.max(0.05F, tr * 0.3F + tg * 0.59F + tb * 0.11F);
        float[] c = {Mth.lerp(a, r, tr * k), Mth.lerp(a, g, tg * k), Mth.lerp(a, b, tb * k)};
        // keep it moody: a storm's lightning flash or a bright biome must not turn the air into a lit screen
        float max = (float) LookConfig.SKY_MAX.get(), top = Math.max(c[0], Math.max(c[1], c[2]));
        if (top > max) for (int i = 0; i < 3; i++) c[i] *= max / top;
        return c;
    }

    /** What this frame's sky was drawn with; null: vanilla or a pack drew it. */
    @Nullable
    private static float[] drawn;

    /** Gives {@code s} this frame's sky, so it can paint with it ({@link FarLand#air}); where the sky isn't ours, the fog's one colour. */
    static void colours(ShaderInstance s) {
        float[] f = RenderSystem.getShaderFogColor(), c = drawn != null ? drawn : new float[] {f[0], f[1], f[2], f[0], f[1], f[2], 1, 0.5F, 0, 0, 0, 0.9F};
        s.safeGetUniform("SkyColor").set(c[0], c[1], c[2]);
        s.safeGetUniform("HazeColor").set(c[3], c[4], c[5]);
        s.safeGetUniform("Haze").set(c[6], c[7]);
        s.safeGetUniform("Darken").set(c[8]);
        s.safeGetUniform("Grain").set(c[9]);
        s.safeGetUniform("Glow").set(c[10], c[11]);
    }

    /** Draws the sky; false leaves it to vanilla (config off). */
    public static boolean render(ClientLevel level, float partial, Matrix4f modelView, Camera camera) {
        // Under a shader pack the pack draws its own End sky (docs/14): leave it to vanilla's call, which the pack replaces.
        drawn = null;
        if (!LookConfig.endSky() || DeckMesh.shaderPackInUse()) return false;
        FogRenderer.levelFogColor();
        float[] fog = RenderSystem.getShaderFogColor();
        float fr = fog[0], fg = fog[1], fb = fog[2];
        Vec3 sky = level.getSkyColor(camera.getPosition(), partial);
        float bright = (float) LookConfig.SKY_BRIGHT.get();
        float l = Float.isNaN(life) ? 0.5F : life;
        float[] s = shift((float) sky.x * bright, (float) sky.y * bright, (float) sky.z * bright, l);
        // Inside the deep layer the whole sky is its fog: far rock there fades to that colour, so against any other it stands
        // as a flat, hard-edged cut-out.
        // The same inside a storm's fog: the Spire stood in it as a flat violet shape on a teal, starry sky.
        // And inside the Starveil's band, where the sky islands stood out so.
        float deep = Math.max(Math.max(DeepVeil.depth(camera), Starveil.band(camera)), StormFog.drawn());
        for (int i = 0; i < 3; i++) s[i] = Mth.lerp(deep, s[i], fog[i]);
        float horizon = (float) LookConfig.HORIZON.get(), up = (float) Math.toRadians(LookConfig.HORIZON_UP.get());
        float grain = (float) LookConfig.SKY_TEXTURE.get() * (1 - deep), dark = 0.35F * (1 - deep);
        // but a storm's sky is not one flat colour: it darkens overhead and is mottled like breath hanging in the air
        float storm = StormFog.drawn() * (1 - DeepVeil.depth(camera));
        grain += storm * (float) LookConfig.STORM_MOTTLE.get();
        dark += storm * (float) LookConfig.STORM_DARK.get();

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        Matrix4f pose = new Matrix4f(modelView);
        RenderSystem.disableBlend();
        drawn = new float[] {s[0], s[1], s[2], fr, fg, fb, horizon, up, dark, grain,
                (float) LookConfig.SIDE_GLOW.get() * EndLight.open() * (1 - deep), (float) Math.toRadians(LookConfig.SIDE_GLOW_UP.get())};
        if (shader != null) {
            colours(shader);
            if (box == null) box = buildBox();
            box.bind();
            box.drawWithShader(new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose), RenderSystem.getProjectionMatrix(), shader);
            VertexBuffer.unbind();
        } else {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            sphere(b, pose, s, fr, fg, fb, horizon, up, dark);
            BufferUploader.drawWithShader(b.buildOrThrow());
        }
        // The stars, added: faint, pale cyan and star-gold, fading into the haze toward the horizon.
        int n = LookConfig.STARS.i();
        if (n > 0 && deep < 1) {
            float size = (float) LookConfig.STAR_SIZE.get(), gold = (float) LookConfig.STAR_GOLD.get();
            if (starsFor != n || starsSize != size || starsGold != gold) {
                build(n, size, gold);
                starMeshUp = Float.NaN;
            }
            if (starMeshUp != up) buildStarMeshes(up);
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ZERO,
                    GlStateManager.DestFactor.ONE);
            var starShader = GameRenderer.getPositionColorShader();
            float max = (float) LookConfig.STAR_BRIGHT.get() * (1 - deep), tw = (float) LookConfig.STAR_TWINKLE.get();
            double time = level.getGameTime() + partial;
            // the meshes are built in the sky's own space: draw them as the old per-frame vertices were (pose, then the model-view)
            Matrix4f mv = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose);
            for (int g = 0; g < PHASES; g++) {
                VertexBuffer vb = starMeshes[g];
                if (vb == null) continue;
                // each group's twinkle, its phase the group's; the vertex alpha already holds each star's brightness and haze fade
                float a = max * (1 - tw + tw * (0.5F + 0.5F * (float) Math.sin(time * 0.05 + phase(g))));
                if (a <= 0.001F) continue;
                RenderSystem.setShaderColor(1, 1, 1, a);
                vb.bind();
                vb.drawWithShader(mv, RenderSystem.getProjectionMatrix(), starShader);
            }
            VertexBuffer.unbind();
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        return true;
    }

    /**
     * Twinkle phase groups (perf pass 2026-12-21): the stars are built once into one vertex buffer per group of nearby
     * twinkle phases, instead of every star tessellated (with its trig and its vectors) every frame; a group's twinkle
     * is set per frame by the shader colour. A star's phase moves by at most half a group's width (pi / 32).
     */
    private static final int PHASES = 32;
    private static final VertexBuffer[] starMeshes = new VertexBuffer[PHASES];
    /** The haze height the meshes were built for; NaN: they must be built. */
    private static float starMeshUp = Float.NaN;

    /** Frees the sky's buffers on the graphics card (leaving a world); the next End sky builds them again. */
    static void release() {
        if (RenderSystem.isOnRenderThread()) closeMeshes();
        else RenderSystem.recordRenderCall(AbyssSky::closeMeshes);
    }

    private static void closeMeshes() {
        if (box != null) box.close();
        box = null;
        starMeshUp = Float.NaN;
        for (int g = 0; g < PHASES; g++) {
            if (starMeshes[g] != null) starMeshes[g].close();
            starMeshes[g] = null;
        }
    }

    private static float phase(int g) {
        return (g + 0.5F) * 6.283F / PHASES;
    }

    private static int group(float phase) {
        return Math.floorMod((int) Math.floor(phase / 6.283F * PHASES), PHASES);
    }

    /** Builds the star groups' vertex buffers (on the render thread) for the current stars and haze height. */
    private static void buildStarMeshes(float up) {
        Matrix4f id = new Matrix4f();
        for (int g = 0; g < PHASES; g++) {
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            for (int i = 0; i < starsFor; i++) {
                int o = i * 7;
                if (group(stars[o + 6]) != g) continue;
                float y = stars[o + 1];
                // under the haze near the horizon they fade out
                float fade = Mth.clamp((float) Math.asin(y) / Math.max(0.05F, up * 0.8F), 0, 1);
                float a = stars[o + 4] * fade;
                if (a <= 0.001F) continue;
                float[] c = stars[o + 5] > 0.5F ? GOLD : PALE;
                SkyDraw.glow(b, id, stars[o], y, stars[o + 2], stars[o + 3] * 2.2F, c, a * 0.25F, 6);
                SkyDraw.glow(b, id, stars[o], y, stars[o + 2], stars[o + 3] * 0.7F, c, a, 5);
            }
            MeshData mesh = b.build();
            if (mesh == null) {
                if (starMeshes[g] != null) starMeshes[g].close();
                starMeshes[g] = null;
                continue;
            }
            if (starMeshes[g] == null) starMeshes[g] = new VertexBuffer(VertexBuffer.Usage.STATIC);
            starMeshes[g].bind();
            starMeshes[g].upload(mesh);
        }
        VertexBuffer.unbind();
        starMeshUp = up;
    }

    private static void build(int n, float size, float gold) {
        RandomSource r = RandomSource.create(0x3FE6D2L);
        stars = new float[n * 7];
        for (int i = 0; i < n; i++) {
            // uniform over the upper half of the sphere
            double y = r.nextDouble() * 0.98 + 0.02, a = r.nextDouble() * Math.PI * 2, h = Math.sqrt(1 - y * y);
            int o = i * 7;
            stars[o] = (float) (Math.cos(a) * h);
            stars[o + 1] = (float) y;
            stars[o + 2] = (float) (Math.sin(a) * h);
            float big = r.nextFloat();
            stars[o + 3] = size * (0.45F + 1.1F * big * big * big);
            stars[o + 4] = 0.25F + 0.75F * r.nextFloat() * r.nextFloat();
            stars[o + 5] = r.nextFloat() < gold ? 1 : 0;
            stars[o + 6] = r.nextFloat() * 6.283F;
        }
        starsFor = n;
        starsSize = size;
        starsGold = gold;
    }

    private static final float R = 100F, BOX = 50F;

    /** The six faces round the eye that the shader is drawn on, near enough that no far plane cuts a corner off. */
    private static VertexBuffer buildBox() {
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        int[][] round = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int axis = 0; axis < 3; axis++)
            for (int side = -1; side <= 1; side += 2)
                for (int[] c : round) {
                    float[] p = new float[3];
                    p[axis] = side * BOX;
                    p[(axis + 1) % 3] = c[0] * BOX;
                    p[(axis + 2) % 3] = c[1] * BOX;
                    b.addVertex(p[0], p[1], p[2]);
                }
        VertexBuffer vb = new VertexBuffer(VertexBuffer.Usage.STATIC);
        vb.bind();
        vb.upload(b.buildOrThrow());
        VertexBuffer.unbind();
        return vb;
    }

    /** The fallback sphere's rows from nadir to zenith (even, so one lies on the horizon) and its columns. */
    private static final int ROWS = 36, COLUMNS = 32;
    /** How high over the horizon the haze is at its own strength, radians (the shader's GRAIN_UP). */
    private static final float HAZE_IN = 0.245F;

    private static void sphere(BufferBuilder b, Matrix4f pose, float[] s, float fr, float fg, float fb, float horizon, float up, float dark) {
        for (int i = 0; i < ROWS; i++)
            for (int j = 0; j < COLUMNS; j++) {
                vert(b, pose, i, j, s, fr, fg, fb, horizon, up, dark);
                vert(b, pose, i, j + 1, s, fr, fg, fb, horizon, up, dark);
                vert(b, pose, i + 1, j + 1, s, fr, fg, fb, horizon, up, dark);
                vert(b, pose, i + 1, j, s, fr, fg, fb, horizon, up, dark);
            }
    }

    /** One corner of the fallback sphere, coloured as the shader does: darker overhead, into the fog at the horizon, the fog under it. */
    private static void vert(BufferBuilder b, Matrix4f pose, int row, int column, float[] s, float fr, float fg, float fb, float horizon, float up,
            float dark) {
        float elev = (row / (float) ROWS - 0.5F) * Mth.PI, turn = column * Mth.TWO_PI / COLUMNS;
        float y = Mth.sin(elev), h = Mth.cos(elev), shade = 1 - dark * Math.max(0, y);
        float t = Mth.lerp(smooth(Mth.clamp(elev / HAZE_IN, 0, 1)), 1, horizon) * (1 - smooth(Mth.clamp(elev / up, 0, 1)));
        b.addVertex(pose, Mth.cos(turn) * h * R, y * R, Mth.sin(turn) * h * R)
                .setColor(Mth.lerp(t, s[0] * shade, fr), Mth.lerp(t, s[1] * shade, fg), Mth.lerp(t, s[2] * shade, fb), 1.0F);
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }
}
