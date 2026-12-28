package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The surface of the void-tear sea, seen from above: a near-black shade over the tears that fades into the fog with
 * distance, so from the islands the sea reads as vanilla's void (Rowen 2026-12-17: "make the void read as void"). Shade
 * tiles out to the fog, then a wide ring to the horizon; never drawn from inside the tears. Optional faint stars lying on it (config
 * voidSurfaceStars, off by default), fixed in the world.
 */
public final class VoidSurface {
    private VoidSurface() {}

    /** Height of the drawn surface: just over a tear source's own top (the sea level less 1, plus 8/9) so it hides it. */
    static final float Y = io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL - 0.04F;
    /** Near-black with the faintest violet, the void's own colour. */
    private static final float VR = 0.012F, VG = 0.006F, VB = 0.022F;

    private static final LongArrayList TILES = new LongArrayList();
    private static long tilesAt = Long.MIN_VALUE, tilesTime = Long.MIN_VALUE;
    private static int tilesRange = -1;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(VoidSurface::render);
        PackPass.replay(VoidSurface::render); // under a shader pack: after it (client/PackPass)
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> {
            TILES.clear();
            tilesTime = Long.MIN_VALUE;
        });
    }

    /**
     * The chunks around the camera that get a shaded tile of their own: a square out to just past where the fog
     * closes in (beyond it the shade is one flat colour, drawn as four wide quads instead). Loaded or not, so the shade
     * never stops where the loaded chunks do.
     */
    private static void tiles(Minecraft mc, int ccx, int ccz, int range) {
        long at = ChunkPos.asLong(ccx, ccz), time = mc.level.getGameTime();
        if (at == tilesAt && range == tilesRange && time - tilesTime < 20 && time >= tilesTime) return;
        tilesAt = at;
        tilesRange = range;
        tilesTime = time;
        TILES.clear();
        for (int dx = -range; dx <= range; dx += step(range))
            for (int dz = -range; dz <= range; dz += step(range))
                TILES.add(ChunkPos.asLong(ccx + dx, ccz + dz));
    }

    /** How many chunks wide a tile is: over far land (Distant Horizons) the shade fades slowly, and wide tiles hold it as well. */
    private static int step(int range) {
        return Math.max(1, range / 16);
    }

    private static final net.minecraft.resources.ResourceLocation STAR = io.github.rowena151.endoverhaul.EndOverhaul.id("textures/environment/void_star.png");
    /** Star colours: the portal's pale teal, cyan, lilac and white. */
    private static final float[][] STAR_COLOURS = {{0.55F, 0.95F, 0.90F}, {0.62F, 0.80F, 1.0F}, {0.82F, 0.70F, 1.0F}, {0.95F, 0.95F, 1.0F}};

    private static void render(RenderLevelStageEvent e) {
        // After the translucent layer: the tears are drawn by then, and the wash and stars lie over them. (A known gap:
        // seen through glass or another translucent block, the sea shows bare there; drawing earlier would put the
        // tears over the wash.) The alpha blends too: Fabulous composites the layer this is drawn on, and drops every pixel
        // left at alpha 0, which cut the wash off with a hard rim where the loaded tears end (seen 2026-12-22).
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !EndOverhaulConfig.voidSurface() || PackPass.deferred()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.END) return;
        var cam = e.getCamera().getPosition();
        if (cam.y <= Y + 0.05) return; // in the tears (or level with them): their own view
        // Under water a pack has laid its water's fog over the frame already: the shade on top cut black holes in it.
        if (PackPass.afterPack() && e.getCamera().getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return;
        FogReach planes = FogReach.now();
        float fogStart = planes.start(), fogEnd = planes.end();
        // Tiles out to the fog's end (past it every tile is the same colour); the rest of the way is the outer ring.
        int range = Mth.clamp(Mth.ceil(fogEnd / 16.0F) + 1, 2, 64), wide = step(range) * 16;
        range = range / step(range) * step(range); // whole tiles from the middle one out
        // The far plane is 4 render distances out (GameRenderer.getDepthFar); stay inside it.
        float reach = Math.min(EndOverhaulConfig.voidSurfaceReach(), mc.options.getEffectiveRenderDistance() * 64 - 16);
        int ccx = Mth.floor(cam.x) >> 4, ccz = Mth.floor(cam.z) >> 4;
        tiles(mc, ccx, ccz, range);

        float y = (float) (Y - cam.y);
        // This stage runs with the camera's rotation already on the model-view matrix; positions are camera-relative.
        Matrix4f pose = new Matrix4f();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        PackPass.lay(true);
        RenderSystem.setShaderColor(1, 1, 1, 1);

        // The shade: near-black over the tears near by, into the fog's colour with distance.
        float tint = (float) EndOverhaulConfig.voidSurfaceTint();
        packFog = CloseFog.allRound();
        laid = PackPass.ours();
        dim = (float) EndOverhaulConfig.voidSurfaceFogDim(); // read once a frame, not once a vertex
        float[] fog = RenderSystem.getShaderFogColor();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < TILES.size(); i++) {
            long t = TILES.getLong(i);
            float x0 = (float) ((ChunkPos.getX(t) << 4) - cam.x), z0 = (float) ((ChunkPos.getZ(t) << 4) - cam.z);
            wash(b, pose, x0, y, z0, tint, fog, fogStart, fogEnd);
            wash(b, pose, x0, y, z0 + wide, tint, fog, fogStart, fogEnd);
            wash(b, pose, x0 + wide, y, z0 + wide, tint, fog, fogStart, fogEnd);
            wash(b, pose, x0 + wide, y, z0, tint, fog, fogStart, fogEnd);
        }
        // The outer ring, from the tiled square out to a round horizon at the reach: rays from the camera, each from
        // where it leaves the square to the reach, joined into quads. Past the fog it is all one colour; a longer fog fades on over it.
        float in0 = (float) (((ccx - range) << 4) - cam.x), in1 = (float) (((ccx + range) << 4) + wide - cam.x);
        float jn0 = (float) (((ccz - range) << 4) - cam.z), jn1 = (float) (((ccz + range) << 4) + wide - cam.z);
        float out = Math.max(reach, (float) Math.sqrt(Math.max(in0 * in0, in1 * in1) + Math.max(jn0 * jn0, jn1 * jn1)) + 16);
        double[] ang = new double[RING + 4];
        for (int k = 0; k < RING; k++) ang[k] = k * Math.PI * 2 / RING;
        ang[RING] = Math.atan2(jn0, in0); ang[RING + 1] = Math.atan2(jn0, in1); ang[RING + 2] = Math.atan2(jn1, in1); ang[RING + 3] = Math.atan2(jn1, in0);
        for (int k = RING; k < RING + 4; k++) if (ang[k] < 0) ang[k] += Math.PI * 2;
        java.util.Arrays.sort(ang);
        for (int k = 0; k < ang.length; k++) {
            double t0 = ang[k], t1 = k + 1 < ang.length ? ang[k + 1] : ang[0] + Math.PI * 2;
            if (t1 - t0 < 1e-6) continue;
            float c0 = (float) Math.cos(t0), s0 = (float) Math.sin(t0), c1 = (float) Math.cos(t1), s1 = (float) Math.sin(t1);
            float e0 = edge(c0, s0, in0, in1, jn0, jn1), e1 = edge(c1, s1, in0, in1, jn0, jn1);
            wash(b, pose, c0 * e0, y, s0 * e0, tint, fog, fogStart, fogEnd);
            wash(b, pose, c0 * out, y, s0 * out, tint, fog, fogStart, fogEnd);
            wash(b, pose, c1 * out, y, s1 * out, tint, fog, fogStart, fogEnd);
            wash(b, pose, c1 * e1, y, s1 * e1, tint, fog, fogStart, fogEnd);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());

        // The stars: soft points, each at a place in the world seeded by its chunk, glowing additively; they face the
        // camera (a flat point would vanish edge-on) but stay where they are.
        int per = EndOverhaulConfig.voidStarsPerChunk(), starRange = EndOverhaulConfig.voidStarRange();
        if (per > 0) {
            float size = (float) EndOverhaulConfig.voidStarSize(), bright = (float) EndOverhaulConfig.voidStarBrightness();
            float twinkle = (float) EndOverhaulConfig.voidStarTwinkle(), speed = (float) EndOverhaulConfig.voidStarTwinkleSpeed();
            double time = mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false);
            var left = e.getCamera().getLeftVector();
            var up = e.getCamera().getUpVector();
            RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                    com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE, com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ZERO,
                    com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, STAR);
            b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int cx = ccx - starRange; cx <= ccx + starRange; cx++)
                for (int cz = ccz - starRange; cz <= ccz + starRange; cz++) {
                if ((cx - ccx) * (cx - ccx) + (cz - ccz) * (cz - ccz) > starRange * starRange) continue;
                long t = ChunkPos.asLong(cx, cz);
                long h = t * 0x9E3779B97F4A7C15L + 0x5EED;
                for (int k = 0; k < per; k++) {
                    h = mix(h + k);
                    float sx = (float) ((cx << 4) + unit(h, 1) * 16 - cam.x), sz = (float) ((cz << 4) + unit(h, 2) * 16 - cam.z);
                    float d = (float) Math.sqrt(sx * sx + y * y + sz * sz);
                    float fade = 1.0F - Mth.clamp((d - fogStart) / (fogEnd - fogStart), 0.0F, 1.0F);
                    // Most stars faint and small, a few bright and larger.
                    float mag = (float) Math.pow(unit(h, 3), 3.0);
                    float tw = 1.0F - twinkle * (0.5F + 0.5F * Mth.sin((float) (time * speed * (0.6 + unit(h, 4)) + unit(h, 5) * Math.PI * 2)));
                    float a = bright * (0.25F + 0.75F * mag) * tw * fade;
                    if (a < 0.02F) continue;
                    float r = size * (0.35F + 0.65F * mag);
                    float[] c = STAR_COLOURS[(int) (unit(h, 6) * STAR_COLOURS.length) % STAR_COLOURS.length];
                    float lx = left.x() * r, ly = left.y() * r, lz = left.z() * r, ux = up.x() * r, uy = up.y() * r, uz = up.z() * r;
                    float py = y + 0.02F + r * 0.5F;
                    b.addVertex(pose, sx + lx - ux, py + ly - uy, sz + lz - uz).setUv(0, 1).setColor(c[0], c[1], c[2], a);
                    b.addVertex(pose, sx - lx - ux, py - ly - uy, sz - lz - uz).setUv(1, 1).setColor(c[0], c[1], c[2], a);
                    b.addVertex(pose, sx - lx + ux, py - ly + uy, sz - lz + uz).setUv(1, 0).setColor(c[0], c[1], c[2], a);
                    b.addVertex(pose, sx + lx + ux, py + ly + uy, sz + lz + uz).setUv(0, 0).setColor(c[0], c[1], c[2], a);
                }
            }
            var mesh = b.build();
            if (mesh != null) BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        PackPass.lay(false);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    private static long mix(long h) {
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        h *= 0x94D049BB133111EBL;
        return h ^ (h >>> 32);
    }

    private static double unit(long seed, int k) {
        long h = mix(seed + k * 0x632BE59BD9B4E019L);
        return (h >>> 11) * 0x1.0p-53;
    }

    /** Segments of the round horizon. */
    private static final int RING = 64;

    /** Distance along the ray (c, s) from the camera to the edge of the box [x0, x1] x [z0, z1] around it. */
    private static float edge(float c, float s, float x0, float x1, float z0, float z1) {
        float t = Float.MAX_VALUE;
        if (c > 1e-6F) t = Math.min(t, x1 / c); else if (c < -1e-6F) t = Math.min(t, x0 / c);
        if (s > 1e-6F) t = Math.min(t, z1 / s); else if (s < -1e-6F) t = Math.min(t, z0 / s);
        return t;
    }

    private static float dim = 1.0F, packFog;
    /** Under a shader pack: the planes of our own fog that {@link CloseFog} laid over its picture. */
    private static FogReach laid;

    private static void wash(BufferBuilder b, Matrix4f pose, float x, float y, float z, float tint, float[] fog, float fogStart, float fogEnd) {
        float d = (float) Math.sqrt(x * x + y * y + z * z);
        float f = Mth.clamp((d - fogStart) / (fogEnd - fogStart), 0.0F, 1.0F);
        // Under a shader pack (drawn after it, client/PackPass) the pack's own sky and fog meet the horizon, not
        // vanilla's dark fog: the shade fades out with distance instead, so the far sea is left to the pack and no black
        // rim cuts across its sky.
        // Where our own fog closes in it lies over the pack's picture already, sea and sky alike (client/CloseFog): the shade
        // takes its colour by as much as was laid there, so it hides none of it. Closed, it keeps the pack's own tears
        // covered till that fog hides them, and only then fades; half closed it fades sooner, or the sea's whole disc
        // stood out with a hard rim.
        if (PackPass.afterPack()) {
            float own = packFog * Mth.clamp((d - laid.start()) / (laid.end() - laid.start()), 0.0F, 1.0F);
            float hold = Mth.clamp(3.0F - 2.0F * d / fogEnd, 0.0F, 1.0F), closed = packFog * packFog * packFog * packFog;
            b.addVertex(pose, x, y, z).setColor(Mth.lerp(own, VR, fog[0]), Mth.lerp(own, VG, fog[1]), Mth.lerp(own, VB, fog[2]), tint * Mth.lerp(closed, 1.0F - f, hold));
            return;
        }
        // Into the fog's own colour, which is the sky's at the horizon (client/AbyssSky): a dimmed one drew a black ring
        // between the sea and the sky.
        b.addVertex(pose, x, y, z).setColor(Mth.lerp(f, VR, fog[0] * dim), Mth.lerp(f, VG, fog[1] * dim), Mth.lerp(f, VB, fog[2] * dim), Mth.lerp(f, tint, 1.0F));
    }
}
