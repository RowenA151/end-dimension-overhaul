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
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The End's own sky (polish, Dec 21: "make the surface genuinely read abyss cyan, still dark and moody"). In place of
 * vanilla's flat grey-violet box: a dome in the biome's sky colour (navy and abyss cyan, each biome its own), darker
 * overhead, melting into the fog at the horizon so the islands stand in a cyan haze, its fine grain from
 * {@code abyss_sky.png}, and a field of faint pale-cyan and star-gold stars. Below the horizon it is the fog: the void.
 * How alive a place is shifts it all: where living dragons give life the air leans to a brighter abyss cyan; where
 * there is none it greys toward a cold navy ({@code look.endSky.*}). The fog colour gets the same shift
 * ({@link #fog}, before the veils' own fogs, which win where they apply). Reads no world data but the life value.
 */
public final class AbyssSky {
    private AbyssSky() {}

    private static final ResourceLocation GRAIN = EndOverhaul.id("textures/environment/abyss_sky.png");
    private static final float[] PALE = {0xC8 / 255F, 0xFF / 255F, 0xF6 / 255F}, GOLD = {0xE8 / 255F, 0xDF / 255F, 0xAE / 255F};

    /** The life at the camera, eased in time. */
    private static float life = Float.NaN;
    private static long lastNanos;

    /** Stars: direction xyz, size, brightness, gold (1) or pale (0), phase; rebuilt when the count, size or gold share changes. */
    private static float[] stars = new float[0];
    private static int starsFor = -1;
    private static float starsSize = Float.NaN, starsGold = Float.NaN;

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
        return fog.scale(LookConfig.endSky() ? LookConfig.FOG_SCALE.get() : 0.15);
    }

    private static boolean applies(Camera camera) {
        var level = Minecraft.getInstance().level;
        return LookConfig.endSky() && level != null && level.dimension() == Level.END && camera.getFluidInCamera() == FogType.NONE;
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

    /** Draws the sky; false leaves it to vanilla (config off). */
    public static boolean render(ClientLevel level, float partial, Matrix4f modelView, Camera camera) {
        // Under a shader pack the pack draws its own End sky (docs/14): leave it to vanilla's call, which the pack replaces.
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
        float deep = DeepVeil.depth(camera);
        for (int i = 0; i < 3; i++) s[i] = Mth.lerp(deep, s[i], fog[i]);
        float horizon = (float) LookConfig.HORIZON.get(), up = (float) Math.toRadians(LookConfig.HORIZON_UP.get());
        float grain = (float) LookConfig.SKY_TEXTURE.get() * (1 - deep), dark = 0.35F * (1 - deep);

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        Matrix4f pose = new Matrix4f(modelView);
        // The dome: a cube split into a grid so the colour can run from the zenith to the fog at the horizon.
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        dome(b, pose, s, fr, fg, fb, horizon, up, dark, grain, false);
        BufferUploader.drawWithShader(b.buildOrThrow());
        // Its grain, added over it: the colour again times the grain texture.
        if (grain > 0.001F) {
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ZERO,
                    GlStateManager.DestFactor.ONE);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, GRAIN);
            b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            dome(b, pose, s, fr, fg, fb, horizon, up, dark, grain, true);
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
            var shader = GameRenderer.getPositionColorShader();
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
                vb.drawWithShader(mv, RenderSystem.getProjectionMatrix(), shader);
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

    /** Frees the stars' buffers on the graphics card (leaving a world); the next End sky builds them again. */
    static void release() {
        if (RenderSystem.isOnRenderThread()) closeStarMeshes();
        else RenderSystem.recordRenderCall(AbyssSky::closeStarMeshes);
    }

    private static void closeStarMeshes() {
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

    private static final int GRID = 8;
    /** How high over the horizon the grain is at full strength: the grid's first row above it. */
    private static final float GRAIN_UP = (float) Math.asin(2.0 / GRID / Math.sqrt(1 + 4.0 / (GRID * GRID)));
    private static final float R = 100F;

    /** The six faces of the sky cube, each a GRID x GRID of quads, coloured by height: the plain share, or the share its grain is drawn over ({@code tex}). */
    private static void dome(BufferBuilder b, Matrix4f pose, float[] s, float fr, float fg, float fb, float horizon, float up, float dark, float grain, boolean tex) {
        for (int face = 0; face < 6; face++)
            for (int i = 0; i < GRID; i++)
                for (int j = 0; j < GRID; j++) {
                    vert(b, pose, face, i, j, s, fr, fg, fb, horizon, up, dark, grain, tex);
                    vert(b, pose, face, i, j + 1, s, fr, fg, fb, horizon, up, dark, grain, tex);
                    vert(b, pose, face, i + 1, j + 1, s, fr, fg, fb, horizon, up, dark, grain, tex);
                    vert(b, pose, face, i + 1, j, s, fr, fg, fb, horizon, up, dark, grain, tex);
                }
    }

    /** Each dome corner's cube position and elevation, by (face, i, j): worked out once, not per vertex per frame. */
    private static final float[] DOME = dome();

    private static float[] dome() {
        float[] d = new float[6 * (GRID + 1) * (GRID + 1) * 4];
        for (int face = 0; face < 6; face++)
            for (int i = 0; i <= GRID; i++)
                for (int j = 0; j <= GRID; j++) {
                    float u = i / (float) GRID * 2 - 1, v = j / (float) GRID * 2 - 1;
                    float x, y, z;
                    switch (face) {
                        case 0 -> { x = u; y = 1; z = v; }
                        case 1 -> { x = u; y = -1; z = -v; }
                        case 2 -> { x = u; y = v; z = 1; }
                        case 3 -> { x = -u; y = v; z = -1; }
                        case 4 -> { x = 1; y = v; z = -u; }
                        default -> { x = -1; y = v; z = u; }
                    }
                    float len = (float) Math.sqrt(x * x + y * y + z * z);
                    int o = ((face * (GRID + 1) + i) * (GRID + 1) + j) * 4;
                    d[o] = x;
                    d[o + 1] = y;
                    d[o + 2] = z;
                    d[o + 3] = (float) Math.asin(y / len);
                }
        return d;
    }

    private static void vert(BufferBuilder b, Matrix4f pose, int face, int i, int j, float[] s, float fr, float fg, float fb, float horizon, float up,
            float dark, float grain, boolean tex) {
        float u = i / (float) GRID * 2 - 1, v = j / (float) GRID * 2 - 1;
        int o = ((face * (GRID + 1) + i) * (GRID + 1) + j) * 4;
        float x = DOME[o], y = DOME[o + 1], z = DOME[o + 2];
        float elev = DOME[o + 3];
        // overhead a little darker than the biome's sky; toward the horizon into the fog; under it, the fog
        float zen = Mth.clamp(elev / (float) (Math.PI / 2), 0, 1);
        float r = s[0] * (1 - dark * zen), g = s[1] * (1 - dark * zen), bl = s[2] * (1 - dark * zen);
        float t = elev <= 0 ? 1 : horizon * (1 - smooth(Mth.clamp(elev / up, 0, 1)));
        r = Mth.lerp(t, r, fr);
        g = Mth.lerp(t, g, fg);
        bl = Mth.lerp(t, bl, fb);
        // the grain comes in over the first row of the grid above the horizon; at and under it the dome is the plain fog
        // colour, the same as the far sea (client/VoidSurface), so no ring shows between them
        float gr = grain * Mth.clamp(elev / GRAIN_UP, 0, 1), kk = tex ? gr : 1 - gr;
        var vx = b.addVertex(pose, x * R, y * R, z * R);
        if (tex) vx.setUv((u + 1) * 4, (v + 1) * 4);
        vx.setColor(r * kk, g * kk, bl * kk, 1.0F);
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }
}
