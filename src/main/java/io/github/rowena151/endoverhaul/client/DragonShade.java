package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * A dragon's shadow on the land it flies over, as in the mod's films: the outline its body and wings make before the End's
 * light ({@link EndLight}: low in the south-east), so it runs beside the dragon and nearer to it the lower it comes, and it
 * beats its wings when the dragon does.
 *
 * <p>The renderer hands over the sides of the body it draws ({@link #cast}, {@link #take}), once a tick; they are laid on a
 * small grid ({@link ShadeGrid}) and that is laid on the tops and lit sides of the blocks. Not under a shader pack, which
 * throws shadows of its own or means there to be none.
 */
final class DragonShade {
    private DragonShade() {}

    /** Blocks a shadow falls to the west and north for each block down: the way of {@link EndLight#creatures()}' key light, times {@code look.dragonShade.slant}. */
    private static final float WEST = 0.46F / 0.65F, NORTH = 0.6F / 0.65F;
    /** Steps down to the south or east deeper than this are not darkened further down. */
    private static final int STEP = 4;
    private static final float FAINT = 0.008F;

    private static final class Shape {
        ShadeGrid now = new ShadeGrid(), before = new ShadeGrid();
        /** The tick it was taken in. */
        long taken = Long.MIN_VALUE;
        double seen;
    }

    private static final Int2ObjectOpenHashMap<Shape> SHAPES = new Int2ObjectOpenHashMap<>();
    /** The top of the land by column, for this second. NaN: nothing there. */
    private static final Long2FloatOpenHashMap TOPS = new Long2FloatOpenHashMap();
    @Nullable private static ClientLevel in;

    /** The one being taken, and where it is from the camera. */
    @Nullable private static Shape taking;
    private static float fromX, fromY, fromZ, slantX, slantZ;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener(DragonShade::draw);
        PackPass.replay(DragonShade::draw);
    }

    private static boolean on(@Nullable Level level) {
        return level != null && level.dimension() == Level.END && LookConfig.SHADE.get() > 0 && !DeckMesh.shaderPackInUse();
    }

    private static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != in) {
            SHAPES.clear();
            TOPS.clear();
            in = level;
        }
        if (level == null || SHAPES.isEmpty()) return;
        long now = level.getGameTime();
        if (now % 20 == 0) TOPS.clear(); // the land may have changed
        SHAPES.int2ObjectEntrySet().removeIf(s -> level.getEntity(s.getIntKey()) == null);
    }

    // ---- taking its outline ----

    /** {@code dragon} is about to be drawn, with {@code pose} at its place. */
    static void cast(LivingEntity dragon, PoseStack pose, float partial) {
        taking = null;
        if (!on(dragon.level()) || !PackGlow.world() || dragon.isInvisible()) return;
        long now = dragon.level().getGameTime();
        Matrix4f at = pose.last().pose();
        double far = LookConfig.SHADE_SIGHT.get() + LookConfig.SHADE_REACH.get();
        if (at.m30() * at.m30() + at.m31() * at.m31() + at.m32() * at.m32() > far * far) return;
        Shape s = SHAPES.computeIfAbsent(dragon.getId(), i -> new Shape());
        if (s.taken == now || over(dragon, partial) > LookConfig.SHADE_REACH.get()) return;
        ShadeGrid old = s.before;
        s.before = s.now;
        s.now = old;
        s.now.clear();
        s.taken = now;
        s.seen = now + (double) partial;
        fromX = at.m30();
        fromY = at.m31();
        fromZ = at.m32();
        slantX = WEST * LookConfig.SHADE_SLANT.f();
        slantZ = NORTH * LookConfig.SHADE_SLANT.f();
        taking = s;
    }

    static boolean taking() {
        return taking != null;
    }

    /** One corner, from the camera: where its shadow falls on the level of the dragon's own place. */
    static float x(float x, float y) {
        return x - fromX - (y - fromY) * slantX;
    }

    static float z(float z, float y) {
        return z - fromZ - (y - fromY) * slantZ;
    }

    static void side(float ax, float az, float bx, float bz, float cx, float cz, float dx, float dz) {
        if (taking != null) taking.now.side(ax, az, bx, bz, cx, cz, dx, dz);
    }

    /** Its body has been drawn; what follows (its glow) is the same body again. */
    static void taken(LivingEntity dragon, float partial) {
        if (taking == null) return;
        taking.now.soften(1 + (int) Math.min(5, over(dragon, partial) / 14)); // the higher, the softer
        taking = null;
    }

    // ---- laying it on the land ----

    private static double over(Entity dragon, float partial) {
        Vec3 p = dragon.getPosition(partial);
        double top = top(dragon.level(), Mth.floor(p.x), Mth.floor(p.z), p.y > SkyConfig.groundCeiling());
        return Double.isNaN(top) ? 0 : p.y - top;
    }

    /** The top of the land in a column, or NaN. {@code sky}: a sky island's too. */
    private static float top(Level level, int x, int z, boolean sky) {
        long key = BlockPos.asLong(x, sky ? 1 : 0, z);
        float known = TOPS.getOrDefault(key, Float.NEGATIVE_INFINITY);
        if (known != Float.NEGATIVE_INFINITY) return known;
        int h = sky ? level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) : SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
        float top = Float.NaN;
        if (h > level.getMinBuildHeight()) {
            BlockPos p = new BlockPos(x, h - 1, z);
            var b = level.getBlockState(p);
            double full = b.getFluidState().isEmpty() ? b.getShape(level, p).max(Direction.Axis.Y) : b.getFluidState().getHeight(level, p);
            top = h - 1 + (float) (full > 0 ? Math.min(1, full) : 1);
        }
        TOPS.put(key, top);
        return top;
    }

    /** Where its shadow's middle falls, or null over the void. */
    @Nullable
    private static Vec3 foot(Level level, Vec3 dragon) {
        boolean sky = dragon.y > SkyConfig.groundCeiling();
        double kx = WEST * LookConfig.SHADE_SLANT.get(), kz = NORTH * LookConfig.SHADE_SLANT.get();
        double y = top(level, Mth.floor(dragon.x), Mth.floor(dragon.z), sky);
        // down the light's way to the land, starting from the height of the land right under it
        for (int k = 0; k < 3; k++) {
            double from = Double.isNaN(y) ? dragon.y : y;
            double at = top(level, Mth.floor(dragon.x - (dragon.y - from) * kx), Mth.floor(dragon.z - (dragon.y - from) * kz), sky);
            if (Double.isNaN(at)) break;
            y = at;
        }
        double down = dragon.y - y;
        return Double.isNaN(y) || down < -2 || down > LookConfig.SHADE_REACH.get() ? null : new Vec3(dragon.x - down * kx, y, dragon.z - down * kz);
    }

    /** Whether its shadow may be in sight though it is not itself: its outline is then still wanted. */
    static boolean inSight(LivingEntity dragon, Frustum frustum) {
        if (!on(dragon.level())) return false;
        Vec3 foot = foot(dragon.level(), dragon.position());
        return foot != null && frustum.isVisible(AABB.ofSize(foot, ShadeGrid.REACH * 1.5, 8, ShadeGrid.REACH * 1.5));
    }

    private static void draw(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PackPass.deferred() || SHAPES.isEmpty()) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (!on(level)) return;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = level.getGameTime() + (double) partial;
        Vec3 cam = e.getCamera().getPosition();
        FogReach fog = FogReach.now();
        double sight = Math.min(LookConfig.SHADE_SIGHT.get(), fog.end());
        BufferBuilder b = null;
        for (var s : SHAPES.int2ObjectEntrySet()) {
            Shape shape = s.getValue();
            if (shape.now.empty() || !(level.getEntity(s.getIntKey()) instanceof LivingEntity dragon) || dragon.isInvisible()) continue;
            Vec3 at = dragon.getPosition(partial), foot = foot(level, at);
            if (foot == null || foot.distanceToSqr(cam) > sight * sight) continue;
            double down = Math.max(0, at.y - foot.y);
            float dark = (float) (LookConfig.SHADE.get() * (1 - down / LookConfig.SHADE_REACH.get()) * (1 - gone(dragon, partial)));
            if (dark < FAINT) continue;
            if (b == null) b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            new Lay(b, level, shape, (float) Mth.clamp(now - shape.seen, 0, 1), at, cam, dark, fog, (float) sight).lay(foot);
        }
        var mesh = b == null ? null : b.build();
        if (mesh == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
        RenderSystem.enablePolygonOffset();
        RenderSystem.polygonOffset(-1, -4);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.polygonOffset(0, 0);
        RenderSystem.disablePolygonOffset();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    /** How far a dying one has come apart, 0..1. */
    private static float gone(LivingEntity dragon, float partial) {
        return dragon instanceof EnderDragon d ? Mth.clamp((d.dragonDeathTime + partial - 100) / 100, 0, 1) : Mth.clamp((dragon.deathTime + partial - 1) / 60, 0, 1);
    }

    /** One dragon's shadow being laid. */
    private record Lay(BufferBuilder b, ClientLevel level, Shape shape, float mix, Vec3 at, Vec3 cam, float dark, FogReach fog, float sight) {
        void lay(Vec3 foot) {
            boolean sky = at.y > SkyConfig.groundCeiling();
            float kx = WEST * LookConfig.SHADE_SLANT.f(), kz = NORTH * LookConfig.SHADE_SLANT.f();
            // land that lies higher or lower than at its middle moves its edge by the slant
            ShadeGrid g = shape.now, w = shape.before;
            int x0 = Mth.floor(foot.x - 3 + (Math.min(g.minX, w.minX) - ShadeGrid.SIZE / 2F) * ShadeGrid.CELL), x1 = Mth.ceil(foot.x + 3 + (Math.max(g.maxX, w.maxX) + 1 - ShadeGrid.SIZE / 2F) * ShadeGrid.CELL),
                    z0 = Mth.floor(foot.z - 3 + (Math.min(g.minZ, w.minZ) - ShadeGrid.SIZE / 2F) * ShadeGrid.CELL), z1 = Mth.ceil(foot.z + 3 + (Math.max(g.maxZ, w.maxZ) + 1 - ShadeGrid.SIZE / 2F) * ShadeGrid.CELL);
            for (int z = z0; z <= z1; z++)
                for (int x = x0; x <= x1; x++) {
                    float y = top(level, x, z, sky);
                    if (Float.isNaN(y) || y > at.y + 2) continue;
                    float a = shade(x, y, z, kx, kz), c = shade(x + 1, y, z, kx, kz), d = shade(x + 1, y, z + 1, kx, kz), f = shade(x, y, z + 1, kx, kz);
                    if (Math.max(Math.max(a, c), Math.max(d, f)) > FAINT) {
                        put(x, y, z, a);
                        put(x, y, z + 1, f);
                        put(x + 1, y, z + 1, d);
                        put(x + 1, y, z, c);
                    }
                    // the two sides the light falls on
                    float low = foot(top(level, x + 1, z, sky), y);
                    if (low < y - 0.05F) {
                        float p = shade(x + 1, low, z, kx, kz), q = shade(x + 1, low, z + 1, kx, kz);
                        if (Math.max(Math.max(c, d), Math.max(p, q)) > FAINT) {
                            put(x + 1, y, z + 1, d);
                            put(x + 1, low, z + 1, q);
                            put(x + 1, low, z, p);
                            put(x + 1, y, z, c);
                        }
                    }
                    low = foot(top(level, x, z + 1, sky), y);
                    if (low < y - 0.05F) {
                        float p = shade(x, low, z + 1, kx, kz), q = shade(x + 1, low, z + 1, kx, kz);
                        if (Math.max(Math.max(f, d), Math.max(p, q)) > FAINT) {
                            put(x, y, z + 1, f);
                            put(x, low, z + 1, p);
                            put(x + 1, low, z + 1, q);
                            put(x + 1, y, z + 1, d);
                        }
                    }
                }
        }

        /** How far down a side is darkened: to the land beside it, or {@link #STEP}. */
        private static float foot(float beside, float y) {
            return Float.isNaN(beside) ? y - STEP : Math.max(beside, y - STEP);
        }

        private float shade(float x, float y, float z, float kx, float kz) {
            float down = (float) at.y - y, u = (float) (x - at.x) + down * kx, v = (float) (z - at.z) + down * kz;
            return dark * Mth.lerp(mix, shape.before.at(u, v), shape.now.at(u, v));
        }

        private void put(float x, float y, float z, float a) {
            float dx = (float) (x - cam.x), dy = (float) (y - cam.y), dz = (float) (z - cam.z);
            float far = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            float clear = 1 - Mth.clamp((far - fog.start()) / (fog.end() - fog.start()), 0, 1); // the fog lies over it
            b.addVertex(dx, dy, dz).setColor(0.02F, 0.0F, 0.05F, a * clear * Mth.clamp((sight - far) / 16, 0, 1));
        }
    }
}
