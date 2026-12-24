package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import io.github.rowena151.endoverhaul.EndOverhaul;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.lwjgl.system.MemoryUtil;

/**
 * The storm deck's boxes ({@link BreathSky}) uploaded to the graphics card once per rebuild instead of built again
 * every frame: each box goes in once with its centre, size, colour, opacity and churn phase, and the {@code storm_deck}
 * shader glides, heaves and swells it, thins it near the eye and keeps only the faces turned to the camera, exactly
 * as {@link BreathSky}'s per-frame boxes do, so the look is the same and a frame only draws.
 *
 * <p>Each face a box may show before the next rebuild goes in (the camera moves at most {@code MOVE_REBUILD} blocks
 * and the deck drifts a little between rebuilds, so a box far off needs only the three faces it shows now; one near
 * the camera may need both faces of an axis). The shader drops a face the camera is behind.
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DeckMesh {
    private DeckMesh() {}

    /** Per vertex: the box's half-width, half-height, churn phase and opacity. */
    private static VertexFormatElement box;
    /** Per vertex: how far a far wall mass was pulled in toward the camera (0 for the deck's own boxes). */
    private static VertexFormatElement pull;
    /** Per vertex: the corner's side on x, y, z (0 or 2), and face + 8 * corner of the face. */
    private static VertexFormatElement corner;
    private static VertexFormat format;
    /** 12 position + 4 colour + 16 box + 4 pull + 4 corner. */
    static final int STRIDE = 40;

    @Nullable
    private static ShaderInstance shader;
    @Nullable
    private static VertexBuffer buffer;
    private static ByteBufferBuilder bytes;
    /** Whether the buffer holds the current build. */
    private static boolean filled;

    /** The faces in the order {@link BreathSky}'s boxes draw them: top, bottom, +x, -x, +z, -z. */
    private static final int TOP = 0, BOTTOM = 1, PX = 2, NX = 3, PZ = 4, NZ = 5;
    /** Each face's four corners, as {@link BreathSky}'s face() lays them: x, y, z sides (-1 or 1). */
    private static final int[][][] CORNERS = {
            {{-1, 1, -1}, {1, 1, -1}, {1, 1, 1}, {-1, 1, 1}},
            {{-1, -1, -1}, {1, -1, -1}, {1, -1, 1}, {-1, -1, 1}},
            {{1, -1, -1}, {1, 1, -1}, {1, 1, 1}, {1, -1, 1}},
            {{-1, -1, -1}, {-1, 1, -1}, {-1, 1, 1}, {-1, -1, 1}},
            {{-1, -1, 1}, {-1, 1, 1}, {1, 1, 1}, {1, -1, 1}},
            {{-1, -1, -1}, {-1, 1, -1}, {1, 1, -1}, {1, -1, -1}}};

    @SubscribeEvent
    static void shaders(RegisterShadersEvent e) {
        if (format == null) {
            box = element(VertexFormatElement.Type.FLOAT, 4);
            pull = element(VertexFormatElement.Type.FLOAT, 1);
            corner = element(VertexFormatElement.Type.UBYTE, 4);
            if (box == null || pull == null || corner == null) {
                EndOverhaul.LOGGER.warn("No free vertex element ids for the storm deck's mesh: it is built every frame instead");
                return;
            }
            format = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).add("Color", VertexFormatElement.COLOR)
                    .add("Box", box).add("Pull", pull).add("Corner", corner).build();
        }
        // The old instance is closed by this reload: forget it, so a failed load below leaves the per-frame path.
        shader = null;
        filled = false;
        ShaderInstance made;
        try {
            made = new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("storm_deck"), format);
        } catch (Exception | LinkageError ex) {
            // Never fail the whole shader reload (vanilla turns that into a crash) over the deck: draw it the old way.
            EndOverhaul.LOGGER.warn("The storm deck's shader did not load: it is built every frame instead", ex);
            return;
        }
        e.registerShader(made, s -> shader = s);
    }

    /** A generic vertex element on the highest free id (other mods that register theirs tend to take low ones). */
    @Nullable
    private static VertexFormatElement element(VertexFormatElement.Type type, int count) {
        for (int id = VertexFormatElement.MAX_COUNT - 1; id > 5; id--)
            if (VertexFormatElement.byId(id) == null) return VertexFormatElement.register(id, 0, type, VertexFormatElement.Usage.GENERIC, count);
        return null;
    }

    /** Whether the cached mesh can be used: its shader loaded, and no shader pack is drawing the world now (after it, {@link PackPass}, it can). */
    static boolean available() {
        return shader != null && format != null && (PackPass.replaying() || !shaderPackInUse());
    }

    /** Iris's API object and its isShaderPackInUse, looked up once; null when Iris (or Oculus) is not loaded. */
    @Nullable
    private static Object irisApi;
    @Nullable
    private static java.lang.reflect.Method irisInUse, irisShadows;
    private static boolean irisLooked, irisBroken;

    /** Whether a shader pack is drawing the world for its shadows now, not for the picture. */
    static boolean shadowPass() {
        if (irisShadows == null || irisBroken) return false;
        try {
            return (Boolean) irisShadows.invoke(irisApi);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return false;
        }
    }

    /**
     * Whether an Iris (or Oculus) shader pack is drawing the world: its pipeline does not know the deck's own shader
     * and vertex format, so the deck then keeps the per-frame boxes with vanilla's shader, which it handles.
     */
    static boolean shaderPackInUse() {
        if (!irisLooked) {
            irisLooked = true;
            var mods = net.neoforged.fml.ModList.get();
            if (mods != null && (mods.isLoaded("iris") || mods.isLoaded("oculus"))) {
                try {
                    Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                    irisApi = c.getMethod("getInstance").invoke(null);
                    irisInUse = c.getMethod("isShaderPackInUse");
                    irisShadows = c.getMethod("isRenderingShadowPass");
                } catch (ReflectiveOperationException | LinkageError | RuntimeException ex) {
                    EndOverhaul.LOGGER.warn("Iris is loaded but its API was not found: the storm deck is built every frame", ex);
                    irisBroken = true;
                }
            }
        }
        if (irisBroken) return true;
        if (irisInUse == null) return false;
        try {
            return (Boolean) irisInUse.invoke(irisApi);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            irisBroken = true;
            return true;
        }
    }

    /** Forgets the uploaded build (a new world, or the mesh switched off). */
    static void clear() {
        filled = false;
    }

    /** Forgets the uploaded build and frees its buffer on the graphics card (leaving a world). */
    static void release() {
        filled = false;
        if (RenderSystem.isOnRenderThread()) close();
        else RenderSystem.recordRenderCall(DeckMesh::close);
    }

    private static void close() {
        filled = false;
        if (buffer != null) {
            buffer.close();
            buffer = null;
        }
    }

    /** Boxes written out as the graphics card takes them ({@link #write}), to upload or close once. */
    record Mesh(ByteBufferBuilder.Result bytes, int vertices) {
        void close() {
            bytes.close();
        }
    }

    /** Uploads a build's boxes ({@link StormBoxes}) as the ones {@link #draw} draws; null: none. */
    static void show(@Nullable Mesh mesh) {
        filled = false;
        if (mesh == null) return;
        if (!available()) {
            mesh.close();
            return;
        }
        if (buffer == null) buffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
        upload(buffer, mesh);
        filled = true;
    }

    /** Boxes made on the render thread into a buffer of the caller's own (a sky bank's, {@link SkyStorms}); false if it holds nothing to draw. */
    static boolean fill(VertexBuffer buffer, float[] puffs, int f, int count, float margin, float churn, FaceColour face) {
        RenderSystem.assertOnRenderThread();
        if (bytes == null) bytes = new ByteBufferBuilder(STRIDE * 4 * 3 * Math.max(1024, count));
        Mesh mesh = write(bytes, puffs, f, count, margin, churn, face);
        if (mesh == null) return false;
        upload(buffer, mesh);
        return true;
    }

    private static void upload(VertexBuffer buffer, Mesh mesh) {
        buffer.bind();
        buffer.upload(new MeshData(mesh.bytes(), new MeshData.DrawState(format, mesh.vertices(), VertexFormat.Mode.QUADS.indexCount(mesh.vertices()),
                VertexFormat.Mode.QUADS, VertexFormat.IndexType.least(mesh.vertices()))));
        VertexBuffer.unbind();
    }

    /**
     * Writes {@code count} boxes ({@code puffs}, {@code f} floats each, as {@link StormBoxes} keeps them; {@code face} gives
     * a box's lit colour per face) into {@code bytes}, on any thread. {@code margin}: how far (blocks) the boxes may move
     * against the camera while they are drawn; {@code churn}: the build's churn. Null if there is nothing to draw.
     */
    @Nullable
    static Mesh write(ByteBufferBuilder bytes, float[] puffs, int f, int count, float margin, float churn, FaceColour face) {
        int vertices = 0;
        float[] col = new float[3];
        float grow = 1.0F + 0.5F * churn, shrink = 1.0F - 0.5F * churn;
        for (int i = 0; i < count; i++) {
            int o = i * f;
            float x = puffs[o], y = puffs[o + 1], z = puffs[o + 2], r0 = puffs[o + StormBoxes.WIDE], hy0 = puffs[o + StormBoxes.TALL];
            float heave = churn * r0;
            // Each face it may show before the next rebuild: its far side never, if the camera cannot cross its plane.
            boolean top = y - margin - heave + hy0 * shrink < 0, bottom = y + margin + heave - hy0 * shrink > 0;
            boolean px = x - margin + r0 * shrink < 0, nx = x + margin - r0 * shrink > 0;
            boolean pz = z - margin + r0 * shrink < 0, nz = z + margin - r0 * shrink > 0;
            int faces = (top ? 1 : 0) + (bottom ? 1 : 0) + (px ? 1 : 0) + (nx ? 1 : 0) + (pz ? 1 : 0) + (nz ? 1 : 0);
            if (faces == 0) continue;
            long p = bytes.reserve(STRIDE * 4 * faces);
            if (top) p = face(p, puffs, o, TOP, face, col);
            if (bottom) p = face(p, puffs, o, BOTTOM, face, col);
            if (px) p = face(p, puffs, o, PX, face, col);
            if (nx) p = face(p, puffs, o, NX, face, col);
            if (pz) p = face(p, puffs, o, PZ, face, col);
            if (nz) face(p, puffs, o, NZ, face, col);
            vertices += 4 * faces;
        }
        var result = bytes.build();
        if (result == null || vertices == 0) {
            if (result != null) result.close();
            return null;
        }
        return new Mesh(result, vertices);
    }

    /** A box's colour on one face, lit as that face is (see {@link BreathSky}). */
    interface FaceColour {
        void colour(float[] puffs, int o, int face, float[] out);
    }

    private static long face(long p, float[] puffs, int o, int face, FaceColour colour, float[] col) {
        colour.colour(puffs, o, face, col);
        // As a BufferBuilder stores a float colour: each channel times 255, truncated (the opacity goes in Box).
        int rgba = (int) (col[0] * 255.0F) & 0xFF | ((int) (col[1] * 255.0F) & 0xFF) << 8 | ((int) (col[2] * 255.0F) & 0xFF) << 16 | 0xFF << 24;
        for (int k = 0; k < 4; k++) {
            int[] s = CORNERS[face][k];
            MemoryUtil.memPutFloat(p, puffs[o]);
            MemoryUtil.memPutFloat(p + 4, puffs[o + 1]);
            MemoryUtil.memPutFloat(p + 8, puffs[o + 2]);
            MemoryUtil.memPutInt(p + 12, rgba);
            MemoryUtil.memPutFloat(p + 16, puffs[o + StormBoxes.WIDE]);
            MemoryUtil.memPutFloat(p + 20, puffs[o + StormBoxes.TALL]);
            MemoryUtil.memPutFloat(p + 24, puffs[o + StormBoxes.PHASE]);
            MemoryUtil.memPutFloat(p + 28, puffs[o + StormBoxes.ALPHA]);
            MemoryUtil.memPutFloat(p + 32, puffs[o + StormBoxes.PULL]);
            MemoryUtil.memPutByte(p + 36, (byte) (s[0] + 1));
            MemoryUtil.memPutByte(p + 37, (byte) (s[1] + 1));
            MemoryUtil.memPutByte(p + 38, (byte) (s[2] + 1));
            MemoryUtil.memPutByte(p + 39, (byte) (face + 8 * k));
            p += STRIDE;
        }
        return p;
    }

    /**
     * Draws the uploaded build into the bound target with the current model-view and projection: {@code deck} the
     * offset of the deck's boxes from where they were built (camera move and drift), {@code wall} the camera's move
     * (a far wall mass moves by it times its pull), and the build's churn and its two phases now. False if there is
     * nothing uploaded to draw. {@code depth}: only their depth is drawn, not their colour; draw it after all colours, or
     * boxes hide the ones behind them.
     */
    static boolean draw(float dx, float dy, float dz, float wx, float wy, float wz, float churn, float heavePhase, float swellPhase, boolean depth) {
        return filled && buffer != null && draw(buffer, dx, dy, dz, wx, wy, wz, churn, heavePhase, swellPhase, 0, depth);
    }

    /** {@link #draw} for a buffer made by {@link #fill}; {@code clearing}: boxes thin away nearer to the eye than this many blocks (0: none). */
    private static boolean draw(VertexBuffer buffer, float dx, float dy, float dz, float wx, float wy, float wz, float churn, float heavePhase, float swellPhase, float clearing, boolean depth) {
        if (shader == null) return false;
        shader.safeGetUniform("WallOffset").set(wx, wy, wz);
        float[] c = RenderSystem.getShaderColor();
        many(heavePhase, swellPhase, clearing, depth);
        one(buffer, dx, dy, dz, churn, c[0], c[3]);
        done();
        shader.safeGetUniform("WallOffset").set(0F, 0F, 0F);
        return true;
    }

    /** Whether buffers are being drawn one after another ({@link #many}), and the uniforms that change from one to the next. */
    private static boolean many;
    @Nullable
    private static Uniform offset, colour, churns;
    private static float heaveNow, swellNow, churnNow, lightNow, shareNow;

    static boolean drawingMany() {
        return many;
    }

    /**
     * Gets ready to draw several buffers with {@link #one}, up to {@link #done}. Between two of them only their place and what else
     * differs goes to the graphics card, as vanilla does for its chunk sections: handing over the whole shader again for each
     * bank was most of what the clouds cost the processor. {@code depth}: as in {@link #draw}.
     */
    static void many(float heavePhase, float swellPhase, float clearing, boolean depth) {
        if (shader == null) return;
        // (A box too faint to be cloud there gives the cloud no depth.)
        shader.safeGetUniform("Least").set(depth ? 0.05F : 0.004F);
        shader.safeGetUniform("Clearing").set(clearing);
        shader.setDefaultUniforms(VertexFormat.Mode.QUADS, RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
        RenderSystem.colorMask(!depth, !depth, !depth, !depth);
        RenderSystem.depthMask(depth);
        shader.apply();
        many = true;
        offset = shader.getUniform("DeckOffset");
        colour = shader.COLOR_MODULATOR;
        churns = shader.getUniform("Churn");
        heaveNow = heavePhase;
        swellNow = swellPhase;
        churnNow = lightNow = shareNow = Float.NaN;
    }

    /** One buffer with its boxes moved by (dx, dy, dz), {@code light} as bright and at {@code share} of its opacity. */
    static void one(VertexBuffer buffer, float dx, float dy, float dz, float churn, float light, float share) {
        if (!many || offset == null || colour == null || churns == null) return;
        offset.set(dx, dy, dz);
        offset.upload();
        if (churn != churnNow) {
            churns.set(churnNow = churn, heaveNow, swellNow);
            churns.upload();
        }
        if (light != lightNow || share != shareNow) {
            colour.set(lightNow = light, light, light, shareNow = share);
            colour.upload();
        }
        buffer.bind();
        buffer.draw();
    }

    static void done() {
        if (!many) return;
        many = false;
        VertexBuffer.unbind();
        if (shader != null) shader.clear();
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.depthMask(true);
    }
}
