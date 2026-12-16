package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The surface of the void-tear sea: a faint field of stars lying on it, fixed in the world (they twinkle slowly but
 * never slide with the camera), over a thin violet wash that lets the tears themselves show beneath and fades into the
 * fog with distance. One wash quad per loaded chunk, stars only in the nearer ones; not over the deep Wastes (Void
 * Kelp Forest, "near the far ends", where the floor and its kelp still show), and never from inside the tears.
 * (It was the End portal's star field, drawn opaque: it slid heavily as the camera moved, Rowen 2026-12-16.)
 */
public final class VoidSurface {
    private VoidSurface() {}

    /** Height of the drawn surface: just over a tear source's own top (sea level 0, so y -1 + 8/9) so it hides it. */
    static final float Y = -0.04F;
    /** The End's dark violet, the tears' own tint. */
    private static final float VR = 0.165F, VG = 0.055F, VB = 0.29F;

    private static final LongArrayList TILES = new LongArrayList();
    private static long tilesAt = Long.MIN_VALUE, tilesTime = Long.MIN_VALUE;
    private static int tilesRange = -1;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(VoidSurface::render);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> {
            TILES.clear();
            tilesTime = Long.MIN_VALUE;
        });
    }

    /** The loaded chunks around the camera that get the surface: every one but those of the deep Wastes. */
    private static void tiles(Minecraft mc, int ccx, int ccz, int range) {
        long at = ChunkPos.asLong(ccx, ccz), time = mc.level.getGameTime();
        if (at == tilesAt && range == tilesRange && time - tilesTime < 20 && time >= tilesTime) return;
        tilesAt = at;
        tilesRange = range;
        tilesTime = time;
        TILES.clear();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -range; dx <= range; dx++)
            for (int dz = -range; dz <= range; dz++) {
                if (dx * dx + dz * dz > (range + 1) * (range + 1)) continue;
                int cx = ccx + dx, cz = ccz + dz;
                if (!mc.level.hasChunk(cx, cz)) continue;
                if (mc.level.getBiome(m.set((cx << 4) + 8, -1, (cz << 4) + 8)).is(TearFrog.KELP_FOREST)) continue;
                TILES.add(ChunkPos.asLong(cx, cz));
            }
    }

    private static final net.minecraft.resources.ResourceLocation STAR = io.github.rowena151.endoverhaul.EndOverhaul.id("textures/environment/void_star.png");
    /** Star colours: the portal's pale teal, cyan, lilac and white. */
    private static final float[][] STAR_COLOURS = {{0.55F, 0.95F, 0.90F}, {0.62F, 0.80F, 1.0F}, {0.82F, 0.70F, 1.0F}, {0.95F, 0.95F, 1.0F}};

    private static void render(RenderLevelStageEvent e) {
        // After the translucent layer: the tears are drawn by then, and the wash and stars lie over them. (A known gap:
        // seen through glass or another translucent block, the sea shows bare there; drawing earlier would put the
        // tears over the wash.) Colour blends normally, but the target's alpha is kept as the tears left it, so the
        // Fabulous composite treats the sea the same as Fancy.
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !EndOverhaulConfig.voidSurface()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.END) return;
        var cam = e.getCamera().getPosition();
        if (cam.y <= Y + 0.05) return; // in the tears (or level with them): their own view
        int range = mc.options.getEffectiveRenderDistance();
        int ccx = Mth.floor(cam.x) >> 4, ccz = Mth.floor(cam.z) >> 4;
        tiles(mc, ccx, ccz, range);
        if (TILES.isEmpty()) return;

        float y = (float) (Y - cam.y);
        // This stage runs with the camera's rotation already on the model-view matrix; positions are camera-relative.
        Matrix4f pose = new Matrix4f();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ZERO,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);

        // The wash: thin violet over the tears near by, into a dimmed fog colour with distance.
        float tint = (float) EndOverhaulConfig.voidSurfaceTint();
        float[] fog = RenderSystem.getShaderFogColor();
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = Math.max(fogStart + 1, RenderSystem.getShaderFogEnd());
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < TILES.size(); i++) {
            long t = TILES.getLong(i);
            float x0 = (float) ((ChunkPos.getX(t) << 4) - cam.x), z0 = (float) ((ChunkPos.getZ(t) << 4) - cam.z);
            wash(b, pose, x0, y, z0, tint, fog, fogStart, fogEnd);
            wash(b, pose, x0, y, z0 + 16, tint, fog, fogStart, fogEnd);
            wash(b, pose, x0 + 16, y, z0 + 16, tint, fog, fogStart, fogEnd);
            wash(b, pose, x0 + 16, y, z0, tint, fog, fogStart, fogEnd);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());

        // The stars: soft points, each at a place in the world seeded by its chunk, glowing additively; they face the
        // camera (a flat point would vanish edge-on) but stay where they are.
        int per = EndOverhaulConfig.voidStarsPerChunk(), starRange = Math.min(range, EndOverhaulConfig.voidStarRange());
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
            for (int i = 0; i < TILES.size(); i++) {
                long t = TILES.getLong(i);
                int cx = ChunkPos.getX(t), cz = ChunkPos.getZ(t);
                if ((cx - ccx) * (cx - ccx) + (cz - ccz) * (cz - ccz) > starRange * starRange) continue;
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
        RenderSystem.defaultBlendFunc();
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

    private static void wash(BufferBuilder b, Matrix4f pose, float x, float y, float z, float tint, float[] fog, float fogStart, float fogEnd) {
        float d = (float) Math.sqrt(x * x + y * y + z * z);
        float f = Mth.clamp((d - fogStart) / (fogEnd - fogStart), 0.0F, 1.0F);
        // Into a dimmed fog colour: the End's horizon is dark, and a surface fading to the full fog read as a glowing rim.
        float dim = (float) EndOverhaulConfig.voidSurfaceFogDim();
        b.addVertex(pose, x, y, z).setColor(Mth.lerp(f, VR, fog[0] * dim), Mth.lerp(f, VG, fog[1] * dim), Mth.lerp(f, VB, fog[2] * dim), Mth.lerp(f, tint, 1.0F));
    }
}
