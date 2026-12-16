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
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/**
 * The bottom of the End (Rowen: "Take inspiration from the portal itself, it moves and cannot really be told what is on
 * the other side"): the surface of the void-tear sea is drawn as the End portal's drifting star field, washed toward
 * the End's dark violet and faded into the fog with distance. It lies just over the tears, so from above nothing under
 * the surface shows (not the sea floor, not its amethyst), while the tear spires and anything else that rises out of
 * the sea stand through it. One quad per loaded chunk; not over the deep Wastes (Void Kelp Forest, "near the far ends",
 * where the floor and its kelp still show), and never from inside the tears, which keep their own view.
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

    private static void render(RenderLevelStageEvent e) {
        // After the solid terrain and before the translucent: the tears drawn later lie under it and are hidden by it.
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS || !EndOverhaulConfig.voidSurface()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level.END) return;
        var cam = e.getCamera().getPosition();
        if (cam.y <= Y + 0.05) return; // in the tears (or level with them): their own view
        int range = mc.options.getEffectiveRenderDistance();
        tiles(mc, Mth.floor(cam.x) >> 4, Mth.floor(cam.z) >> 4, range);
        if (TILES.isEmpty()) return;

        float y = (float) (Y - cam.y);
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.mul(e.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        Matrix4f pose = new Matrix4f();
        RenderSystem.disableCull();

        // The portal's star field, opaque, writing depth.
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int i = 0; i < TILES.size(); i++) {
            long t = TILES.getLong(i);
            float x0 = (float) ((ChunkPos.getX(t) << 4) - cam.x), z0 = (float) ((ChunkPos.getZ(t) << 4) - cam.z);
            b.addVertex(pose, x0, y, z0);
            b.addVertex(pose, x0, y, z0 + 16);
            b.addVertex(pose, x0 + 16, y, z0 + 16);
            b.addVertex(pose, x0 + 16, y, z0);
        }
        RenderType.endPortal().draw(b.buildOrThrow());

        // Washed toward violet, and into the fog with distance (the portal's shader has no fog of its own).
        float tint = (float) EndOverhaulConfig.voidSurfaceTint();
        float[] fog = RenderSystem.getShaderFogColor();
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = Math.max(fogStart + 1, RenderSystem.getShaderFogEnd());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < TILES.size(); i++) {
            long t = TILES.getLong(i);
            float x0 = (float) ((ChunkPos.getX(t) << 4) - cam.x), z0 = (float) ((ChunkPos.getZ(t) << 4) - cam.z);
            wash(b, pose, x0, y, z0, tint, fog, fogStart, fogEnd);
            wash(b, pose, x0, y, z0 + 16, tint, fog, fogStart, fogEnd);
            wash(b, pose, x0 + 16, y, z0 + 16, tint, fog, fogStart, fogEnd);
            wash(b, pose, x0 + 16, y, z0, tint, fog, fogStart, fogEnd);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static void wash(BufferBuilder b, Matrix4f pose, float x, float y, float z, float tint, float[] fog, float fogStart, float fogEnd) {
        float d = (float) Math.sqrt(x * x + y * y + z * z);
        float f = Mth.clamp((d - fogStart) / (fogEnd - fogStart), 0.0F, 1.0F);
        // Into a dimmed fog colour: the End's horizon is dark, and a surface fading to the full fog read as a glowing rim.
        float dim = (float) EndOverhaulConfig.voidSurfaceFogDim();
        b.addVertex(pose, x, y, z).setColor(Mth.lerp(f, VR, fog[0] * dim), Mth.lerp(f, VG, fog[1] * dim), Mth.lerp(f, VB, fog[2] * dim), Mth.lerp(f, tint, 1.0F));
    }
}
