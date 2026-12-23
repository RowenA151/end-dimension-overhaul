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
import io.github.rowena151.endoverhaul.config.HangingWatersConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import io.github.rowena151.endoverhaul.terrain.HangingWaters;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Arrays;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * The look of the Hanging Waters' faces from inside the deep layer: a dark teal shade and two layers of slow light rippling
 * over the open tops and undersides of the water, fixed to the world and gone into the fog. Streaks of light run down the
 * falls, with spray at their feet. The faces are found in the loaded chunks, a few chunks a tick, joined into rectangles and
 * uploaded when they change; {@code shaders/core/water_sheen} does the rest per frame (redone on the CPU each frame, 5,000 of
 * them in view cost over a millisecond).
 */
@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WaterSheen {
    private WaterSheen() {}

    private static final ResourceLocation RIPPLE = EndOverhaul.id("textures/environment/deep_ripple.png");
    private static final ResourceLocation STREAKS = EndOverhaul.id("textures/environment/fall_streaks.png");
    /** Numbers per side of a falling column: x, z, the side (2D direction value), its lowest block's y, the y over its highest, 1 where it lands on water. */
    private static final int FALL_STRIDE = 6;
    /** How far (blocks) a fall's foot throws spray, and what the streak texture covers across and down. */
    private static final double SPRAY_REACH = 32, STREAK_WIDE = 4, STREAK_TALL = 8;
    /** Numbers per rectangle: x0, z0, x1, z1 (blocks), the y of the water block and 1 for its top, 0 for its underside. */
    private static final int STRIDE = 6;
    private static final int LOW = VoidTearsBlock.SEA_LEVEL, HIGH = HangingWaters.TOP_MAX - 1, NEW_PER_TICK = 16;
    /** Where the two faces are drawn, in their block: over a source's own surface, and just under its underside. */
    private static final double TOP = 0.95, UNDER = -0.01;
    private static final int[] EMPTY = {};
    private static final Long2ObjectOpenHashMap<int[]> CHUNKS = new Long2ObjectOpenHashMap<>();
    /** The falls' open sides, by chunk; only chunks that have some. */
    private static final Long2ObjectOpenHashMap<int[]> FALLS = new Long2ObjectOpenHashMap<>();
    private static final boolean[] MASK = new boolean[256], WET = new boolean[256];
    private static int cursor, near;
    @Nullable
    private static ShaderInstance sheen;
    /** All the rectangles, from the block {@link #from}; stale when a chunk's have changed since. */
    @Nullable
    private static VertexBuffer mesh;
    private static BlockPos from = BlockPos.ZERO;
    private static boolean stale, empty = true;

    @SubscribeEvent
    static void shaders(RegisterShadersEvent e) {
        sheen = null;
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), EndOverhaul.id("water_sheen"), DefaultVertexFormat.POSITION_COLOR), s -> sheen = s);
        } catch (Exception | LinkageError ex) {
            EndOverhaul.LOGGER.warn("The Hanging Waters' light did not load: their water stays plain", ex);
        }
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener(WaterSheen::render);
        PackPass.replay(WaterSheen::render);
    }

    private static void clear() {
        CHUNKS.clear();
        FALLS.clear();
        stale = false;
        empty = true;
        VertexBuffer old = mesh;
        mesh = null;
        if (old != null) RenderSystem.recordRenderCall(old::close);
    }

    private static void put(long key, int[] faces) {
        int[] old = CHUNKS.put(key, faces);
        stale |= !Arrays.equals(old == null ? EMPTY : old, faces);
    }

    private static boolean on(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == Level.END && (HangingWatersConfig.sheen() > 0 || HangingWatersConfig.sheenShade() > 0 || HangingWatersConfig.fallGlow() > 0)
                && DeepVeil.depth(mc.gameRenderer.getMainCamera()) > 0;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!on(mc)) {
            // a dive into the water is a short one: only leaving the deep forgets the faces
            if (!CHUNKS.isEmpty() && (mc.level == null || mc.level.dimension() != Level.END || mc.gameRenderer.getMainCamera().getPosition().y > UnderConfig.veilTop())) clear();
            return;
        }
        var cam = mc.gameRenderer.getMainCamera().getPosition();
        int cx = Mth.floor(cam.x) >> 4, cz = Mth.floor(cam.z) >> 4, range = Mth.clamp(Mth.ceil(UnderConfig.deepFogEnd() / 16.0) + 1, 2, mc.options.getEffectiveRenderDistance() + 1);
        // (what is dropped here lies past the fog: no reason to upload the rest again)
        CHUNKS.keySet().removeIf((long k) -> Math.abs(ChunkPos.getX(k) - cx) > range || Math.abs(ChunkPos.getZ(k) - cz) > range);
        FALLS.keySet().removeIf((long k) -> !CHUNKS.containsKey(k));
        int side = 2 * range + 1, fresh = NEW_PER_TICK, again = -1;
        // a chunk round the camera again (what a player digs or pours there shows within half a second), and one of all the others
        near = (near + 1) % 9;
        LevelChunk close = mc.level.getChunkSource().getChunk(cx - 1 + near % 3, cz - 1 + near / 3, false);
        if (close != null) put(close.getPos().toLong(), scan(close));
        for (int n = 0; n < side * side && fresh > 0; n++) {
            cursor = (cursor + 1) % (side * side);
            int x = cx - range + cursor % side, z = cz - range + cursor / side;
            long key = ChunkPos.asLong(x, z);
            boolean known = CHUNKS.containsKey(key);
            if (known && again >= 0) continue; // on to the chunks not seen yet
            LevelChunk chunk = mc.level.getChunkSource().getChunk(x, z, false);
            if (chunk == null) {
                int[] gone = CHUNKS.remove(key);
                stale |= gone != null && gone.length > 0;
                continue;
            }
            if (known) again = cursor;
            else fresh--;
            put(key, scan(chunk));
        }
        if (again >= 0) cursor = again; // the next tick's rescan is the chunk after this one's
        spray(mc.level, cam);
    }

    /** Drops thrown out where a fall near the eye lands on water. */
    private static void spray(ClientLevel level, Vec3 cam) {
        double chance = HangingWatersConfig.fallSpray();
        if (chance <= 0 || Minecraft.getInstance().isPaused()) return; // paused, the drops would pile up
        var r = level.random;
        for (int[] q : FALLS.values())
            for (int i = 0; i < q.length; i += FALL_STRIDE) {
                if (q[i + 5] == 0 || cam.distanceToSqr(q[i], q[i + 3], q[i + 1]) > SPRAY_REACH * SPRAY_REACH || r.nextDouble() >= chance) continue;
                Direction d = Direction.from2DDataValue(q[i + 2]);
                double along = r.nextDouble() - 0.5, out = 0.04 + r.nextDouble() * 0.1;
                level.addParticle(ModWeather.TEAR_DRIP.get(), q[i] + 0.5 + d.getStepX() * 0.6 + d.getStepZ() * along, q[i + 3] + 0.15,
                        q[i + 1] + 0.5 + d.getStepZ() * 0.6 + d.getStepX() * along, d.getStepX() * out, 0.12 + r.nextDouble() * 0.2, d.getStepZ() * out);
            }
    }

    private static boolean falling(BlockState s) {
        FluidState f = s.getFluidState();
        return !f.isEmpty() && f.is(FluidTags.WATER) && f.getValue(FlowingFluid.FALLING);
    }

    /** The open sides of one chunk's falling water, each column's side joined from top to bottom. */
    private static void falls(LevelChunk chunk) {
        IntArrayList out = null;
        ClientLevel level = Minecraft.getInstance().level;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        // the heights any falling water can be at: only sections that may hold some
        int lo = HIGH + 1, hi = LOW - 1;
        for (int sy = LOW >> 4; sy <= HIGH >> 4; sy++) {
            int at = chunk.getSectionIndexFromSectionY(sy);
            if (at < 0 || at >= chunk.getSectionsCount() || !chunk.getSection(at).maybeHas(WaterSheen::falling)) continue;
            lo = Math.min(lo, Math.max(LOW, sy << 4));
            hi = Math.min(HIGH, (sy << 4) + 15);
        }
        for (int c = 0; hi >= lo && c < 256; c++) {
            int x = x0 + (c & 15), z = z0 + (c >> 4), low = lo;
            while (low <= hi && !falling(at(chunk, c & 15, low, c >> 4))) low++;
            if (low > hi) continue; // nothing falls in this column
            for (int side = 0; side < 4; side++) {
                Direction d = Direction.from2DDataValue(side);
                int from = Integer.MIN_VALUE;
                for (int y = low; y <= hi + 1; y++) {
                    boolean open = y <= hi && falling(at(chunk, c & 15, y, c >> 4)) && level.getBlockState(m.set(x + d.getStepX(), y, z + d.getStepZ())).isAir();
                    if (open && from == Integer.MIN_VALUE) from = y;
                    if (open || from == Integer.MIN_VALUE) continue;
                    if (out == null) out = new IntArrayList();
                    out.add(x);
                    out.add(z);
                    out.add(side);
                    out.add(from);
                    out.add(y);
                    out.add(from > LOW && water(at(chunk, c & 15, from - 1, c >> 4)) ? 1 : 0);
                    from = Integer.MIN_VALUE;
                }
            }
        }
        if (out == null) FALLS.remove(chunk.getPos().toLong());
        else FALLS.put(chunk.getPos().toLong(), out.toIntArray());
    }

    private static boolean water(BlockState s) {
        FluidState f = s.getFluidState();
        return !f.isEmpty() && f.isSource() && f.is(FluidTags.WATER); // the tag is the dear part, and nearly every block is no fluid
    }

    /** One chunk's open water faces, as rectangles. */
    private static int[] scan(LevelChunk chunk) {
        falls(chunk);
        IntArrayList out = null;
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int sy = LOW >> 4; sy <= HIGH >> 4; sy++) {
            int at = chunk.getSectionIndexFromSectionY(sy);
            if (at < 0 || at >= chunk.getSectionsCount()) continue;
            LevelChunkSection section = chunk.getSection(at);
            if (section.hasOnlyAir() || !section.maybeHas(WaterSheen::water)) continue;
            for (int y = Math.max(LOW, sy << 4); y <= Math.min(HIGH, (sy << 4) + 15); y++) {
                boolean wet = false;
                for (int c = 0; c < 256; c++) wet |= WET[c] = water(section.getBlockState(c & 15, y & 15, c >> 4));
                for (int up = 0; wet && up < 2; up++) {
                    boolean any = false;
                    for (int c = 0; c < 256; c++) {
                        MASK[c] = WET[c] && at(chunk, c & 15, up == 1 ? y + 1 : y - 1, c >> 4).isAir();
                        any |= MASK[c];
                    }
                    if (!any) continue;
                    if (out == null) out = new IntArrayList();
                    join(out, x0, z0, y, up);
                }
            }
        }
        return out == null ? EMPTY : out.toIntArray();
    }

    /** Joins the mask into rectangles: along x, then down z. */
    private static void join(IntArrayList out, int x0, int z0, int y, int up) {
        for (int z = 0; z < 16; z++)
            for (int x = 0; x < 16; x++) {
                if (!MASK[z << 4 | x]) continue;
                int x1 = x + 1, z1 = z + 1;
                while (x1 < 16 && MASK[z << 4 | x1]) x1++;
                grow:
                for (; z1 < 16; z1++) for (int k = x; k < x1; k++) if (!MASK[z1 << 4 | k]) break grow;
                for (int zz = z; zz < z1; zz++) for (int k = x; k < x1; k++) MASK[zz << 4 | k] = false;
                out.add(x0 + x);
                out.add(z0 + z);
                out.add(x0 + x1);
                out.add(z0 + z1);
                out.add(y);
                out.add(up);
            }
    }

    private static BlockState at(LevelChunk chunk, int x, int y, int z) {
        return chunk.getSection(chunk.getSectionIndex(y)).getBlockState(x, y & 15, z);
    }

    private static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred() || CHUNKS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (!on(mc)) return;
        float deep = DeepVeil.depth(e.getCamera());
        var cam = e.getCamera().getPosition();
        float fogEnd = FogReach.now().end();
        if (stale) upload(BlockPos.containing(cam.x, LOW, cam.z));
        ShaderInstance shader = sheen;
        // a pack's own pipeline would lose this shader: only the replay after it draws the faces
        boolean faces = !empty && shader != null && (!DeckMesh.shaderPackInUse() || PackPass.replaying());
        if (!faces && FALLS.isEmpty()) return;
        Matrix4f pose = new Matrix4f();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        PackPass.lay(true);

        if (faces) {
            // the light adds and the shade covers. The alpha counts too: Fabulous lays this layer over the world by it
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            int c = HangingWatersConfig.sheenShadeColor();
            double time = (mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false)) * HangingWatersConfig.sheenSpeed();
            double size = HangingWatersConfig.sheenSize(), big = size * 1.7; // two layers of ripples drifting across each other
            RenderSystem.setShaderTexture(0, RIPPLE);
            shader.safeGetUniform("Offset").set((float) (from.getX() - cam.x), (float) (from.getY() - cam.y), (float) (from.getZ() - cam.z));
            // wrapped to one repeat, so the pattern stays sharp far from the origin
            shader.safeGetUniform("Drift").set((float) Mth.positiveModulo((from.getX() + time) / size, 1.0), (float) Mth.positiveModulo((from.getZ() + time * 0.6) / size, 1.0),
                    (float) Mth.positiveModulo((from.getX() - time * 0.7) / big, 1.0), (float) Mth.positiveModulo((from.getZ() + time) / big, 1.0));
            shader.safeGetUniform("Sizes").set((float) size, (float) big);
            shader.safeGetUniform("Shade").set((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, (float) HangingWatersConfig.sheenShade() * deep);
            shader.safeGetUniform("Glow").set((float) HangingWatersConfig.sheen() * deep);
            shader.safeGetUniform("FogReach").set(fogEnd);
            mesh.bind();
            mesh.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
            VertexBuffer.unbind();
        }
        streaks(mc, e, pose, cam, deep, fogEnd);
        RenderSystem.defaultBlendFunc();
        PackPass.lay(false);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    /** Every chunk's rectangles into one buffer, measured from {@code at}. */
    private static void upload(BlockPos at) {
        stale = false;
        from = at;
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int[] q : CHUNKS.values())
            for (int i = 0; i < q.length; i += STRIDE) {
                float y = (float) (q[i + 4] + (q[i + 5] == 1 ? TOP : UNDER) - at.getY());
                for (int v = 0; v < 4; v++)
                    b.addVertex(q[v < 2 ? i : i + 2] - at.getX(), y, q[v == 0 || v == 3 ? i + 1 : i + 3] - at.getZ()).setColor(q[i + 5] == 1 ? 255 : 0, 0, 0, 255);
            }
        MeshData built = b.build();
        empty = built == null;
        if (empty) return;
        if (mesh == null) mesh = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
        mesh.bind();
        mesh.upload(built); // frees it
        VertexBuffer.unbind();
    }

    /** The falls: streaks of light sliding down every open side, brightest where they land. */
    private static void streaks(Minecraft mc, RenderLevelStageEvent e, Matrix4f pose, Vec3 cam, float deep, float fogEnd) {
        float glow = (float) HangingWatersConfig.fallGlow() * deep;
        if (glow <= 0 || FALLS.isEmpty()) return;
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, STREAKS);
        double slide = Mth.positiveModulo((mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false)) * HangingWatersConfig.fallGlowSpeed() / STREAK_TALL, 1.0);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int[] q : FALLS.values())
            for (int i = 0; i < q.length; i += FALL_STRIDE) {
                Direction d = Direction.from2DDataValue(q[i + 2]);
                double cx = q[i] + 0.5 + d.getStepX() * 0.51 - cam.x, cz = q[i + 1] + 0.5 + d.getStepZ() * 0.51 - cam.z;
                if (cx * d.getStepX() + cz * d.getStepZ() > 0 || cx * cx + cz * cz > fogEnd * fogEnd) continue; // turned away, or lost in the fog
                int along = d.getAxis() == Direction.Axis.X ? q[i + 1] : q[i];
                for (int v = 0; v < 4; v++) {
                    int right = v == 1 || v == 2 ? 1 : 0, y = q[i + (v < 2 ? 3 : 4)];
                    float x = (float) (cx + (d.getStepX() == 0 ? right - 0.5 : 0)), z = (float) (cz + (d.getStepZ() == 0 ? right - 0.5 : 0)), dy = (float) (y - cam.y);
                    float f = Mth.clamp((float) Math.sqrt(x * x + z * z + dy * dy) / fogEnd, 0, 1), lit = glow * (1 - f) * (1 - f) * (v < 2 ? 1 : 0.6F);
                    b.addVertex(pose, x, dy, z).setUv((float) (Math.floorMod(along, (int) STREAK_WIDE) + right) / (float) STREAK_WIDE,
                            (float) (-(y - LOW) / STREAK_TALL - slide)).setColor(lit, lit, lit, 1);
                }
            }
        draw(b);
    }

    private static void draw(BufferBuilder b) {
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
    }
}
